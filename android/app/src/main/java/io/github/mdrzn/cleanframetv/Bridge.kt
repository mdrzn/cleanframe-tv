package io.github.mdrzn.cleanframetv

import android.text.format.DateFormat
import android.view.KeyEvent
import android.webkit.JavascriptInterface

/**
 * window.CleanFrameAndroid — the only surface the web interface sees (app/device.js).
 * Methods are synchronous and run on a WebView binder thread.
 */
class Bridge(private val activity: HomeActivity, private val catalog: AndroidCatalog, private val photos: Photos, private val feed: BingFeed) {
    @Volatile var pendingConfig: String? = null

    @Volatile private var cached: String? = null
    @Synchronized fun invalidate() { cached = null }
    @Synchronized @JavascriptInterface fun appsJson(): String {
        cached?.let { return it }
        val names = catalog.names()
        return Catalog.toJson(catalog.entries(), names).also { cached = it }
    }

    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor()
    fun close() = worker.shutdownNow()
    @JavascriptInterface fun warmCatalog() {
        worker.execute {
            runCatching { appsJson() }
            activity.catalogReady()
        }
    }
    @JavascriptInterface fun editName(id: String, current: String, title: String) {
        activity.runOnUiThread {
            val text = android.widget.EditText(activity).apply {
                setSingleLine()
                setText(current)
                selectAll()
            }
            android.app.AlertDialog.Builder(activity).setTitle(title).setView(text)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    rename(id, text.text.toString())
                    activity.catalogReady()
                }.setNegativeButton(android.R.string.cancel, null).show()
            text.requestFocus()
        }
    }
    @JavascriptInterface fun shortcut(key: String, id: String) = catalog.shortcut(key, id)
    @JavascriptInterface fun rename(id: String, name: String) {
        catalog.saveNames(mapOf(id to name.take(60)))
        invalidate()
    }
    @JavascriptInterface fun setGesture(code: Int, kind: String, target: String) {
        if (Buttons.assignable(code) && catalog.buttons().containsKey(code)) catalog.gesture(code, kind, target)
    }
    @JavascriptInterface fun gesturesJson(kind: String) = Catalog.buttonsJson(catalog.gestures(kind))
    @JavascriptInterface fun online(): Boolean {
        val cm = activity.getSystemService(android.net.ConnectivityManager::class.java)
        return cm.activeNetwork != null
    }
    @JavascriptInterface fun keepPhotos(json: String) = feed.keep(json)
    @JavascriptInterface fun backup(web: String): Boolean {
        val prefs = activity.getSharedPreferences("cleanframe", 0)
        val data = org.json.JSONObject().put("web", web).put("names", org.json.JSONObject(catalog.names()))
        for (key in listOf(AndroidCatalog.BUTTONS, "twice", "hold")) data.put(key, prefs.getString(key, "{}"))
        return prefs.edit().putString("snapshot", data.toString()).commit()
    }
    @JavascriptInterface fun snapshot(): String =
        activity.getSharedPreferences("cleanframe", 0).getString("snapshot", "").orEmpty()
    @JavascriptInterface fun restore(): Boolean {
        val data = org.json.JSONObject(snapshot())
        val prefs = activity.getSharedPreferences("cleanframe", 0)
        val editor = prefs.edit()
        catalog.names().keys.forEach { editor.remove("inputName." + it) }
        val names = data.getJSONObject("names")
        names.keys().forEach { editor.putString("inputName." + it, names.getString(it)) }
        for (key in listOf(AndroidCatalog.BUTTONS, "twice", "hold")) editor.putString(key, data.getString(key))
        val ok = editor.commit()
        invalidate()
        return ok
    }
    @JavascriptInterface fun launch(appId: String): String = catalog.launch(appId)
    @JavascriptInterface fun closeApp(appId: String): String = catalog.close(appId)
    @JavascriptInterface fun openSettings(): String = catalog.openSettings()
    @JavascriptInterface fun openPreviousLauncher(): String = catalog.openPreviousLauncher()
    @JavascriptInterface fun is24Hour(): Boolean = DateFormat.is24HourFormat(activity)
    @JavascriptInterface fun photosJson(): String = photos.json()
    @JavascriptInterface fun refreshPhotos() { feed.refresh(force = true) }
    @JavascriptInterface fun setPhotoSource(source: String) = feed.setSource(source)
    @JavascriptInterface fun buttonsJson(): String = Buttons.listJson(KeyRemapService.running, catalog.buttons(), ::buttonName)

    /** The next assignable key arrives as the `cleanframe:button-learned` event, with its code and name. */
    @JavascriptInterface fun learnButton(): String {
        if (!KeyRemapService.running) return "Turn on CleanFrame TV remote buttons in Accessibility settings first."
        KeyRemapService.learn(LEARN_MS) { code -> activity.buttonLearned(code, buttonName(code)) }
        return ""
    }
    @JavascriptInterface fun cancelLearnButton() = KeyRemapService.cancelLearning()
    @JavascriptInterface fun setButton(code: Int, target: String): String {
        if (!Buttons.assignable(code)) return "This button can’t be assigned."
        if (target.isBlank()) {
            catalog.gesture(code, "twice", "")
            catalog.gesture(code, "hold", "")
        }
        catalog.saveButtons(Buttons.withButton(catalog.buttons(), code, target))
        return ""
    }
    @JavascriptInterface fun openAccessibilitySettings(): String = catalog.openAccessibilitySettings()

    @JavascriptInterface fun takeConfig(): String { val value = pendingConfig ?: ""; pendingConfig = null; return value }

    private fun buttonName(code: Int) = Buttons.name(code, KeyEvent.keyCodeToString(code))

    companion object {
        /** Matches the interface's own timeout for "Press a remote button". */
        const val LEARN_MS = 30_000L
    }
}
