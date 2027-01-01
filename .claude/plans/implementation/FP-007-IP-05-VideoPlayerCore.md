# FP-007 IP-05: Video Player Core

## Aufgabe 1: Vorbereitung

* [ ] Skills `component`, `fx-component-lifecycle`, `ui-architecture`, `ui-async`, `ui-tooling` laden
* [ ] Skills `testing` und `project-docs` laden
* [ ] Prüfen, dass IP-02 abgeschlossen ist
* [ ] Status von IP-05 in der Statusdatei auf `IN_PROGRESS` setzen

## Aufgabe 2: Prototyp mit Messung

* [ ] 1080p-Video mit 30 Bildern pro Sekunde aus verschlüsselter Quelle dekodieren
* [ ] Messen: Bildverlust im Dauerlauf, Abstand von Bild und Ton, Dauer eines Sprungs
* [ ] Grenzen: kein Bildverlust, Abstand unter 50 ms, Sprung unter einer Sekunde
* [ ] Messwerte dem Nutzer vorlegen
* [ ] Bei verfehlten Grenzen anhalten und den Nutzer neu entscheiden lassen

## Aufgabe 3: Dekodieren in `lib/video`

* [ ] Bild als BGRA und Ton als PCM aus je einem FFmpeg-Prozess lesen
* [ ] Ausgaben nur über Verbindungen lesen, die fremde Prozesse nicht abgreifen können
* [ ] Bilder auf die angeforderte Größe verkleinern, Drehung und Seitenverhältnis beachten
* [ ] Zeitstempel für Videos mit wechselnder Bildrate verwenden
* [ ] Sprung startet die Prozesse an der neuen Stelle neu
* [ ] Schließen und Beenden der Anwendung stoppen alle Prozesse und den Server

## Aufgabe 4: Steuerung in `lib/video`

* [ ] `VideoPlayer` mit Öffnen, Abspielen, Pause, Springen, Schleife, Lautstärke, Schließen
* [ ] Zustand, Position und Fehler über einen Beobachter aus reinen Kotlin-Typen melden
* [ ] Tonausgabe über `javax.sound` hinter einer austauschbaren Schnittstelle
* [ ] Position der Tonausgabe ist der Takt der Bilder
* [ ] Videos ohne Ton oder ohne Tongerät takten über `AppClock`
* [ ] `VideoFrameSink` übernimmt Puffer und gibt sie zurück; feste Anzahl Puffer

## Aufgabe 5: Brücke in `app/ui`

* [ ] Agent `component-explore`, danach `component-creator` für die Komponente `VideoView`
* [ ] `VideoView` zeigt Bilder über `PixelBuffer` in einer `ImageView`
* [ ] Übergabe an den FX-Thread; nicht darstellbare Bilder verwerfen
* [ ] Eigenschaften für Quelle, Zustand, Position, Dauer und Lautstärke
* [ ] Controller öffnet und schließt den Player, ausgeblendete Komponente gibt alles frei

## Aufgabe 6: Regeln

* [ ] Skill `ui-async`: Wiedergabe und Server dürfen eigene Threads führen, kein `AsyncTask`
* [ ] Architekturregel um den Player und die Brücke ergänzen

## Aufgabe 7: Tests

* [ ] Abspielen, Pause, Sprung, Schleife, Ende mit ersetzter Tonausgabe ohne Soundkarte
* [ ] Videos ohne Ton, mit wechselnder Bildrate, mit Drehung
* [ ] Fehler: defektes Video, fehlendes FFmpeg, abgebrochener Prozess
* [ ] Nach dem Schließen laufen weder Prozesse noch Server noch Threads
* [ ] `VideoViewIT`: Anzeige, Steuerung, Freigabe beim Ausblenden
* [ ] Lasttest mit 1080p als Beleg der Messgrenzen

## Aufgabe 8: Dokumentation und Build

* [ ] KDoc, README prüfen; CHANGELOG nur bei sichtbarer Änderung ergänzen
* [ ] Build über einen Agenten: `:lib:video:build` und `:app:hocal-ui:build`
* [ ] Fehler beheben und Ergebnis melden

## Aufgabe 9: Abschluss

* [ ] Statusdatei: IP-05 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-05 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
