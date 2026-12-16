# FP-001 IP-02: Kotlin Data Classes And Codec

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `testing` und `project-docs` laden
* [ ] Status von IP-02 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 abgeschlossen ist und die Beispieldateien vorliegen
* [ ] Vermerk: Die Spiegelregel des Skills `fx-model` wird erst durch IP-04 im selben Branch erfüllt

## Aufgabe 2: Datenklassen

* [ ] Paket `org.pcsoft.app.hocal.model.project` in `lib/model/src/main/kotlin` anlegen
* [ ] `Project(info, root)` als Datenklasse mit `var`-Feldern und Standardwerten anlegen
* [ ] `ProjectInfo(name, created, modified)` anlegen
* [ ] `ProjectFolder(id, name, folders, media)` anlegen; die Wurzel ist ein `ProjectFolder` mit Nil-UUID und leerem Namen
* [ ] `ProjectMedia(id, name, history)` anlegen
* [ ] `HistoryEntry(id, extension, created, change)` anlegen
* [ ] `id` erhält als Standard `UUID.randomUUID()`, Zeiten sind `Instant`, Listen sind `MutableList`
* [ ] Jedes öffentliche Mitglied mit KDoc versehen

## Aufgabe 3: Änderungstypen

* [ ] Interface `HistoryChange` mit der Eigenschaft `type` anlegen
* [ ] `OriginalChange` mit dem Typ `original` anlegen
* [ ] `UnknownChange` mit `type` und den rohen Eigenschaften als Map anlegen
* [ ] `HistoryChangeRegistry` anlegen: Typ-Kennung auf Klasse abbilden, `original` ist vorregistriert
* [ ] Unbekannte Typ-Kennungen werden zu `UnknownChange`
* [ ] Doppelte Registrierung derselben Kennung mit anderer Klasse wird abgelehnt

## Aufgabe 4: Konstanten und Fehler

* [ ] `ProjectFormat` anlegen: Dateiversion `1`, YAML-Name `project.yaml`, Nil-UUID
* [ ] In `ProjectFormat` die Grenzen ablegen: Namenslänge 255, Verlauf 1 bis 1000, Endung 1 bis 16 Zeichen
* [ ] Paket `org.pcsoft.app.hocal.model.project.yaml` anlegen
* [ ] `ProjectYamlException` als typisierten Fehler mit Ursache und Position anlegen

## Aufgabe 5: YAML-Codec

* [ ] `ProjectYaml` mit `read(InputStream)` und `write(Project, OutputStream)` anlegen
* [ ] Varianten `readString` und `writeString` für Tests und Meldungen anlegen
* [ ] Mapper mit Standard-Konstruktor und Settern konfigurieren, ohne Kotlin-Jackson-Modul
* [ ] Zeiten in UTC schreiben, UUIDs klein schreiben, Feldreihenfolge fest vorgeben
* [ ] Unbekannte Felder außerhalb von `change` ablehnen
* [ ] `change` über die Registry lesen und schreiben; `UnknownChange` schreibt seine Eigenschaften unverändert zurück
* [ ] Streams werden nicht geschlossen
* [ ] Jede strukturelle Verletzung (Typ, Pflichtfeld, UUID, Zeit) wird zu `ProjectYamlException`

## Aufgabe 6: Moduldeskriptor und Build

* [ ] `module-info.java` von `lib/model` ergänzen: `requires` der Jackson-Module, Namen aus der Jackson-Dokumentation
* [ ] Pakete `project` und `project.yaml` exportieren
* [ ] Pakete `project` und `project.yaml` für das Databind-Modul von Jackson öffnen
* [ ] Prüfen, dass `build.gradle.kts` mit Modul-Plugin und Kotlin-Quellen den Deskriptor trägt

## Aufgabe 7: Entwicklertests

* [ ] Testpakete spiegeln die Produktionspakete
* [ ] Tests für Standardwerte und Gleichheit der Datenklassen
* [ ] Tests für `HistoryChangeRegistry`: bekannt, unbekannt, doppelt
* [ ] Tests für den Codec: Lesen, Schreiben, Rundlauf, Zeitzonen, Strom bleibt offen
* [ ] Tests für strukturell ungültige Beispiele aus `invalid/`: typisierter Fehler
* [ ] Namens-, Limit- und Eindeutigkeitsfehler sind nicht Teil dieses Plans; sie prüft IP-03
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 8: Regressionstests

* [ ] `ProjectYamlRT` anlegen; jedes Beispiel aus `valid/` lesen, wieder schreiben und als YAML-Baum vergleichen
* [ ] Test, dass `unknown-change.yaml` den unbekannten Typ samt Eigenschaften unverändert zurückschreibt
* [ ] Test, dass das Schema aus IP-01 jede geschriebene Ausgabe akzeptiert

## Aufgabe 9: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-02 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-02 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
