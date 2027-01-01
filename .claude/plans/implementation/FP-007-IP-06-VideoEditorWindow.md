# FP-007 IP-06: Video Editor Window

## Aufgabe 1: Vorbereitung

* [ ] Skills `features`, `window`, `component`, `fx-component-lifecycle`, `ui-architecture`, `ui-styling` laden
* [ ] Skills `icons`, `yaml`, `translation`, `testing`, `ci-pipeline`, `project-docs` laden
* [ ] Prüfen, dass IP-04 und IP-05 abgeschlossen sind
* [ ] Status von IP-06 in der Statusdatei auf `IN_PROGRESS` setzen

## Aufgabe 2: Festlegungen

* [ ] Nutzer nach den Fenstereigenschaften fragen; Vorschlag: wie der Image-Editor
* [ ] Agent `window-explore` untersucht `ImageEditorWindow`
* [ ] Agent `window-creator` legt `VideoEditorWindow` an
* [ ] An Bilder gebundene Teile von Filter-, Verlaufs- und Statuskomponenten für beide Fenster öffnen

## Aufgabe 3: Rahmen und Mitte

* [ ] Fenster mit View, ViewModel, Controller und FXML im `MenuChromePane`
* [ ] Ribbon mit einem leeren Tab „Ansicht“, ohne Datei-Reiter
* [ ] Titel `<Medienname> - Hocal AI`
* [ ] `VideoView` in der Mitte, Video startet pausiert und läuft nicht in Schleife
* [ ] Leiste mit Abspielen und Pause, Positionsregler, Zeit und Lautstärke
* [ ] Leertaste schaltet zwischen Abspielen und Pause

## Aufgabe 4: Seitenbereiche

* [ ] Links `SideTabBar` „Werkzeuge“ mit Knopf „Filmsequenz zuschneiden“ ohne Funktion
* [ ] Rechts Filter nach Kategorie wie im Image-Editor; Klick bewirkt nichts
* [ ] Rechts Tab „KI“ wie im Image-Editor, ohne Funktion
* [ ] Rechts unten Verlauf des Mediums, Auswahl markiert nur
* [ ] Verlauf animiert nach `historyVideoPreview`

## Aufgabe 5: Statusleiste und Fensterzustand

* [ ] Links Auflösung, Trenner, Länge, Trenner, Größe des Videos
* [ ] Rechts Zahl der Versionen, Gesamtgröße und Hintergrundaufgaben, keine GPU-Warnung
* [ ] Neuer Eintrag `videoEditorWindow` in `status.yaml` mit Datenklassen und Schema
* [ ] Lautstärke mit dem Fensterzustand merken
* [ ] Nötige Icons per Agent `icon-creator`
* [ ] Englische Schlüssel anlegen, Deutsch ausschließlich per `translator`-Agent

## Aufgabe 6: Demo und Screenshots

* [ ] `VideoEditorWindowDemo` mit erzeugtem Beispielvideo über das echte Fenster
* [ ] Screenshot-Tour um das Videofenster ergänzen

## Aufgabe 7: Tests

* [ ] `VideoEditorWindowIT`: Aufbau, Abspielen, Pause, Springen, Lautstärke, Leertaste
* [ ] Zuschneiden, Filter und KI ändern weder Projekt noch Anzeige
* [ ] Statusleiste zeigt die Werte des Videos
* [ ] Verlauf: Anzeige, Auswahl, Animation nach Einstellung
* [ ] Fensterzustand wird gespeichert und wiederhergestellt
* [ ] Schließen beendet alle Prozesse
* [ ] Controller-Test ohne Fenster
* [ ] Tests des Image-Editors bleiben grün

## Aufgabe 8: Dokumentation und Build

* [ ] Skill `window`: Videofenster als weiteres Ribbon- und Editorfenster nennen
* [ ] KDoc, README prüfen; CHANGELOG erst mit sichtbarem Zugang ergänzen
* [ ] Build über einen Agenten mit `:app:hocal-ui:build`
* [ ] Nutzer bitten, die Demo auf seinem System auf Ruckeln und Ton zu prüfen

## Aufgabe 9: Abschluss

* [ ] Statusdatei: IP-06 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-06 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
