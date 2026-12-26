# Asset per Google Play: Stacco 3.3

Tutto è stato generato dall'app vera (versione Play 3.2.0, con gli archi del calendario e il grafico che segue la scadenza del saldo) su un emulatore Pixel con dati di prova inventati ("Giulia" e, in inglese, "Emma"). Non c'è nessun dato reale. Valgono anche per la 3.3.1: le schermate che si vedono qui sono rimaste identiche, pixel per pixel.

Su GitHub ci sono solo questa guida e gli script di `store/tools`. Le immagini e i video elencati qui sotto no: si rifanno con gli script, come spiegato in fondo.

| File | Formato | Dove va in Play Console |
| --- | --- | --- |
| `icon-512.png` | 512×512, PNG a 32 bit con alfa | Icona dell'app |
| `it-IT/feature-graphic.png` | 1024×500, PNG a 24 bit | Grafica di presentazione (fa anche da copertina del video) |
| `it-IT/screenshots/01…08` | 1080×1920 (9:16), PNG a 24 bit | Screenshot dello smartphone, in quest'ordine |
| `it-IT/stacco-video-it.mp4` | 1080×1920, 44,3 s, H.264 senza audio | Da caricare su YouTube: in Play Console va il link |
| `en/…` | gli stessi file in inglese | Traduzione inglese della scheda |

Percorso in Play Console: **Aumenta il numero di utenti → Presenza nello store → Scheda dello store principale → Grafica**. L'inglese si aggiunge da **Gestisci traduzioni**, caricando gli asset della cartella `en`.

Requisiti verificati (pagina di aiuto di Play Console sugli asset di anteprima):
- 8 screenshot 9:16 da almeno 1080 px. Per pubblicare ne bastano 2, ma per comparire tra i consigli e nelle raccolte in evidenza ne servono almeno 4.
- I testi occupano meno del 20% dell'immagine. La barra di stato è pulita: niente notifiche, Wi-Fi e batteria pieni.
- Non ci sono parole come "migliore", "n. 1", "gratis" o "nuovo", né inviti come "scarica ora".
- Il video mostra l'app reale dal primo secondo e ha didascalie leggibili anche senza audio, perché su Play parte in automatico e muto per 30 secondi.

## Il video su YouTube

1. In YouTube Studio carica `stacco-video-it.mp4`. Per esempio, titolo *Stacco: timbrature, banca ore e turni*.
2. Pubblico: "No, non è destinato ai bambini".
3. Visibilità: **Non in elenco** oppure **Pubblico**, non *Privato*.
4. Nelle opzioni avanzate lascia attivo **Consenti incorporamento**.
5. Niente monetizzazione: il video non deve avere annunci e non deve avere limiti di età.
6. In Play Console, nel campo *Video di anteprima*, incolla il link nella forma `https://www.youtube.com/watch?v=ID`. Non usare un link a una playlist o a un canale, e non aggiungere minutaggi. Un video verticale sotto i 3 minuti YouTube lo mostra come Short: il link `watch?v=` con lo stesso ID funziona lo stesso.

Il video non ha audio, perché sul Play Store parte comunque muto. Se vuoi una musica di sottofondo per chi lo guarda su YouTube, aggiungila nell'editor di YouTube Studio. Scegli un brano della Libreria audio di YouTube che non richiede attribuzione, così non compaiono rivendicazioni né annunci.

## Nella descrizione: i minigiochi

Google Play vuole che ogni funzione dell'app sia descritta nella scheda e vieta quelle nascoste ([Deceptive Behavior, punto 5](https://support.google.com/googleplay/android-developer/answer/17006354)). Le scene di *Oggi* che diventano un minigioco quando si tengono premute vanno quindi nominate nella descrizione completa. Bastano queste righe:

- **Italiano:** Nei giorni senza timbrature, come ferie, smart working o riposo, trovi una piccola scena animata. Toccala: se la tieni premuta diventa un minigioco.
- **English:** On days without stamps, such as vacation, remote work or days off, you find a small animated scene. Tap it: if you hold it down, it turns into a mini game.

## Testi alternativi (massimo 140 caratteri)

