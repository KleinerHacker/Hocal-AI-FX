# FP-007 IP-05: Video Player Core

## Aufgabe 1: Vorbereitung

* [x] Skills `component`, `fx-component-lifecycle`, `ui-architecture`, `ui-async`, `ui-tooling` laden
* [x] Skills `testing` und `project-docs` laden
* [x] Prüfen, dass IP-02 abgeschlossen ist
* [x] Status von IP-05 in der Statusdatei auf `IN_PROGRESS` setzen

## Aufgabe 2: Prototyp mit Messung

* [x] 1080p-Video mit 30 Bildern pro Sekunde aus verschlüsselter Quelle dekodieren
* [x] Messen: Bildverlust im Dauerlauf, Abstand von Bild und Ton, Dauer eines Sprungs
* [x] Grenzen: kein Bildverlust, Abstand unter 50 ms, Sprung unter einer Sekunde
* [x] Messwerte dem Nutzer vorlegen
* [x] Bei verfehlten Grenzen anhalten und den Nutzer neu entscheiden lassen

## Aufgabe 3: Dekodieren in `lib/video`

* [x] Bild als BGRA und Ton als PCM aus je einem FFmpeg-Prozess lesen
* [x] Ausgaben nur über Verbindungen lesen, die fremde Prozesse nicht abgreifen können
* [x] Bilder auf die angeforderte Größe verkleinern, Drehung und Seitenverhältnis beachten
* [x] Zeitstempel für Videos mit wechselnder Bildrate verwenden
* [x] Sprung startet die Prozesse an der neuen Stelle neu
* [x] Schließen und Beenden der Anwendung stoppen alle Prozesse und den Server

## Aufgabe 4: Steuerung in `lib/video`

* [x] `VideoPlayer` mit Öffnen, Abspielen, Pause, Springen, Schleife, Lautstärke, Schließen
* [x] Zustand, Position und Fehler über einen Beobachter aus reinen Kotlin-Typen melden
* [x] Tonausgabe über `javax.sound` hinter einer austauschbaren Schnittstelle
* [x] Position der Tonausgabe ist der Takt der Bilder
* [x] Videos ohne Ton oder ohne Tongerät takten über `AppClock`
* [x] `VideoFrameSink` übernimmt Puffer und gibt sie zurück; feste Anzahl Puffer

## Aufgabe 5: Brücke in `app/ui`

* [x] Agent `component-explore`, danach `component-creator` für die Komponente `VideoView`
* [x] `VideoView` zeigt Bilder über `PixelBuffer` in einer `ImageView`
* [x] Übergabe an den FX-Thread; nicht darstellbare Bilder verwerfen
* [x] Eigenschaften für Quelle, Zustand, Position, Dauer und Lautstärke
* [x] Controller öffnet und schließt den Player, ausgeblendete Komponente gibt alles frei

## Aufgabe 6: Regeln

* [x] Skill `ui-async`: Wiedergabe und Server dürfen eigene Threads führen, kein `AsyncTask`
* [x] Architekturregel um den Player und die Brücke ergänzen

## Aufgabe 7: Tests

* [x] Abspielen, Pause, Sprung, Schleife, Ende mit ersetzter Tonausgabe ohne Soundkarte
* [x] Videos ohne Ton, mit wechselnder Bildrate, mit Drehung
* [x] Fehler: defektes Video, fehlendes FFmpeg, abgebrochener Prozess
* [x] Nach dem Schließen laufen weder Prozesse noch Server noch Threads
* [x] `VideoViewIT`: Anzeige, Steuerung, Freigabe beim Ausblenden
* [x] Lasttest mit 1080p als Beleg der Messgrenzen

## Aufgabe 8: Dokumentation und Build

* [x] KDoc, README prüfen; CHANGELOG nur bei sichtbarer Änderung ergänzen
* [ ] Build über einen Agenten: `:lib:video:build` und `:app:hocal-ui:build`
* [ ] Fehler beheben und Ergebnis melden

## Aufgabe 9: Abschluss

* [ ] Statusdatei: IP-05 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-05 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
