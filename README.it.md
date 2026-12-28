# <a href="https://github.com/mdrzn/cleanframe-tv/releases"><img align="right" height="20" src="https://img.shields.io/github/downloads/mdrzn/cleanframe-tv/total?color=2ea44f" alt="Download delle release"></a> <a href="README.it.md" title="Italiano"><img align="right" width="22" height="22" src="https://github.githubassets.com/images/icons/emoji/unicode/1f1ee-1f1f9.png?v8" alt="IT"></a><a href="README.md" title="English"><img align="right" width="22" height="22" src="https://github.githubassets.com/images/icons/emoji/unicode/1f1ec-1f1e7.png?v8" alt="EN"></a>&nbsp; CleanFrame TV

Una schermata Home essenziale per Android TV. Le tue app, gli ingressi HDMI, una foto e l’ora, con un’interfaccia pensata per il telecomando.

![CleanFrame TV: Layout elenco su una fotografia, con l'orologio e i controlli Home](docs/images/cleanframe-tv-list.jpg)

CleanFrame TV è la versione Android TV di [CleanFrame](https://github.com/nthnclrk/CleanFrame) di Nathan Clark, una schermata iniziale originariamente creata per Samsung The Frame (Tizen). Mantiene l'interfaccia di CleanFrame e la avvolta in un piccolo launcher Android. Tutto il codice specifico per Samsung è stato rimosso.

**Usalo a tuo rischio.** È stato testato su un solo TV. Sostituisce la tua schermata iniziale, quindi tieni a portata di mano le [procedure di ripristino](#going-back) la prima volta che lo installi.

## Cosa fa

- **Layout elenco o Dock**, con icone, nomi o entrambi, su una fotografia o uno sfondo chiaro/scuro.
- **Foto:** quindici wallpaper integrati, o la **foto Bing del giorno** (opzionale, vedi [Rete e privacy](#network-and-privacy)), che ruota ogni volta che apri Home o ogni 5, 15 o 60 minuti.
- La **modalità foto** lascia visibili solo l’immagine, l’orologio e la didascalia. Premi un tasto qualsiasi per tornare alla Home.
- **Ingressi HDMI come app:** ogni porta HDMI può risiedere su Home come un'app (ad esempio "Nintendo Switch" o "PC") e apre quell'ingresso direttamente.
- **Tutte le app** elenca le app TV installate e gli ingressi. Scegli fino a nove per Home e ordinalle con il telecomando.
- **Tieni premuto OK** per richiedere la chiusura di un'app in background, o attiva **Impostazioni → Android TV → Personalizzazione → Tieni premuto OK per menu app** per spostare, rinominare, cambiare icone o visualizzare le informazioni dell'app. Una breve pressione apre l'app.
- **Personalizzazione** offre anche app nascoste, client preferiti, impostazioni rapide, doppi e tenute premute, foto preferite, modalità notturna, italiano e un backup delle impostazioni locali. Vedi la [guida al telecomando](docs/interaction-behaviour.md#personalisation-in-040).
- **Tasti del telecomando (opzionale):** in Impostazioni → Android TV → Tasti del telecomando, premi un tasto venditore che le app normalmente non possono usare (come il tasto Mi o Netflix di Xiaomi) e scegli l'app o l'ingresso che apre.
- **Orologio a 24 o 12 ore**. Per impostazione predefinita segue il formato della TV.
- Il tasto Indietro sulla Home non ha effetto, così eviti di uscire dal launcher per errore.

![CleanFrame TV con layout Dock e selezione effetto vetro](docs/images/cleanframe-tv-dock.jpg)

## Hardware testato

| Area | Risultato |
| --- | --- |
| TV di riferimento | Xiaomi Mi TV Q1 (MiTV-MOOQ1), Android TV 10, MediaTek MT9632, 1,8 GB RAM, interfaccia 1080p su pannello 4K |
| Verificato | Pulsante Home, navigazione con telecomando in List e Dock, avvio delle app, Tutte le app con ingressi HDMI, Modalità Foto, Bing foto, chiusura tenendo premuto, rimappatura pulsanti Mi/Netflix |
| Memoria | Circa 165 MB PSS per il launcher incluso il suo WebView; circa 70 MB di questi sono file-backed e recuperabili |
| Altri dispositivi | Dovrebbe funzionare su Android TV 8.0 (API 26) e versioni successive, ma non testato. Google TV limita più i launcher di terze parti ed è anch'esso non testato. |

Se lo provi su un altro dispositivo, [raccontaci come è andata](#contribute).

## Installa

Scarica l’APK dalle [release](https://github.com/mdrzn/cleanframe-tv/releases/latest) oppure [compilalo](#build-from-source). Ti servono un computer con [ADB](https://developer.android.com/tools/adb) e il debug attivo sulla TV. Vai in Impostazioni → Preferenze dispositivo → Informazioni, seleziona Build sette volte e attiva Opzioni sviluppatore → Debug USB. Su molti televisori questo abilita anche ADB in rete sulla porta 5555.

```sh
adb connect <tv-address>:5555
adb install CleanFrameTV-0.4.0.apk
adb shell cmd package set-home-activity io.github.mdrzn.cleanframetv/.HomeActivity
adb shell input keyevent KEYCODE_HOME
```

CleanFrame TV dovrebbe ora apparire ogni volta che premi Home. La [guida all'installazione](docs/install.md) copre la costruzione dell'APK, il nome degli ingressi, la scelta delle app Home dal computer, i pulsanti del telecomando e la risoluzione dei problemi.

<a id="going-back"></a>

### Torna indietro

- Sulla TV: **Impostazioni → Android TV → Launcher precedente**.
- Da un computer puoi ripristinare un altro launcher come schermata iniziale, ad esempio Projectivy.

  ```sh
  adb shell cmd package set-home-activity com.spocky.projengmenu/.ui.home.MainActivity
  ```

  Per tornare al launcher originale in seguito, nota il suo nome prima di installare CleanFrame TV:
  `adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME`.
- Disinstallare (`adb uninstall io.github.mdrzn.cleanframetv`) restituisce Home a un altro launcher installato.

## Configura

In **Impostazioni** puoi modificare tutto con il telecomando. Scegli lo sfondo, la fonte delle foto, il layout, l’orologio, i caratteri, lo stile della selezione e le app sulla Home. In Android TV trovi le impostazioni del televisore, i tasti del telecomando e il launcher precedente.

### Pulsanti del telecomando

Su molti telecomandi alcuni tasti aprono solo le app scelte dal produttore. Sulle TV Xiaomi il tasto Mi apre la TV in diretta e il tasto Netflix apre Netflix. Con CleanFrame TV puoi riassegnarli direttamente dal telecomando.

1. **Impostazioni → Android TV → Pulsanti del telecomando**. La prima volta, scegli **Attiva i pulsanti del telecomando** e attiva *Pulsanti CleanFrame TV del telecomando* nelle impostazioni di Accessibilità di Android (solo su Android è possibile farlo da soli).
2. **Aggiungi un pulsante**, premi il pulsante sul telecomando, poi seleziona l'app o l'ingresso HDMI che dovrebbe aprire.
3. Scegli un pulsante assegnato per modificarlo o rimuoverlo.

![Pulsanti del telecomando su una Xiaomi Mi TV: il pulsante Mi (Button 5) apre YouTube e il pulsante Netflix (Button 6) apre Jellyfin](docs/images/cleanframe-tv-remote-buttons.jpg)

Frecce, OK, Indietro, Home, volume e power mantengono le loro funzioni e non possono essere assegnati. I pulsanti mostrano i nomi delle chiavi di Android, quindi una chiave del produttore può apparire come "Button 5".

### Da un computer

Le stesse preferenze possono essere impostate da un computer, che è il modo più semplice per nominare gli ingressi HDMI:

```sh
adb shell am start -n io.github.mdrzn.cleanframetv/.HomeActivity --es config '{
  "inputNames": {"input.hw5": "Nintendo Switch", "input.hw6": "PC"},
  "home": ["primevideo", "youtube", "jellyfin", "nintendoswitch"],
  "layout": "list", "bg": "photo", "source": "bing", "clock": "24"
}'
```

La [guida all'installazione](docs/install.md#configure-from-a-computer) elenca ogni chiave e mostra come trovare gli ID di ingresso.

<a id="network-and-privacy"></a>

## Rete e privacy

CleanFrame TV usa la rete per una cosa: quando **Sfondo → Fonte delle foto** è impostato su **Bing** (foto del giorno), scarica le ultime foto da `www.bing.com` (al massimo ogni 12 ore, a 1920×1080, mantenendo le ultime otto più i preferiti e la foto bloccata sulla TV). Con i wallpaper integrati, che sono di default, non vengono effettuate richieste di rete. L'indicatore opzionale offline legge lo stato attivo della rete di Android localmente. Non ci sono account, analisi o pubblicità. Le foto Bing vengono recuperate per l'uso come wallpaper sulla tua TV e non vengono ridistribuite con l'app.

Il servizio opzionale remote-button è un servizio di accessibilità Android. Android permette a tale servizio di vedere le premute delle tastiere per catturare i pulsanti che assegnate. Agisce solo su quelli, passa attraverso ogni altra tasto, non memorizza nulla e non può leggere lo schermo. Rimane spento a meno che tu non lo abiliti.

<a id="build-from-source"></a>

## Compila da sorgente

Hai bisogno di JDK 21, Android SDK (piattaforma 36, strumenti di compilazione 36.1.0), Node.js 22+ e Python 3.10+.

```sh
git clone <this repository>
cd cleanframe-tv
npm ci
npm run check            # web interface checks
npm run android:build    # android/app/build/outputs/apk/release/app-release.apk
```

Senza una chiave di rilascio l'APK è firmato con la chiave debug, che va bene per il tuo TV. Il firmaggio di rilascio è descritto in [development](docs/development.md#signing); le chiavi rimangono sempre fuori dal repository.

Per provare l'interfaccia in un browser senza un TV:

```sh
npm run dev:public
```

Apri [localhost:4795/home/](http://localhost:4795/home/) e usa le frecce, Enter ed Escape. Aprire le app richiede il TV; la preview lo dice.

| Posizione | Scopo |
| --- | --- |
| `app/` | L'interfaccia web (HTML, CSS, ES5 JavaScript), condivisa dal TV e dalla preview del browser |
| `app/device.js` | L'unica parte del codice che parla ad Android, attraverso il ponte `window.CleanFrameAndroid` |
| `android/` | Il launcher Kotlin: WebView host, app e catalogo input, foto Bing, pulsanti remoto |
| `scripts/` | Preview, controlli e generazione asset |
| [Development](docs/development.md) / [testing](docs/testing.md) | Come si incastrano le parti, debug su un TV, controlli |
| [Interaction behaviour](docs/interaction-behaviour.md) | Cosa fa ogni tasto, schermo per schermo |

<a id="contribute"></a>

## Contribuisci

Issues e pull requests sono benvenuti; leggi prima [CONTRIBUTING.md](CONTRIBUTING.md). Le segnalazioni dovrebbero includere il modello del TV o della box, la versione Android e ciò che hai visto, con i dettagli privati rimossi.

## Licenze e crediti

CleanFrame TV si basa su [CleanFrame](https://github.com/nthnclrk/CleanFrame) di Nathan Clark. L'interfaccia, il suo design, le wallpaper incluse e i relativi materiali provengono da quel progetto. Il codice originale e questa versione utilizzano la [licenza MIT](LICENSE). Font, fotografie e loghi mantengono i propri termini; vedere [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

CleanFrame TV è un progetto indipendente senza alcun legame con Google, Xiaomi, Samsung, Microsoft (Bing) o qualsiasi servizio di streaming. I marchi identificano i servizi a cui appartengono.