| | Italiano | English |
| --- | --- | --- |
| 1 | Schermata Oggi: manca 1 ora e 29 minuti all'uscita delle 17:07, con il sole che avanza sull'anello della giornata. | Today screen: 1 hour 29 minutes to the 17:07 exit, with the sun moving along the ring of the day. |
| 2 | Ghiera girata indietro di 4 minuti: entrando alle 08:37 si stacca alle 17:07. | Dial turned back 4 minutes: clocking in at 08:37, you leave at 17:07. |
| 3 | Calendario di dicembre con giorni in sede, smart working, trasferta, ferie e festività, e il saldo di ogni giorno. | December calendar with office, remote work, business trip, vacation and holiday days, each with its balance. |
| 4 | Banca ore con saldo di +3h 10m, grafico del trimestre in corso e ore in scadenza il 31 dicembre. | Hour bank at +3h 10m, the chart of this quarter and hours expiring on 31 December. |
| 5 | Quattro giorni selezionati sul calendario da segnare come ferie, con le ore di ferie che restano. | Four calendar days selected to book as vacation, showing the vacation hours left. |
| 6 | Pianificazione dei turni sul calendario: mattina, pomeriggio e notte assegnati ai giorni del mese. | Shift planning on the calendar: morning, afternoon and night shifts assigned to the days of the month. |
| 7 | Notifica con il conto alla rovescia, riquadro Timbra uscita delle impostazioni rapide e widget. | Notification with the countdown, Clock out tile of Quick Settings and home screen widget. |
| 8 | Turno di notte in tema scuro: fine turno alle 07:00 del giorno dopo, con la luna sull'anello. | Night shift in the dark theme: the shift ends at 07:00 the next day, with the moon on the ring. |
| Grafica | Stacco: sai sempre a che ora puoi staccare. L'anello della giornata: stacchi alle 17:07, tra 1h 29m. | Stacco: always know when you can leave. The ring of the day: you leave at 17:07, in 1h 29m. |

## Rigenerare gli asset

Gli script sono in `store/tools`; i file intermedi finiscono in `store/work`. Gli emulatori vogliono circa 6 GB di memoria in due: niente Gradle mentre girano.

```bash
cd store
zsh tools/emulators.sh                            # due copie di stacco_store: italiano e inglese
zsh tools/capture.sh it                           # schermate grezze (anche una sola: capture.sh it dial)
node tools/render_slides.mjs it                   # screenshot impaginati
node tools/render_misc.mjs                        # copertina, icona e sfondo del telefono di prova
zsh tools/record.sh it                            # clip del video al rallentatore, già decodificate
python3 tools/events.py it                        # istanti da sincronizzare fuori dallo schermo
node tools/render_video.mjs it                    # fotogrammi e MP4
python3 tools/finalize.py it en                   # copia qui con i formati di Play
```

Per rifare solo alcune scene del video si passano i nomi: `record.sh it calbank shifts`. Le riprese vanno fatte con un solo emulatore aperto, altrimenti i movimenti perdono fluidità. Se i fotogrammi dell'ultimo montaggio sono ancora in `work/frames_it`, basta rifare quelli delle scene cambiate, con i nomi di `storyboard.json`: `node tools/render_video.mjs it --scenes vacation,bank`. Funziona finché le durate restano le stesse.

Le schermate dei manuali (`docs/screenshots`) nascono dallo stesso emulatore:

```bash
zsh tools/manual.sh it                            # tutte, oppure solo alcune: manual.sh it calendar day
python3 tools/manual_webp.py it en                # le ritaglia in docs/screenshots (--to cartella per guardarle prima)
```

Ogni comando con `it` va ripetuto con `en`. Il cielo di `tools/sky.js` ripete i colori di `ui/theme/Sky.kt`: se cambiano là, vanno cambiati anche qui. Scene, durate e ore del cielo sono in `tools/storyboard.json`.

### Da zero, su un altro Mac

Servono Xcode (per `swiftc`), Node, Python 3 con Pillow e NumPy, Brave Browser e l'SDK di Android con l'immagine `system-images;android-36;google_apis;arm64-v8a`.

1. Crea un emulatore di nome `stacco_store`: profilo Pixel 8, quell'immagine, 8 core.
2. Avvialo da solo, senza `-read-only`, e installa la versione Play di debug: `./gradlew :app:assemblePlayDebug`, poi `adb install -r app/build/outputs/apk/play/debug/app-play-debug.apk`.
3. Metti il widget di Stacco sulla Home e il riquadro **Timbra** per primo nelle Impostazioni rapide.
4. Chiudilo con `adb shell reboot -p`: così app, widget e riquadro restano. Il passo 2 va rifatto a ogni nuova versione dell'app.
