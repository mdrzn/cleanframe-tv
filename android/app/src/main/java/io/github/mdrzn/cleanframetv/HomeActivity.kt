package io.github.mdrzn.cleanframetv

import android.annotation.SuppressLint
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import java.io.File

/** The launcher: one full-screen WebView running the CleanFrame interface from app/. */
class HomeActivity : Activity() {
    private lateinit var catalog: AndroidCatalog
    private lateinit var photos: Photos
    private lateinit var feed: BingFeed
    private lateinit var bridge: Bridge
    private var web: WebView? = null
    private var pageReady = false
    private var forwarded = false

    private var shortcut: String? = null
    private fun dispatchShortcut() {
        val action = shortcut ?: return
        if (!pageReady) return
        shortcut = null
        js("window.CleanFrameShortcut && window.CleanFrameShortcut(${Catalog.quote(action)})")
    }
    private val changed = Runnable { bridge.invalidate(); bridge.warmCatalog() }
    private val packages = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            web?.removeCallbacks(changed)
            web?.postDelayed(changed, 350)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Started as an ordinary app (adb `am start -n`, an app list) while CleanFrame is the home screen:
        // Android would keep this copy beside the real home one, so hand the intent over and close.
        if (!intent.hasCategory(Intent.CATEGORY_HOME) && isDefaultHome()) {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply { intent.extras?.let { putExtras(it) } })
            forwarded = true
            finish()
            return
        }
        catalog = AndroidCatalog(this)
        photos = Photos(this)
        feed = BingFeed(this, photos) { event("cleanframe:photos-updated") }
        bridge = Bridge(this, catalog, photos, feed)
        shortcut = intent.getStringExtra("shortcut")
        takeDebug(intent)
        takeConfig(intent)
        createWebView()
        registerReceiver(packages, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED); addAction(Intent.ACTION_PACKAGE_REPLACED); addDataScheme("package")
        })
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView() {
        val loader = WebViewAssetLoader.Builder()
            .setDomain(HOST)
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .addPathHandler("/photos/", WebViewAssetLoader.InternalStoragePathHandler(this, photos.root))
            .addPathHandler("/icons/", WebViewAssetLoader.InternalStoragePathHandler(this, File(filesDir, "icons")))
            .build()
        val view = WebView(this)
        view.setBackgroundColor(Color.BLACK)
        view.isVerticalScrollBarEnabled = false
        view.isHorizontalScrollBarEnabled = false
        view.overScrollMode = View.OVER_SCROLL_NEVER
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            textZoom = 100
            // index.html asks for a 1920px-wide viewport; overview mode fits it to the screen, so the
            // 1920x1080 stage lays out 1:1 whatever the TV's density (320dpi TVs report 960x540 otherwise).
            useWideViewPort = true
            loadWithOverviewMode = true
            mediaPlaybackRequiresUserGesture = true
            setSupportZoom(false)
        }
        view.addJavascriptInterface(bridge, "CleanFrameAndroid")
        view.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)

            // The launcher never navigates away from its own bundled pages.
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = request.url.host != HOST

            override fun onPageFinished(view: WebView, url: String) {
                pageReady = true
                if (readyCatalog) { readyCatalog = false; catalogReady() }
                dispatchShortcut()
                view.evaluateJavascript("innerWidth + 'x' + innerHeight + ' @' + devicePixelRatio") {
                    Log.i(AndroidCatalog.TAG, "Viewport $it")
                }
            }

            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                Log.w(AndroidCatalog.TAG, "WebView renderer gone (crash=${detail.didCrash()}); recreating")
                (view.parent as? ViewGroup)?.removeView(view)
                view.destroy()
                web = null; pageReady = false
                createWebView()
                return true
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                Log.i("CleanFrameJS", "${message.message()} (${message.sourceId()}:${message.lineNumber()})")
                return true
            }
        }
        setContentView(view)
        web = view
        view.requestFocus()
        view.loadUrl("https://$HOST/assets/index.html")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        shortcut = intent.getStringExtra("shortcut")
        takeDebug(intent)
        takeConfig(intent)
        // Home pressed while already home: close panels and Photo mode.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) js("window.CleanFrameHome && window.CleanFrameHome()")
        dispatchShortcut()
    }

    override fun onResume() {
        super.onResume()
        if (forwarded) return
        AndroidCatalog.currentLaunch = null
        web?.onResume()
        web?.requestFocus()
        feed.refresh(force = false)
    }

    override fun onPause() {
        if (forwarded) { super.onPause(); return }
        // Leaving Home (e.g. for Accessibility settings) ends "Press a remote button".
        KeyRemapService.cancelLearning()
        web?.onPause()
        super.onPause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Back (and Escape) go to the interface; the launcher itself never closes.
        if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) js("window.CleanFrameBack && window.CleanFrameBack()")
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) web?.clearCache(false)
    }

    override fun onDestroy() {
        if (forwarded) { super.onDestroy(); return }
        web?.removeCallbacks(changed)
        unregisterReceiver(packages)
        bridge.close()
        feed.close()
        web?.destroy()
        super.onDestroy()
    }

    private fun isDefaultHome(): Boolean {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == packageName
    }

    /**
     * `--ez debug true|false` turns chrome://inspect access and the remote-button service's keycode
     * logging on or off. Debug builds always allow chrome://inspect.
     */
    private fun takeDebug(intent: Intent?) {
        val prefs = getSharedPreferences("cleanframe", MODE_PRIVATE)
        if (intent?.hasExtra(DEBUG) == true) prefs.edit().putBoolean(DEBUG, intent.getBooleanExtra(DEBUG, false)).apply()
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        WebView.setWebContentsDebuggingEnabled(debuggable || prefs.getBoolean(DEBUG, false))
    }

    /** `adb shell am start -n <pkg>/.HomeActivity --es config '<json>'` — see README. */
    private fun takeConfig(intent: Intent?) {
        val json = intent?.getStringExtra("config") ?: return
        try {
            val config = Catalog.splitConfig(json)
            if (config.names.isNotEmpty()) { catalog.saveNames(config.names); bridge.invalidate() }
            config.buttons?.let { catalog.saveButtons(it) }
            Log.i(AndroidCatalog.TAG, "Configuration received (${config.names.size} names, ${config.buttons?.size ?: "unchanged"} buttons)")
            // Names show up on the next catalogue refresh; interface settings need a reload.
            if (config.web == "{}" && config.names.isEmpty()) return
            bridge.pendingConfig = config.web
            if (pageReady) web?.reload()
        } catch (e: Exception) {
            Log.w(AndroidCatalog.TAG, "Ignoring malformed config", e)
        }
    }

    private var readyCatalog = false
    fun catalogReady() {
        runOnUiThread {
            if (pageReady) event("cleanframe:apps-changed") else readyCatalog = true
        }
    }
    private fun event(name: String) = js("window.dispatchEvent(new Event('$name'))")

    /** Called from [KeyRemapService] (main thread) when Settings is assigning a remote button. */
    fun buttonLearned(code: Int, name: String) =
        js("window.dispatchEvent(new CustomEvent('cleanframe:button-learned',{detail:{code:$code,name:${Catalog.quote(name)}}}))")

    private fun js(code: String) {
        runOnUiThread { if (pageReady) web?.evaluateJavascript(code, null) }
    }

    companion object {
        const val HOST = "appassets.androidplatform.net"
        const val DEBUG = "debug"
    }
}
