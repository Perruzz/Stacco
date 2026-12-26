# Stacco · Manuale d'uso

[English](manual.md) · [Pagina del progetto](../README.md) · [Privacy](privacy.md)

Stacco tiene il conto delle tue ore: quando sei entrato, quanto è durata la pausa, a che ora puoi uscire, quanto tempo hai in banca ore. Se hai fretta leggi i capitoli da 1 a 3: bastano per usarlo ogni giorno. Gli altri servono quando servono.

1. [Installare](#1-installare)
2. [Configurare](#2-configurare)
3. [Timbrare](#3-timbrare)
4. [Come si contano le ore](#4-come-si-contano-le-ore)
5. [Calendario](#5-calendario)
6. [Banca ore](#6-banca-ore)
7. [Ferie e permessi](#7-ferie-e-permessi)
8. [Lavorare a turni](#8-lavorare-a-turni)
9. [Reperibilità](#9-reperibilità)
10. [Notifiche, widget e scorciatoie](#10-notifiche-widget-e-scorciatoie)
11. [Le regole della tua azienda](#11-le-regole-della-tua-azienda)
12. [Backup, telefono nuovo, aggiornamenti](#12-backup-telefono-nuovo-aggiornamenti)
13. [Se qualcosa non torna](#13-se-qualcosa-non-torna)

## 1. Installare

1. Apri questa pagina dal telefono e scarica **[Stacco.apk](https://github.com/Perruzz/Stacco/releases/latest/download/Stacco.apk)**.
2. Apri il file. Se Android lo chiede, consenti l'installazione da questa fonte.
3. Apri Stacco.

Serve Android 8.0 o successivo.

## 2. Configurare

Al primo avvio Stacco ti fa una domanda per pagina, dodici in tutto: nome, orario fisso o turni, ore, giorni, pausa, banca ore, ferie, smart working, reperibilità, notifiche.

- Ogni pagina ha già una risposta sensata. Se ti va bene, tocca **Avanti**.
- Non hai i numeri sottomano? Vai avanti lo stesso: si cambia tutto dopo, in **Impostazioni**.
- Hai un backup? Nella prima pagina tocca **Ho un backup: ripristinalo**.
- All'ultima domanda consenti le **Notifiche**. Se vuoi il promemoria al minuto esatto, consenti anche **Sveglie e promemoria**.

## 3. Timbrare

<p align="center">
  <img src="screenshots/it/today.webp" width="30%" alt="Oggi: mancano 1 ora e 29 minuti, si stacca alle 17:07">
  <img src="screenshots/it/dial.webp" width="30%" alt="La ghiera girata di 15 minuti: uscendo alle 15:52 la banca ore scende di 1 ora e 15">
  <img src="screenshots/it/done.webp" width="30%" alt="Giornata conclusa: 8 ore e 23 minuti, 23 minuti in banca ore">
</p>

**Timbra adesso.** Tocca il centro della ghiera. Il pulsante sa già a che punto sei: *Timbra entrata*, *Vado in pausa*, *Rientro dalla pausa*, *Timbra uscita*.

**Timbra a un'altra ora.** Hai passato il badge qualche minuto fa? Gira la ghiera, o usa **−** e **+**: ogni scatto è un minuto. Il numero grande mostra che cosa cambierebbe, per esempio a che ora usciresti. Quando va bene, tocca il centro. Se per 10 secondi non la tocchi, la ghiera torna all'ora attuale.

**Correggi.** Appena timbrato, tocca **Annulla**. Più tardi, tocca l'orario sotto **Timbrature** e scegli quello giusto.

**Salta la pausa.** Tocca **Esco senza pausa**.

Che cosa dice l'anello:

| Colore | Significato |
| --- | --- |
| Verde | Il tempo lavorato |
| Sabbia | La pausa |
| Sole (luna di notte) | Tu, adesso. Quando torna in cima puoi staccare |
| Secondo giro dorato | I minuti in più, oltre l'orario: un giro intero vale un'ora, dalla seconda ora si allarga |
| Giro rosso, al contrario | A giornata finita, i minuti che mancano: stessa misura |

Sotto la ghiera scegli quale uscita vuoi vedere: **Standard**, oppure **Con banca ore**, cioè quanto prima puoi andare via usando le ore che hai da parte.

**Hai dimenticato l'uscita?** Il giorno dopo *Oggi* te lo segnala e propone l'orario più probabile. Finché manca, quella giornata resta fuori dalla banca ore.

## 4. Come si contano le ore

| Voce | Come si calcola | Esempio |
| --- | --- | --- |
| **Uscita** | entrata + ore dovute + pausa contata | 08:37 + 8h + 30m = **17:07** |
| **Pausa contata** | la più lunga tra quella fatta e la minima | fatti 20m, minima 30m: se ne contano **30** |
| **Pausa non timbrata** | si toglie la minima, tranne nelle giornate fino a 6 ore | 4h di venerdì: non si toglie nulla |
| **Saldo del giorno** | ore lavorate − ore dovute | 8h 20m − 8h = **+20m** |
| **Uscita con banca ore** | uscita − saldo, senza scendere sotto le ore minime | saldo +3h 10m, 8h dovute, 7h minime: **1h prima** |
| **Saldo negativo** | uscita + quello che manca | ti dice anche quanto recuperare al giorno fino a fine mese |
| **Permesso** | abbassa le ore dovute; quello che fai in più va in banca ore | 8h con 2h di permesso, 6h 03m lavorate: **+3m** |
| **Arrotondamenti** | si contano gli orari arrotondati, quelli veri restano scritti | entrata 08:07: *conteggiata alle 08:15* |

## 5. Calendario

<p align="center">
  <img src="screenshots/it/calendar.webp" width="30%" alt="Il mese di dicembre con anelli e nastri colorati">
  <img src="screenshots/it/day.webp" width="30%" alt="La scheda di un giorno: timbrature, permesso, tipo di giornata">
  <img src="screenshots/it/select.webp" width="30%" alt="Quattro giorni selezionati da segnare come ferie">
</p>

**Leggere il mese.** Un anello è un giorno in sede: pieno se hai fatto le ore dovute, con sotto i minuti guadagnati o persi. L'arco dorato che gli gira intorno è il tempo in più: un giro intero vale un'ora, dalla seconda ora si allarga. L'arco rosso, nel verso opposto, è il tempo che manca, con la stessa misura: basta un minuto in meno e l'anello resta aperto. Un nastro colorato è un altro tipo di giornata: smart working, trasferta, ferie, malattia, festività.

**Un giorno.** Toccalo per correggere le timbrature, aggiungere un permesso o una nota, cambiare tipo di giornata.

**Più giorni insieme.** Tieni premuto un giorno e trascina, oppure tocca **Seleziona più giorni**. Poi scegli *Ferie*, *Smart working*, *Trasferta*… Sabati, domeniche e festivi restano liberi. Se cambi idea, tocca **Annulla**.

**Smart working e trasferta.** Non si timbra: la giornata vale come lavorata e la banca ore resta ferma. Sotto il calendario vedi quanti giorni di smart working ti restano.

**I giorni senza cartellino.** In *Oggi*, al posto del quadrante, c'è una piccola scena che cambia con la giornata e con l'ora. Toccala. Poi prova a tenerla premuta.

**Esportare.** Nel riepilogo del mese tocca **CSV**: una riga per giorno con timbrature, pausa, ore lavorate e saldo, più i totali. Si apre con Excel, Numbers e Fogli Google.

## 6. Banca ore

<p align="center">
  <img src="screenshots/it/bank.webp" width="30%" alt="Banca ore: saldo di 3 ore e 10 minuti, grafico e scadenze">
  <img src="screenshots/it/bank2.webp" width="30%" alt="Ferie disponibili e movimenti del mese">
</p>

**Il saldo** è il numero grande. Stacco lo ricalcola da zero ogni volta, partendo da tutte le tue giornate: se correggi un orario di un mese fa, torna tutto.

**Il grafico** va dall'inizio del periodo di scadenza a oggi. Se le ore scadono ogni trimestre, il 24 dicembre parte dal 1° ottobre, e il 1° gennaio ricomincia da zero. Se non scadono mai, mostra gli ultimi 12 mesi. Scorrilo col dito: il numero grande diventa il saldo di quel giorno.

| Per… | Tocca |
| --- | --- |
| partire dal saldo che risulta in azienda | **Imposta saldo** |
| aggiungere o togliere ore, per esempio uno straordinario approvato | **Rettifica** |
| vedere da dove viene ogni minuto | **Movimenti**, più in basso |

**Le scadenze.** Se le tue ore scadono, qui leggi quante, quando, e quanti giorni in sede ti servono per usarle. L'avviso arriva in tempo, perché si regola su quante ore hai.

> Esempio: è il 14 novembre e hai 5h che scadono il 31 dicembre. Con 8h al giorno e 7h minime puoi uscire al massimo 1h prima, quindi ti servono 5 giorni in sede. Con l'anticipo extra a 3 giorni, l'avviso arriva quando ne restano 8.

## 7. Ferie e permessi

1. In **Impostazioni › Ferie e permessi** scrivi le ore di ferie dell'anno.
2. Inizi a metà anno? In **Banca ore**, nella scheda delle ferie, tocca **Imposta residuo** e copia il numero dalla busta paga.
3. Segna le ferie sul Calendario. Ogni giorno toglie le ore di quella giornata; i giorni festivi non costano nulla.
4. Per un permesso apri il giorno, tocca **Permesso / ROL** e scegli le ore.

In **Banca ore** vedi le ore disponibili oggi, quelle godute, quelle pianificate e quelle che restano. Il residuo passa all'anno nuovo, a meno che tu non lo disattivi.

## 8. Lavorare a turni

<p align="center">
  <img src="screenshots/it/plan.webp" width="30%" alt="Pianificazione dei turni: il turno di notte scelto e i giorni assegnati">
  <img src="screenshots/it/night.webp" width="30%" alt="Turno di notte in corso, con la luna sull'anello">
</p>

1. In **Impostazioni › Orario di lavoro** scegli **Turni**.
2. Trovi già *Mattina 07–14*, *Pomeriggio 14–21* e *Notte 21–07*. Toccali per cambiare nome, orari, colore e pausa, o aggiungine altri.
3. Apri il **Calendario**, scegli un turno e tocca i giorni. Per finire, tocca di nuovo il turno.

Un turno di notte resta una giornata sola: puoi timbrare l'uscita il mattino dopo e finisce nel turno giusto. Il promemoria arriva 30 minuti prima dell'inizio.

## 9. Reperibilità

<p align="center">
  <img src="screenshots/it/oncall.webp" width="30%" alt="Un intervento in corso da 27 minuti">
</p>

È spenta finché non la attivi in **Impostazioni › Reperibilità**.

1. Segna i giorni reperibili dal Calendario, anche festivi e weekend.
2. In quei giorni *Oggi* mostra **Avvia intervento**. Il cronometro gira anche a schermo bloccato.
3. Tocca **Termina** quando hai finito. Puoi aggiungere o correggere un intervento anche dopo, dalla scheda del giorno.

Come si contano:

- ogni intervento è accreditato al quarto d'ora per eccesso: 32 minuti diventano 45;
- le ore vanno in un saldo a parte, **Recupero interventi**, che non tocca né banca ore né ferie;
- si usano a blocchi di 30 minuti, fino a coprire una giornata intera, dalla scheda del giorno;
- scadono alla fine del secondo mese successivo: un intervento di novembre scade il 31 gennaio. Stacco ti avvisa prima.

## 10. Notifiche, widget e scorciatoie

<p align="center">
  <img src="screenshots/it/outside.webp" width="82%" alt="Il widget, il riquadro delle Impostazioni rapide e la notifica con il conto alla rovescia">
</p>

| Che cosa | Come si attiva |
| --- | --- |
| **Promemoria stacco**, all'ora di uscita o 5, 10, 15 minuti prima | Impostazioni › Notifiche |
| **Conto alla rovescia** nella notifica, anche a schermo bloccato, con il pulsante per timbrare | Impostazioni › Notifiche |
| **Widget** con uscita, saldo e pulsante | tieni premuto sulla Home › Widget › Stacco |
| **Riquadro Timbra** nelle Impostazioni rapide | modifica i riquadri e trascina *Timbra* |
| **Timbra adesso** senza aprire l'app | tieni premuta l'icona di Stacco |

Un doppio tocco non timbra due volte. In smart working, in trasferta, in ferie e in malattia i pulsanti rapidi non timbrano.

**Sveglie e promemoria.** Con questo permesso gli avvisi arrivano al minuto e la barra della notifica avanza ogni minuto. Senza, gli avvisi arrivano al massimo 2 minuti prima e la barra avanza ogni 10 minuti.

## 11. Le regole della tua azienda

Si impostano tutte in **Impostazioni**.

| Voce | Dove | A che cosa serve |
| --- | --- | --- |
| Come lavori | Orario di lavoro | Orario fisso o turni |
| Ore giornaliere | Orario di lavoro | Quanto devi lavorare in una giornata normale |
| Ore minime | Orario di lavoro | Sotto queste ore non scendi nemmeno con la banca ore |
| Orario per giorno | Orario di lavoro | Venerdì corto, part-time verticale |
| Festività nazionali | Orario di lavoro | Italia o Brasile |
| Santo patrono | Orario di lavoro | La festa della città in cui lavori |
| Pausa minima | Pausa e arrotondamenti | Una pausa più corta conta comunque così |
| Arrotondamenti | Pausa e arrotondamenti | Da 5 a 30 minuti, per eccesso, per difetto o al più vicino, con tolleranza |
| Scadenza saldo positivo | Banca ore | Mai, ogni mese, trimestre, anno… |
| Negativo da recuperare | Banca ore | Il mese non può chiudersi sotto zero |
| Anticipo extra degli avvisi | Banca ore | Quanti giorni in sede di margine vuoi |
| Giorni disponibili | Smart working | Al mese o a settimana |

**Hai cambiato contratto?** Modifica l'orario: Stacco chiede da quando vale. I giorni prima restano calcolati con le regole di allora, quindi il saldo non si muove. Le versioni passate sono in **Storico dell'orario**.

## 12. Backup, telefono nuovo, aggiornamenti

**Backup.** In **Impostazioni › Dati** tocca **Esporta backup** e scegli dove salvare il file.

**Telefono nuovo.** Installa Stacco, tocca **Ho un backup: ripristinalo** nella prima pagina e scegli il file.

**Aggiornamenti.** Una volta al giorno Stacco controlla se c'è una versione nuova e ti avvisa. Scaricala e installala sopra: i dati restano. Il controllo si spegne in **Impostazioni › Notifiche**.

**Ricominciare da capo.** In **Impostazioni › Dati** tieni premuto **Tieni premuto per cancellare tutto**. Non si può annullare.

## 13. Se qualcosa non torna

| Che cosa succede | Che cosa fare |
| --- | --- |
| Il promemoria arriva un po' prima | Impostazioni › Notifiche: consenti **Sveglie e promemoria** |
| Non arriva nessun avviso | Impostazioni › Notifiche: tocca **Attiva notifiche** |
| Una giornata non è nel saldo | Manca un orario. Aprila da **Banca ore**, sotto *Giornate fuori dal saldo* |
| Il saldo non è quello aziendale | **Banca ore › Imposta saldo** e scrivi quello di oggi |
| La notifica non se ne va | Si toglie timbrando l'uscita, oppure da Impostazioni › Notifiche › **Conto alla rovescia** |
| Le animazioni danno fastidio | Android › Accessibilità › **Rimuovi animazioni**: Stacco resta fermo |
| Il testo è troppo piccolo | Aumenta i caratteri di Android: Stacco si adatta |

Non basta? Apri una [segnalazione](https://github.com/Perruzz/Stacco/issues).

---

Stacco è gratuito e open source. Nella versione di GitHub, al massimo una volta ogni tre settimane, *Oggi* mostra una piccola scheda per [offrire un caffè](https://buymeacoffee.com/peruzz): si può nascondere per sempre.
