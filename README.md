# Visite Guidate

**A terminal application for planning guided tours:** places, tour types, volunteers, a monthly plan and visitor bookings. Bilingual (Italian and English), ready to run with no setup, and covered by automated tests.

**English** · [Italiano](README.it.md)

![Java 17+](https://img.shields.io/badge/Java-17%2B-E76F00?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
![Database](https://img.shields.io/badge/database-H2%20%7C%20MySQL%208-4479A1?logo=mysql&logoColor=white)
![Tests](https://img.shields.io/badge/tests-89%20JUnit%205-2ea44f)
![UI](https://img.shields.io/badge/UI-Italiano%20%7C%20English-8A2BE2)

<p align="center">
  <img src="docs/img/avvio.png" alt="Start screen of the demo: banner, demo accounts and main menu" width="880">
</p>

## What it does

An organisation runs guided tours of the places in its area. The demo uses real sites in the province of Brescia: Santa Giulia, the Capitolium, the Castle, the Vittoriale, the Grotte di Catullo and others. Three kinds of users share the application:

| Role | What they can do |
|---|---|
| **Configurator** | Defines the area (province and municipalities), the places, the tour types and the volunteers who lead them, step by step or by importing an XML file. Sets the excluded dates and the maximum group size per booking. Moves the monthly cycle forward: closes the availability round, generates the plan, edits the data and opens or closes bookings. |
| **Volunteer** | Sees the tour types they lead, picks the days they are available on a calendar, and checks the tours assigned to them with the booking codes to expect at the meeting point. |
| **Visitor** | Signs up, browses the programme, books a tour for a group and gets a code such as `VG-7K2M9Q`, then checks or cancels their bookings. |

The whole interface can be switched between **Italian and English** at any time: at startup, from any menu, or with `--lang`.

## Quick start

You need **JDK 17 or newer**. Maven comes with the project (`mvnw`), and the database is embedded.

```bash
./mvnw package
```

```bash
java -jar target/visite-guidate.jar --demo
```

On Windows use `mvnw.cmd package`. The `--demo` option starts from a realistic scenario in an in-memory database: 8 places, 12 tour types and 8 volunteers, a plan already generated for the coming month, bookings open and some of them already made.

| Account | Username | Password |
|---|---|---|
| Configurator | `admin` | `admin` |
| Volunteers | `mrossi`, `lbianchi`, `gverdi`, `aricci`, `cgalli`, `emarino`, `fcolombo`, `sferrari` | same as the username |
| Visitors | `anna`, `luca`, `giulia`, `marco` | same as the username |

Without `--demo` the data is saved in `./data/` and survives restarts. On the first start, sign in as `admin` / `admin`: the application asks for a new password, then offers three ways to set up the system: a guided setup, an XML file, or the demo data.

Some useful variations:

```bash
java -jar target/visite-guidate.jar --demo --lang=en          # skip the language question
java -jar target/visite-guidate.jar --demo --today=2027-01-20 # pretend it is another day
java -jar target/visite-guidate.jar --ascii --no-color        # for very old terminals
```

Type `annulla` or `cancel` at any prompt to back out of the current operation.

## Screenshots

<table>
  <tr>
    <td width="50%"><img src="docs/img/configuratore.png" alt="Configurator dashboard and menu"></td>
    <td width="50%"><img src="docs/img/prenotazione-en.png" alt="Visitor booking a tour, in English"></td>
  </tr>
  <tr>
    <td>The configurator's dashboard: phase of the cycle, months involved, data at a glance, and the next step highlighted in the menu.</td>
    <td>A visitor in English: bookable tours as an agenda grouped by day. Long titles wrap, and on narrow terminals tables turn into cards.</td>
  </tr>
</table>

<p align="center">
  <img src="docs/img/date-precluse.png" alt="Calendar for excluded dates" width="640"><br>
  <sub>Days are chosen on a calendar: single days, ranges such as <code>10-14</code>, <code>all</code> or <code>none</code>.</sub>
</p>

## The monthly cycle

Everything revolves around a cycle the configurator moves forward one step at a time: volunteers give their availability, the plan is generated, places, tour types and volunteers can be edited, then visitors book. The dashboard always shows the current phase and the next step.

```mermaid
stateDiagram-v2
    direction LR
    state "Availability" as RD
    state "Plan generation" as GP
    state "Data editing" as MCD
    state "Bookings" as RI
    [*] --> RD : first configuration
    RD --> GP : close availability
    GP --> MCD : generate the plan
    MCD --> RI : open bookings
    RI --> RD : close bookings
```

Which months are involved depends on the date. Up to the 15th of a month, the reference month is the current one; from the 16th it is the next one. With reference month *i*, the plan covers month *i+1*, volunteers give their availability for *i+2*, and excluded dates are set for *i+3*. For example, on 10 December 2026 volunteers pick their days in February 2027.

When the plan is generated, each day of the month gets one tour of every tour type that runs that weekday and season, as long as:

- the day is not excluded and has not already passed;
- no other tour takes place at the same place at an overlapping time;
- at least one of the type's volunteers is available that day and is not already leading another tour.

Among the eligible volunteers, the one with the fewest tours that month is chosen, so the work is shared fairly.

Each tour then moves through these states:

```mermaid
stateDiagram-v2
    direction LR
    state "Proposed" as P
    state "Full" as C
    state "Confirmed" as OK
    state "Cancelled" as X
    state "Done" as E
    [*] --> P : plan generated
    P --> C : last place booked
    C --> P : a booking is cancelled
    P --> OK : minimum reached
    C --> OK : minimum reached
    P --> X : minimum not reached
    OK --> E : day after the tour
```

A tour is confirmed or cancelled when bookings close, and in any case on the day of the tour. The day after, a confirmed tour is archived as done.

## Options and configuration

| Option | Meaning |
|---|---|
| `--demo` | ready-made demo scenario (in-memory database) |
| `--lang=it\|en` | interface language (otherwise asked at startup) |
| `--db-url=URL` | JDBC URL of the database (default: H2 in `./data/visite-guidate`) |
| `--db-user=USER`, `--db-password=PWD` | database credentials |
| `--config=FILE` | configuration file (default: `config/application.properties`, if present) |
| `--today=YYYY-MM-DD` | use this date as "today" (for demos and tests) |
| `--no-color`, `--color` | disable or force colours (`NO_COLOR` is respected) |
| `--ascii` | ASCII characters only, for legacy terminals |
| `--debug` | show technical details of errors |
| `-h`, `--help` / `-v`, `--version` | help / version |

Settings are read in this order: command line, then environment variables (`VISITE_DB_URL`, `VISITE_DB_USER`, `VISITE_DB_PASSWORD`, `VISITE_LANG`, `VISITE_TODAY`), then `config/application.properties`. See [`config/application.properties.example`](config/application.properties.example).

### Using MySQL

The default embedded H2 database needs no installation. To use MySQL 8 instead, point the application at it. The tables are created on the first start.

```bash
java -jar target/visite-guidate.jar \
  --db-url="jdbc:mysql://localhost:3306/visite?createDatabaseIfNotExist=true" \
  --db-user=visite --db-password=...
```

### Importing the initial data from XML

The whole data set can be loaded from a file during the first configuration. A complete example is in [`src/main/resources/demo/corpo-dati.xml`](src/main/resources/demo/corpo-dati.xml):

```xml
<corpoDati>
  <ambitoTerritoriale provincia="Brescia">
    <comune nome="Brescia" cap="25121"/>
  </ambitoTerritoriale>
  <maxPersonePerIscrizione>4</maxPersonePerIscrizione>
  <luoghi>
    <luogo nome="Castello di Brescia">
      <descrizione>The castle on the Cidneo hill.</descrizione>
      <indirizzo tipo="Via" strada="del Castello" civico="9" comune="Brescia"/>
      <tipoVisita titolo="Il Castello di sera">
        <descrizione>Night walk along the walls.</descrizione>
        <puntoIncontro>Main gate</puntoIncontro>
        <periodo dal="1/11" al="28/2"/>          <!-- optional; may span the new year -->
        <giorni>ven</giorni>                     <!-- Italian or English: "fri", "sabato domenica", "tutti" -->
        <orario inizio="20:30" durata="90"/>
        <partecipanti min="5" max="25"/>
        <biglietto>no</biglietto>
        <volontari>
          <volontario username="mrossi"/>        <!-- password: optional, defaults to the username -->
        </volontari>
      </tipoVisita>
    </luogo>
  </luoghi>
</corpoDati>
```

Errors point to the exact spot, for example *Tour type "Il Castello di sera": The duration must be at least one minute.* DOCTYPE declarations and external entities are rejected.

## Architecture

```mermaid
flowchart TD
    A["app<br/>composition root, options"] --> C["controller<br/>one per role"]
    C --> V["view<br/>terminal UI in Italian and English"]
    C --> S["service<br/>use cases and transactions"]
    S --> M["model<br/>domain rules"]
    S --> P["persistence<br/>DAOs on JDBC"]
    P --> D[("H2 or MySQL")]
```

| Package | Contents |
|---|---|
| `model` | Domain: places, tour types, tours, bookings, users, monthly cycle, plan generator. Rules are checked here, with Design by Contract (`assert`, `@pre` and `@post`). The model contains no user-facing text: errors carry a translation key. |
| `service` | One service per use case group (access, data, cycle, availability, bookings). Each operation validates, writes in a single transaction, and only then updates memory, so memory and database never diverge. Edits to the data go through a *unit of work* with restore points. |
| `persistence` | One DAO per aggregate, parameterised `PreparedStatement`s only, schema created automatically and identical on H2 and MySQL. |
| `controller` / `view` | MVC: controllers drive the dialogue, views only display and ask. `view.console` has adaptive tables, menus, calendars, styles and ASCII fallbacks. |
| `i18n` | Messages in two bundles of 424 keys each, with plurals, and dates and months in the chosen language. |
| `io` | Hardened XML import. |

Other choices worth noting:

- **Passwords** are stored with PBKDF2-HMAC-SHA256 (120,000 iterations, random salt). Initial credentials must be changed at the first sign-in.
- **Identity**: entities are compared by identity, with ids assigned by the database, not by title: two tours of the same type on different days are never mixed up.
- **Deletions** are logical and cascade to a fixed point: removing a place deactivates its tour types, and volunteers left without a tour type are deactivated too. The history of past tours stays available.
- **Testable terminal**: the UI talks to a `Terminale` interface, so the tests drive the whole application from a script.

## Tests

```bash
./mvnw test
```

There are 89 JUnit 5 tests, run with assertions enabled:

- **model**: periods that span the new year, booking and cancellation rules, plan generation, cascading removals, the monthly cycle;
- **service**: full scenarios on an in-memory H2 database, checking that every change survives a restart;
- **i18n**: Italian and English have the same keys and placeholders, every key used in the code exists, and every key is used;
- **terminal**: table layout at every width, text wrapping, transliteration, input parsing;
- **end-to-end**: the real application driven by a script, covering the configurator closing bookings, a visitor booking and cancelling, a language switch mid-session, and the first start with an XML import followed by a restart.

The service tests also run against a real MySQL server (8 more tests) when one is configured:

```bash
VISITE_TEST_MYSQL_URL=jdbc:mysql://localhost:3306 VISITE_TEST_MYSQL_USER=root VISITE_TEST_MYSQL_PASSWORD=... ./mvnw test
```

## Version 2.0

Version 2.0 is a full rewrite of the course project. It keeps the requirements and fixes the problems of the first version:

- the code did not compile, the database schema was missing and the build depended on a Windows path;
- a single shared JDBC connection was closed after the first query, and intermediate commits left half-saved data;
- the excluded dates were never written to the database, the maximum group size and some state changes were not persisted, and the data was not reloaded at startup;
- the plan ignored the tour types' periods, the year was wrong across the new year, and some months crashed;
- visitors could not sign in because of a mismatch in the role name, and table names broke on MySQL under Linux;
- passwords were stored in plain text, and postcodes lost their leading zeros.

On top of that: a guided setup and XML import, a demo scenario, the bilingual interface, adaptive tables and calendars, embedded H2 with optional MySQL, and the automated tests.

## Team

A project for the Software Engineering course (*Ingegneria del Software*) at the University of Brescia, 2025.

**Brilant Gashi** (team lead), **Laiba**, **Roxana**.
