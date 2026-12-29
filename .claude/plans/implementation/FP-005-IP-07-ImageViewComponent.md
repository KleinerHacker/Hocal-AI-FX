# FP-005 IP-07: Image View Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `component`, `testing` und `project-docs` laden
* [ ] Status von IP-07 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-002 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; Medien-Vorschau aus FP-002 als Vorlage untersuchen
* [ ] Festlegen: `ZoomImageView` hält Bild und Zoomfaktor als Eigenschaften; Zoom liegt zwischen 0,5 und 2,0 in festen Stufen
* [ ] Festlegen: nur Strg + Mausrad zoomt; das Mausrad allein scrollt wie gewohnt
* [ ] Festlegen: skaliert wird der Knoten, nie die Bilddaten
* [ ] Festlegen: Overlay und Mausereignisse laufen über eine Schnittstelle in Bildkoordinaten; die Ansicht kennt keine Werkzeuge

## Aufgabe 3: Anzeige

* [ ] Agent `component-creator` starten; `ZoomImageView`, View, ViewModel und FXML anlegen
* [ ] Bild in einem `ScrollPane` anzeigen; Mindestgröße des Inhalts an den Viewport binden
* [ ] Bild bleibt zentriert, solange es kleiner als der Viewport ist
* [ ] Nicht dekodierbares Bild zeigt das Icon „Inhalt nicht darstellbar“

## Aufgabe 4: Zoom

* [ ] Strg + Mausrad ändert den Zoom in Stufen und begrenzt auf 50 % und 200 %
* [ ] Zoomfaktor als beschreibbare Eigenschaft anbieten, damit das Fenster ihn speichern kann

## Aufgabe 5: Integration

* [ ] Overlay-Platz über dem Bild in Bildkoordinaten anbieten
* [ ] Maus-Hook leitet Ereignisse in Bildkoordinaten an einen von außen gesetzten Handler weiter
* [ ] Nur die linke Maustaste an den Handler weiterleiten
* [ ] Demo `ZoomImageViewDemo` im Quellsatz `demo` anlegen

## Aufgabe 6: Tests

* [ ] Bild erscheint bei 100 % zentriert
* [ ] Zoom stoppt bei 200 % und bei 50 %
* [ ] Mausrad ohne Strg ändert den Zoom nicht und scrollt
* [ ] Kleines Bild bleibt bei jedem Zoom zentriert
* [ ] Maus-Hook liefert Bildkoordinaten, die zum Zoom passen
* [ ] Ziehen mit dem Zuschneiden-Werkzeug liefert bei 50 % und 200 % das richtige Rechteck
* [ ] Overlay liegt auf derselben Bildfläche bei jedem Zoom
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-07 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-07 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-07 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
