# FP-001 IP-01: YAML Structure And JSON Schema

## Aufgabe 1: Vorbereitung

* [ ] Skills `testing` und `project-docs` laden
* [ ] Status von IP-01 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] In `lib/model/build.gradle.kts` `tools.jackson.dataformat:jackson-dataformat-yaml:3.3.1` als `implementation` eintragen
* [ ] In `lib/model/build.gradle.kts` `com.networknt:json-schema-validator:3.0.9` als `testImplementation` eintragen
* [ ] Lizenz-Task über einen Agenten ausführen; bei fehlender Lizenz den Nutzer um Freigabe bitten
* [ ] Prüfen, dass Gradle Jackson auf 3.3.1 auflöst und der Validator damit läuft

## Aufgabe 2: YAML-Struktur festlegen

* [ ] `info` mit `name`, `created`, `modified` festlegen; Zeiten als ISO-8601 in UTC
* [ ] `root` enthält nur `folders` und `media`, ohne `id` und `name`
* [ ] Ordner enthält `id` (UUID), `name`, `folders`, `media`
* [ ] Medium enthält `id`, `name` und `history` mit 1 bis 1000 Einträgen
* [ ] Verlaufseintrag enthält `id`, `extension`, `created`, `change`
* [ ] `extension`: Kleinbuchstaben und Ziffern, 1 bis 16 Zeichen, ohne Punkt
* [ ] `change` verlangt `type`; weitere Eigenschaften bleiben offen
* [ ] Das YAML erhält kein Versionsfeld; die Dateiversion steht nur im Header

## Aufgabe 3: JSON Schema schreiben

* [ ] `project.schema.json` unter `lib/model/src/main/resources/org/pcsoft/app/hocal/model/project/` anlegen
* [ ] Dialekt JSON Schema 2020-12 verwenden, Definitionen für Ordner, Medium, Verlaufseintrag und `change`
* [ ] Jedes Feld mit `description` versehen, auch die ZIP-Abbildung von `id` (Verzeichnis oder `<uuid>.<extension>`)
* [ ] UUID- und Zeitformate als `format` und `pattern` festlegen
* [ ] Namensregel: 1 bis 255 Zeichen, keine Leerzeichen an den Enden, keines der Zeichen `/ \ : * ? " < > |`
* [ ] `additionalProperties: false` überall außer in `change`
* [ ] In den Beschreibungen die Prüfungen nennen, die das Schema nicht leisten kann (Eindeutigkeit, Zyklen)

## Aufgabe 4: Gültige Beispiele

* [ ] Testressourcen unter `lib/model/src/test/resources/org/pcsoft/app/hocal/model/project/valid/` anlegen
* [ ] `empty-project.yaml`: nur `info` und leere Wurzel
* [ ] `nested-folders.yaml`: mehrfach verschachtelte Ordner mit Medien
* [ ] `media-with-history.yaml`: Medium mit mehreren Verlaufseinträgen und unterschiedlichen Endungen
* [ ] `unknown-change.yaml`: Verlaufseintrag mit unbekanntem `change`-Typ und eigenen Eigenschaften
* [ ] Alle Beispieldaten in Englisch schreiben

## Aufgabe 5: Ungültige Beispiele

* [ ] Ordner `invalid/` für Schema-Verstöße anlegen; die erste Zeile jeder Datei nennt den Grund
* [ ] Dateien für: fehlendes `info`, ungültige UUID, falscher Typ, ungültiger Name, fehlendes `type`, unbekanntes Feld
* [ ] Dateien für: leere `history`, ungültige `extension`
* [ ] Ordner `semantic/` für Beispiele anlegen, die das Schema besteht und die IP-03 ablehnt
* [ ] Dateien für: doppelte UUID, doppelter Name unter einem Ordner, erster Eintrag nicht `original`

## Aufgabe 6: Schema-Test

* [ ] Testklasse `ProjectSchemaTest` im Paket `org.pcsoft.app.hocal.model.project` anlegen
* [ ] Test: das Schema ist ein gültiges Schema
* [ ] Test: jedes Beispiel in `valid/` besteht die Prüfung
* [ ] Test: jedes Beispiel in `invalid/` fällt durch; die Anzahl der Meldungen ist größer als null
* [ ] Test: jedes Beispiel in `semantic/` besteht das Schema
* [ ] Jede Testmethode mit ausführlichem KDoc zum Anwendungsfall versehen

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
