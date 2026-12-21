# FP-004 IP-03: Tool Panel Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `component`, `icons`, `testing` und `project-docs` laden
* [ ] Status von IP-03 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-02 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; bestehende Komponenten als Vorlage untersuchen
* [ ] Festlegen: Werkzeug hat Kennung, Text-Schlüssel, Icon, Gruppe, Aktivierung und Mausbehandlung in Bildkoordinaten
* [ ] Festlegen: Werkzeug liefert optional einen Overlay-Knoten, den die Bildkomponente später aufnimmt
* [ ] Festlegen: ein Werkzeug meldet ein Ergebnis nur zusammen mit Name und Eintragsdaten; jede Bildänderung erzeugt einen History-Eintrag
* [ ] Festlegen: eine Registrierungsstelle für Gruppen und Werkzeuge; ein Werkzeug ohne Gruppe ist nicht möglich
* [ ] Festlegen: genau ein Werkzeug ist aktiv; die Wahl wird als Eigenschaft nach außen gemeldet

## Aufgabe 3: Abstraktion

* [ ] Gruppe und Werkzeug als Schnittstellen im Paket der Werkzeuge anlegen
* [ ] Registrierungsstelle anlegen, die Gruppen mit ihren Werkzeugen in fester Reihenfolge liefert

## Aufgabe 4: Komponente

* [ ] Agent `component-creator` starten; `ImageToolPanel` mit View, ViewModel und FXML anlegen
* [ ] `Accordion` mit je einem `TitledPane` pro Gruppe aufbauen; höchstens eine Gruppe ist offen
* [ ] Pro Werkzeug einen `ToggleButton`; ein zweites Werkzeug schaltet das erste ab

## Aufgabe 5: Zuschneiden-Werkzeug

* [ ] `CropTool` in Gruppe „Allgemein“ anlegen
* [ ] Ziehen mit der Maus erzeugt ein Rechteck in Bildkoordinaten
* [ ] Overlay dunkelt während des Ziehens die Fläche außerhalb des Rechtecks ab; das Rechteck selbst bleibt hell
* [ ] Beim Loslassen das Bild auf das Rechteck zuschneiden, als PNG kodieren und mit Namen und `CropEntryData` melden
* [ ] Rechteck außerhalb des Bildes beschneiden; ein Klick ohne Fläche erzeugt kein Ergebnis und keinen Eintrag
* [ ] Overlay verschwindet nach dem Loslassen; keine Griffe zum Ändern des Rechtecks

## Aufgabe 6: Icons, Texte, Demo

* [ ] Icons für Zuschneiden zeichnen und registrieren; Texte und Übersetzungen über `translator` anlegen
* [ ] Demo `ImageToolPanelDemo` im Quellsatz `demo` anlegen

## Aufgabe 7: Tests

* [ ] Gruppe „Allgemein“ zeigt das Zuschneiden-Werkzeug
* [ ] Aktivieren eines zweiten Werkzeugs deaktiviert das erste
* [ ] Ziehen erzeugt ein Rechteck in Bildkoordinaten, auch bei Zoom 50 % und 200 %
* [ ] Overlay deckt nur die Fläche außerhalb des Rechtecks ab und verschwindet nach dem Loslassen
* [ ] Loslassen meldet das zugeschnittene Bild mit Name und `CropEntryData`
* [ ] Ein Klick ohne Fläche meldet kein Ergebnis
* [ ] Rechteck außerhalb des Bildes wird beschnitten
* [ ] Höchstens eine Gruppe des Akkordeons ist offen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 8: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-03 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-03 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-03 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
