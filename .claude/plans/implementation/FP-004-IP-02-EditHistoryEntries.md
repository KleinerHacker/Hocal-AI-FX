# FP-004 IP-02: Edit History Entries

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `features`, `testing` und `project-docs` laden
* [ ] Status von IP-02 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-003 mit Media-Store-Schreibweg und Geändert-Flag abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Skill `features` lesen; Feature Plan FP-001 zu History-Datenarten und Manifest prüfen
* [ ] Agent `model-explore` starten; Muster von `OriginalEntryData` und `HistoryEntryModel` erfassen
* [ ] Festlegen: `FilterEntryData` trägt Filter-Kennung und Einstellungen als Text-Map
* [ ] Festlegen: `addHistoryEntry(medium, content, data)` legt Version an und setzt das Geändert-Flag
* [ ] Festlegen: Dateiversion und Verhalten bei unbekannter Datenart nach der Regel von FP-001

## Aufgabe 3: Datenart

* [ ] `FilterEntryData` in `lib/model` anlegen; statische Zuordnung `filter` ergänzen
* [ ] `manifest.schema.json` um die Datenart erweitern; gültige und ungültige Beispiele ergänzen
* [ ] Leere und fehlende Einstellungen eindeutig behandeln

## Aufgabe 4: Schreibweg

* [ ] Media-Store-Schreibweg für eine neue Version in `storage.internal` ergänzen
* [ ] Inhalt bleibt wie bei FP-003 geschützt; kein Klartext auf der Platte

## Aufgabe 5: FX-Modell

* [ ] Agent `model-creator` starten; `HistoryEntryModel` für die neue Datenart nachführen
* [ ] `ProjectManager.addHistoryEntry` ergänzen; nur auf dem FX-Thread aufrufbar, Geändert-Flag setzen

## Aufgabe 6: Tests

* [ ] Round Trip: Projekt mit Filter-Eintrag speichern, laden, Einträge und Daten prüfen
* [ ] Schema akzeptiert `filter` mit und ohne Einstellungen
* [ ] Schema lehnt `filter` ohne Kennung ab
* [ ] `addHistoryEntry` setzt das Geändert-Flag und liefert den Inhalt über `resolveContent`
* [ ] Fehlerhafter Aufruf abseits des FX-Threads wird abgewiesen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:lib:hocal-model:build` und `:lib:hocal-fx-model:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-02 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-02 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-02 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
