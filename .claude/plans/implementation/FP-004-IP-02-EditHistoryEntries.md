# FP-004 IP-02: Edit History Entries

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `features`, `testing` und `project-docs` laden
* [ ] Status von IP-02 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-003 mit Media-Store-Schreibweg und Geändert-Flag abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Skill `features` lesen; Feature Plan FP-001 zu History-Datenarten und Manifest prüfen
* [ ] Agent `model-explore` starten; Muster von `OriginalEntryData` und `HistoryEntryModel` erfassen
* [ ] Festlegen: `HistoryEntry` bekommt das Feld `name` als Text; er darf leer sein
* [ ] Festlegen: `FilterEntryData` trägt Filter-Kennung und Einstellungen als Text-Map
* [ ] Festlegen: `CropEntryData` trägt x, y, Breite und Höhe in Bildpixeln
* [ ] Festlegen: `addHistoryEntry(medium, name, content, data)` legt Version an und setzt das Geändert-Flag
* [ ] Festlegen: bearbeitete Versionen werden als PNG geschrieben; die Dateiversion bleibt 1, alte Dateien werden nicht gestützt

## Aufgabe 3: Name und Datenarten

* [ ] Feld `name` in `HistoryEntry` ergänzen, mit Reihenfolge im Manifest und leerem Standardwert
* [ ] `FilterEntryData` und `CropEntryData` in `lib/model` anlegen; statische Zuordnungen `filter` und `crop` ergänzen
* [ ] `manifest.schema.json` um `name` und beide Datenarten erweitern; gültige und ungültige Beispiele ergänzen
* [ ] Leere und fehlende Einstellungen eindeutig behandeln; Rechteck mit Breite oder Höhe unter 1 ablehnen

## Aufgabe 4: Schreibweg

* [ ] Media-Store-Schreibweg für eine neue Version in `storage.internal` ergänzen
* [ ] Inhalt bleibt wie bei FP-003 geschützt; kein Klartext auf der Platte

## Aufgabe 5: FX-Modell

* [ ] Agent `model-creator` starten; `HistoryEntryModel` für die neue Datenart nachführen
* [ ] `ProjectManager.addHistoryEntry` ergänzen; nur auf dem FX-Thread aufrufbar, Geändert-Flag setzen

## Aufgabe 6: Tests

* [ ] Round Trip: Projekt mit Filter- und Crop-Eintrag samt Namen speichern, laden, Einträge und Daten prüfen
* [ ] Schema akzeptiert `filter` mit und ohne Einstellungen
* [ ] Schema lehnt `filter` ohne Kennung und `crop` mit ungültigem Rechteck ab
* [ ] Leerer und nicht leerer Name bleiben beim Round Trip erhalten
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
