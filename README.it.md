# Visite Guidate

**Un'applicazione da terminale per organizzare visite guidate:** luoghi, tipi di visita, volontari, piano mensile e iscrizioni dei visitatori. Bilingue (italiano e inglese), pronta all'uso senza installare nulla e coperta da test automatici.

[English](README.md) · **Italiano**

![Java 17+](https://img.shields.io/badge/Java-17%2B-E76F00?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
![Database](https://img.shields.io/badge/database-H2%20%7C%20MySQL%208-4479A1?logo=mysql&logoColor=white)
![Test](https://img.shields.io/badge/test-89%20JUnit%205-2ea44f)
![Interfaccia](https://img.shields.io/badge/UI-Italiano%20%7C%20English-8A2BE2)

<p align="center">
  <img src="docs/img/avvio.png" alt="Schermata iniziale della demo: insegna, account dimostrativi e menu principale" width="880">
</p>

## Che cosa fa

Un'organizzazione propone visite guidate ai luoghi del proprio territorio. La demo usa luoghi reali della provincia di Brescia: Santa Giulia, il Capitolium, il Castello, il Vittoriale, le Grotte di Catullo e altri. L'applicazione ha tre tipi di utenti:

| Ruolo | Che cosa può fare |
|---|---|
| **Configuratore** | Definisce l'ambito territoriale (provincia e comuni), i luoghi, i tipi di visita e i volontari che li guidano, passo per passo oppure importando un file XML. Stabilisce le date precluse e il numero massimo di persone per iscrizione. Fa avanzare il ciclo mensile: chiude la raccolta delle disponibilità, genera il piano, modifica il corpo dati, apre e chiude le iscrizioni. |
| **Volontario** | Vede i tipi di visita che guida, sceglie su un calendario i giorni in cui è disponibile e consulta le visite che gli sono state assegnate, con i codici di prenotazione da controllare al punto d'incontro. |
| **Fruitore** | Si registra, consulta il programma, iscrive un gruppo a una visita e riceve un codice come `VG-7K2M9Q`, poi controlla o disdice le proprie iscrizioni. |

Tutta l'interfaccia si può usare **in italiano o in inglese** e la lingua si cambia in qualsiasi momento: all'avvio, da ogni menu o con `--lang`.

## Avvio rapido

Serve solo **JDK 17 o successivo**. Maven è incluso nel progetto (`mvnw`) e il database è integrato.

```bash
./mvnw package
```

```bash
java -jar target/visite-guidate.jar --demo
```

Su Windows si usa `mvnw.cmd package`. L'opzione `--demo` parte da uno scenario realistico in un database in memoria: 8 luoghi, 12 tipi di visita e 8 volontari, il piano del mese successivo già generato, le iscrizioni aperte e alcune prenotazioni già fatte.

| Account | Username | Password |
|---|---|---|
| Configuratore | `admin` | `admin` |
| Volontari | `mrossi`, `lbianchi`, `gverdi`, `aricci`, `cgalli`, `emarino`, `fcolombo`, `sferrari` | uguale allo username |
| Fruitori | `anna`, `luca`, `giulia`, `marco` | uguale allo username |

Senza `--demo` i dati vengono salvati nella cartella `./data/` e restano tra un avvio e l'altro. Al primo avvio si accede come `admin` / `admin`: l'applicazione chiede una nuova password e propone tre modi per configurare il sistema: la configurazione guidata, un file XML oppure i dati dimostrativi.

Alcune varianti utili:

```bash
java -jar target/visite-guidate.jar --demo --lang=it          # salta la scelta della lingua
java -jar target/visite-guidate.jar --demo --today=2027-01-20 # fa finta che oggi sia un altro giorno
java -jar target/visite-guidate.jar --ascii --no-color        # per terminali molto vecchi
```

A ogni domanda si può scrivere `annulla` (o `cancel`) per interrompere l'operazione in corso.

## Schermate

<table>
  <tr>
    <td width="50%"><img src="docs/img/configuratore.png" alt="Cruscotto e menu del configuratore"></td>
    <td width="50%"><img src="docs/img/prenotazione-en.png" alt="Un fruitore prenota una visita, in inglese"></td>
  </tr>
  <tr>
    <td>Il cruscotto del configuratore: fase del ciclo, mesi interessati, corpo dati in sintesi e il prossimo passo evidenziato nel menu.</td>
    <td>Un fruitore che usa l'interfaccia in inglese: le visite prenotabili come agenda divisa per giorno. I titoli lunghi vanno a capo e, su terminali stretti, le tabelle diventano schede.</td>
  </tr>
</table>

<p align="center">
  <img src="docs/img/date-precluse.png" alt="Calendario per le date precluse" width="640"><br>
  <sub>I giorni si scelgono su un calendario: giorni singoli, intervalli come <code>10-14</code>, <code>tutti</code> o <code>nessuno</code>.</sub>
</p>

## Il ciclo mensile

Tutto ruota attorno a un ciclo che il configuratore fa avanzare un passo alla volta: i volontari danno le disponibilità, si genera il piano, si possono modificare luoghi, tipi di visita e volontari, poi i fruitori si iscrivono. Il cruscotto mostra sempre la fase corrente e il passo successivo.

```mermaid
stateDiagram-v2
    direction LR
    state "Disponibilità" as RD
    state "Generazione del piano" as GP
    state "Modifica del corpo dati" as MCD
    state "Iscrizioni" as RI
    [*] --> RD : prima configurazione
    RD --> GP : chiudi le disponibilità
    GP --> MCD : genera il piano
    MCD --> RI : apri le iscrizioni
    RI --> RD : chiudi le iscrizioni
```

I mesi interessati dipendono dalla data. Fino al 15 del mese il mese di riferimento è quello corrente, dal 16 è il successivo. Se il mese di riferimento è *i*, il piano riguarda il mese *i+1*, i volontari indicano le disponibilità per *i+2* e le date precluse si fissano per *i+3*. Per esempio, il 10 dicembre 2026 i volontari scelgono i giorni di febbraio 2027.

Quando si genera il piano, per ogni giorno del mese si crea una visita di ciascun tipo che si svolge in quel giorno della settimana e in quel periodo dell'anno, a patto che:

- il giorno non sia precluso e non sia già passato;
- nello stesso luogo non ci sia un'altra visita in un orario sovrapposto;
- almeno un volontario del tipo sia disponibile quel giorno e non guidi già un'altra visita.

Tra i volontari idonei viene scelto quello con meno visite nel mese, così il carico è distribuito in modo equo.

Ogni visita attraversa poi questi stati:

```mermaid
stateDiagram-v2
    direction LR
    state "Proposta" as P
    state "Completa" as C
    state "Confermata" as OK
    state "Cancellata" as X
    state "Effettuata" as E
    [*] --> P : piano generato
    P --> C : ultimo posto prenotato
    C --> P : un'iscrizione viene disdetta
    P --> OK : minimo raggiunto
    C --> OK : minimo raggiunto
    P --> X : minimo non raggiunto
    OK --> E : giorno dopo la visita
```

Una visita viene confermata o cancellata alla chiusura delle iscrizioni, e comunque il giorno stesso della visita. Il giorno dopo, una visita confermata passa nell'archivio come effettuata.

## Opzioni e configurazione

| Opzione | Significato |
|---|---|
| `--demo` | scenario dimostrativo già popolato (database in memoria) |
| `--lang=it\|en` | lingua dell'interfaccia (altrimenti viene chiesta all'avvio) |
| `--db-url=URL` | URL JDBC del database (predefinito: H2 in `./data/visite-guidate`) |
| `--db-user=UTENTE`, `--db-password=PWD` | credenziali del database |
| `--config=FILE` | file di configurazione (predefinito: `config/application.properties`, se esiste) |
| `--today=AAAA-MM-GG` | usa questa data come "oggi" (per dimostrazioni e prove) |
| `--no-color`, `--color` | disattiva o forza i colori (`NO_COLOR` viene rispettata) |
| `--ascii` | solo caratteri ASCII, per terminali datati |
| `--debug` | mostra i dettagli tecnici degli errori |
| `-h`, `--help` / `-v`, `--version` | aiuto / versione |

Le impostazioni si leggono in quest'ordine: riga di comando, poi variabili d'ambiente (`VISITE_DB_URL`, `VISITE_DB_USER`, `VISITE_DB_PASSWORD`, `VISITE_LANG`, `VISITE_TODAY`), poi `config/application.properties`. Si veda [`config/application.properties.example`](config/application.properties.example).

### Usare MySQL

Il database H2 integrato non richiede installazioni. Per usare MySQL 8 basta indicarlo all'avvio: le tabelle vengono create al primo avvio.

```bash
java -jar target/visite-guidate.jar \
  --db-url="jdbc:mysql://localhost:3306/visite?createDatabaseIfNotExist=true" \
  --db-user=visite --db-password=...
```

### Importare il corpo dati da XML

Durante la prima configurazione si può caricare tutto il corpo dati da un file. Un esempio completo è in [`src/main/resources/demo/corpo-dati.xml`](src/main/resources/demo/corpo-dati.xml):

```xml
<corpoDati>
  <ambitoTerritoriale provincia="Brescia">
    <comune nome="Brescia" cap="25121"/>
  </ambitoTerritoriale>
  <maxPersonePerIscrizione>4</maxPersonePerIscrizione>
  <luoghi>
    <luogo nome="Castello di Brescia">
      <descrizione>Il castello sul colle Cidneo.</descrizione>
      <indirizzo tipo="Via" strada="del Castello" civico="9" comune="Brescia"/>
      <tipoVisita titolo="Il Castello di sera">
        <descrizione>Passeggiata notturna sulle mura.</descrizione>
        <puntoIncontro>Ingresso principale</puntoIncontro>
        <periodo dal="1/11" al="28/2"/>          <!-- facoltativo; può scavalcare l'anno -->
        <giorni>ven</giorni>                     <!-- in italiano o in inglese: "sabato domenica", "sat sun", "tutti" -->
        <orario inizio="20:30" durata="90"/>
        <partecipanti min="5" max="25"/>
        <biglietto>no</biglietto>
        <volontari>
          <volontario username="mrossi"/>        <!-- password facoltativa: se manca è lo username -->
        </volontari>
      </tipoVisita>
    </luogo>
  </luoghi>
</corpoDati>
```

Gli errori indicano il punto esatto, per esempio *Tipo di visita «Il Castello di sera»: La durata deve essere di almeno un minuto.* Le dichiarazioni DOCTYPE e le entità esterne vengono rifiutate.

## Architettura

```mermaid
flowchart TD
    A["app<br/>composition root, opzioni"] --> C["controller<br/>uno per ruolo"]
    C --> V["view<br/>interfaccia a terminale in italiano e inglese"]
    C --> S["service<br/>casi d'uso e transazioni"]
    S --> M["model<br/>regole del dominio"]
    S --> P["persistence<br/>DAO su JDBC"]
    P --> D[("H2 o MySQL")]
```

| Package | Contenuto |
|---|---|
| `model` | Dominio: luoghi, tipi di visita, visite, iscrizioni, utenti, ciclo mensile, generatore del piano. Le regole si controllano qui, con Design by Contract (`assert`, `@pre` e `@post`). Il modello non contiene testi per l'utente: gli errori portano una chiave di traduzione. |
| `service` | Un servizio per ogni gruppo di casi d'uso (accesso, corpo dati, ciclo, disponibilità, iscrizioni). Ogni operazione valida, scrive in un'unica transazione e solo dopo aggiorna la memoria, così memoria e database non divergono mai. Le modifiche al corpo dati passano da una *unit of work* con punti di ripristino. |
| `persistence` | Un DAO per aggregato, solo `PreparedStatement` parametrici, schema creato automaticamente e identico su H2 e MySQL. |
| `controller` / `view` | MVC: i controller guidano il dialogo, le viste si limitano a mostrare e a chiedere. `view.console` contiene tabelle adattive, menu, calendari, stili e alternative ASCII. |
| `i18n` | Testi in due file di 424 chiavi ciascuno, con i plurali, e date e mesi nella lingua scelta. |
| `io` | Import XML protetto. |

Altre scelte da notare:

- **Password** salvate con PBKDF2-HMAC-SHA256 (120.000 iterazioni, sale casuale). Le credenziali iniziali vanno cambiate al primo accesso.
- **Identità**: le entità si confrontano per identità, con id assegnati dal database e non per titolo: due visite dello stesso tipo in giorni diversi non vengono mai confuse.
- **Rimozioni** logiche e a cascata fino a un punto fisso: rimuovere un luogo disattiva i suoi tipi di visita, e anche i volontari rimasti senza tipi vengono disattivati. Lo storico delle visite resta consultabile.
- **Terminale testabile**: l'interfaccia parla con un'interfaccia `Terminale`, così i test pilotano l'intera applicazione da un copione.

## Test

```bash
./mvnw test
```

Ci sono 89 test JUnit 5, eseguiti con le asserzioni attive:

- **modello**: periodi a cavallo d'anno, regole di iscrizione e disdetta, generazione del piano, rimozioni a cascata, ciclo mensile;
- **servizi**: scenari completi su un database H2 in memoria, con la verifica che ogni modifica sopravviva al riavvio;
- **traduzioni**: italiano e inglese hanno le stesse chiavi e gli stessi segnaposto, ogni chiave usata nel codice esiste e ogni chiave viene usata;
- **terminale**: impaginazione delle tabelle a ogni larghezza, a capo, traslitterazione, lettura dell'input;
- **end-to-end**: l'applicazione vera pilotata da un copione, con il configuratore che chiude le iscrizioni, un fruitore che prenota e disdice, il cambio di lingua durante la sessione e il primo avvio con import XML seguito da un riavvio.

I test dei servizi girano anche su un vero server MySQL (8 test in più) quando ne viene indicato uno:

```bash
VISITE_TEST_MYSQL_URL=jdbc:mysql://localhost:3306 VISITE_TEST_MYSQL_USER=root VISITE_TEST_MYSQL_PASSWORD=... ./mvnw test
```

## Versione 2.0

La versione 2.0 è una riscrittura completa del progetto del corso. Mantiene i requisiti e risolve i problemi della prima versione:

- il codice non compilava, lo schema del database mancava e la build dipendeva da un percorso di Windows;
- un'unica connessione JDBC condivisa veniva chiusa dopo la prima query, e i commit intermedi lasciavano dati salvati a metà;
- le date precluse non venivano mai scritte sul database, il numero massimo di persone e alcuni cambi di stato non venivano salvati, e i dati non venivano ricaricati all'avvio;
- il piano ignorava i periodi dei tipi di visita, l'anno era sbagliato a cavallo di capodanno e alcuni mesi mandavano in errore il programma;
- i fruitori non riuscivano ad accedere per una differenza nel nome del ruolo, e i nomi delle tabelle non funzionavano su MySQL sotto Linux;
- le password erano salvate in chiaro e i CAP perdevano gli zeri iniziali.

In più: configurazione guidata e import XML, scenario dimostrativo, interfaccia bilingue, tabelle e calendari adattivi, H2 integrato con MySQL facoltativo e i test automatici.

## Team

Progetto del corso di Ingegneria del Software, Università degli Studi di Brescia, 2025.

**Brilant Gashi** (team lead), **Laiba**, **Roxana**.
