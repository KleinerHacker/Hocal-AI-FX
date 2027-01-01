# FP-007 IP-06: Video Editor Window

## Aufgabe 1: Vorbereitung

* [x] Skills `features`, `window`, `component`, `fx-component-lifecycle`, `ui-architecture`, `ui-styling` laden
* [x] Skills `icons`, `yaml`, `translation`, `testing`, `ci-pipeline`, `project-docs` laden
* [x] Prüfen, dass IP-04 und IP-05 abgeschlossen sind
* [x] Status von IP-06 in der Statusdatei auf `IN_PROGRESS` setzen

## Aufgabe 2: Festlegungen

* [x] Nutzer nach den Fenstereigenschaften fragen; Vorschlag: wie der Image-Editor
* [x] Agent `window-explore` untersucht `ImageEditorWindow`
* [x] Agent `window-creator` legt `VideoEditorWindow` an
* [x] An Bilder gebundene Teile von Filter-, Verlaufs- und Statuskomponenten für beide Fenster öffnen

## Aufgabe 3: Rahmen und Mitte

* [x] Fenster mit View, ViewModel, Controller und FXML im `MenuChromePane`
* [x] Ribbon mit einem leeren Tab „Ansicht“, ohne Datei-Reiter
* [x] Titel `<Medienname> - Hocal AI`
* [x] `VideoView` in der Mitte, Video startet pausiert und läuft nicht in Schleife
* [x] Leiste mit Abspielen und Pause, Positionsregler, Zeit und Lautstärke
* [x] Leertaste schaltet zwischen Abspielen und Pause

## Aufgabe 4: Seitenbereiche

* [x] Links `SideTabBar` „Werkzeuge“ mit Knopf „Filmsequenz zuschneiden“ ohne Funktion
* [x] Rechts Filter nach Kategorie wie im Image-Editor; Klick bewirkt nichts
* [x] Rechts Tab „KI“ wie im Image-Editor, ohne Funktion
* [x] Rechts unten Verlauf des Mediums, Auswahl markiert nur
* [x] Verlauf animiert nach `historyVideoPreview`

## Aufgabe 5: Statusleiste und Fensterzustand

* [x] Links Auflösung, Trenner, Länge, Trenner, Größe des Videos
* [x] Rechts Zahl der Versionen, Gesamtgröße und Hintergrundaufgaben, keine GPU-Warnung
* [x] Neuer Eintrag `videoEditorWindow` in `status.yaml` mit Datenklassen und Schema
* [x] Lautstärke mit dem Fensterzustand merken
* [x] Nötige Icons per Agent `icon-creator`
* [x] Englische Schlüssel anlegen, Deutsch ausschließlich per `translator`-Agent

## Aufgabe 6: Demo und Screenshots

* [x] `VideoEditorWindowDemo` mit erzeugtem Beispielvideo über das echte Fenster
* [x] Screenshot-Tour um das Videofenster ergänzen

## Aufgabe 7: Tests

* [x] `VideoEditorWindowIT`: Aufbau, Abspielen, Pause, Springen, Lautstärke, Leertaste
* [x] Zuschneiden, Filter und KI ändern weder Projekt noch Anzeige
* [x] Statusleiste zeigt die Werte des Videos
* [x] Verlauf: Anzeige, Auswahl, Animation nach Einstellung
* [x] Fensterzustand wird gespeichert und wiederhergestellt
* [x] Schließen beendet alle Prozesse
* [x] Controller-Test ohne Fenster
* [x] Tests des Image-Editors bleiben grün

## Aufgabe 8: Dokumentation und Build

* [x] Skill `window`: Videofenster als weiteres Ribbon- und Editorfenster nennen
* [x] KDoc, README prüfen; CHANGELOG erst mit sichtbarem Zugang ergänzen
* [ ] Build über einen Agenten mit `:app:hocal-ui:build`
* [ ] Nutzer bitten, die Demo auf seinem System auf Ruckeln und Ton zu prüfen

## Aufgabe 9: Abschluss

* [ ] Statusdatei: IP-06 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-06 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
