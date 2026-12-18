# FP-003 IP-07: Gallery Selection And Export

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `component`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-07 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; Mehrfachauswahl des bestehenden Kachel-Steuerelements prüfen
* [ ] Festlegen: Auswahl als Eigenschaft von außen lesbar, wie die Ordnerauswahl des Projektbaums
* [ ] Namenskollision beim Ordner-Export festlegen, laut Feature Plan Abschnitt 9
* [ ] Dateiname-Vorbelegung beim Einzel-Export festlegen: gespeicherter Name plus Endung

## Aufgabe 3: Galerie-Auswahl

* [ ] `Gallery`/`GalleryViewModel` um eine Mehrfachauswahl-Eigenschaft erweitern
* [ ] Auswahl bleibt bei Änderungen am Modell stabil, soweit das Medium noch existiert
* [ ] Austausch des gebundenen Ordners leert die Auswahl

## Aufgabe 4: Export

* [ ] Aktion „Export“ im `MainWindowViewModel` anlegen; aktiv nur bei nicht leerer Auswahl
* [ ] Ein ausgewähltes Medium: `FileChooser` vorbelegt, `resolveContent` in die Zieldatei schreiben
* [ ] Mehrere ausgewählte Medien: `DirectoryChooser`, jedes `resolveContent` unter Name und Endung schreiben
* [ ] Export ruft `markModified()` nicht auf

## Aufgabe 5: Tests

* [ ] Auswahl einer und mehrerer Kacheln meldet sich korrekt nach außen
* [ ] „Export“ ist deaktiviert ohne Auswahl
* [ ] Export eines Mediums schreibt dessen Inhalt in die gewählte Datei
* [ ] Export mehrerer Medien schreibt sie in den gewählten Ordner unter Name und Endung
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-07 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-07 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-07 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
