# FP-003 IP-06: Image Import

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `ui-styling`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-06 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 und IP-04 abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Namensregel für importierte Medien festlegen: Dateiname ohne Endung, Duplikate nach FP-001-Regeln
* [ ] Verhalten bei nicht lesbarer Datei im Mehrfachimport festlegen: andere trotzdem importieren
* [ ] Zielbehälter festlegen: aktuell gewählter Ordner im Projektbaum, sonst die Projektwurzel

## Aufgabe 3: ProjectManager

* [ ] `ProjectManager.import(target, files: List<File>)` anlegen; Ziel ist ein Ordner oder die Projektwurzel
* [ ] Typ des Ziels ist der FX-Obertyp aus FP-001 IP-04, Spiegel von `ProjectContainer`
* [ ] Je Datei: Bytes lesen, in den Media Store schreiben, `ProjectMedia` mit `original`-Eintrag anlegen
* [ ] Neues Medium in den übergebenen Behälter einfügen
* [ ] Bei Erfolg `markModified()` aus IP-04 aufrufen

## Aufgabe 4: Oberfläche

* [ ] Aktion „Import“ im `MainWindowViewModel` anlegen; Menü und Toolbar aktivieren
* [ ] `FileChooser` mit Filter `ImageIO.getReaderFileSuffixes()` anlegen, Mehrfachauswahl erlauben
* [ ] Aktion liest den gewählten Ordner aus der Baum-Auswahl des Hauptfensters

## Aufgabe 5: Tests

* [ ] Import einer Datei legt ein Medium mit `original`-Verlaufseintrag an
* [ ] Import mehrerer Dateien legt ein Medium je Datei an
* [ ] Import markiert das Projekt als geändert
* [ ] Nicht lesbare Datei im Mehrfachimport; die übrigen werden trotzdem importiert
* [ ] „Import“ fügt die Medien in den gewählten Ordner der Galerie ein
* [ ] „Import“ ohne Ordnerauswahl verwendet die Projektwurzel
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit den voll qualifizierten Gradle-Zielen `:lib:hocal-fx-model:build` und `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-06 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-06 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-06 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
