# FP-007 IP-02: Video Import And Export

## Aufgabe 1: Vorbereitung

* [x] Skills `features`, `fx-model`, `ui-async`, `ui-architecture`, `ui-styling`, `icons`, `translation` laden
* [x] Skills `testing` und `project-docs` laden
* [x] Prüfen, dass IP-01 abgeschlossen ist
* [x] Status von IP-02 in der Statusdatei auf `IN_PROGRESS` setzen

## Aufgabe 2: Blockweise Verschlüsselung in `lib/crypto`

* [x] Schreiber verschlüsselt eine Datei blockweise mit eigenem Zufalls-IV je Datei
* [x] `SeekableByteChannel` liest beliebige Stellen und entschlüsselt nur die betroffenen Blöcke
* [x] Jeder Block wird einzeln authentifiziert, abgeschnittene Dateien werden erkannt
* [x] Klartextpuffer beim Schließen überschreiben

## Aufgabe 3: Speicher und Projektdatei in `lib/model`

* [x] `MediaStore` schreibt aus einem `InputStream` und liefert Größe und CRC
* [x] `MediaStore` öffnet Inhalte als `SeekableByteChannel`
* [x] `EncryptedTempMediaStore` verschlüsselt Inhalte blockweise
* [x] `ProjectFileReader` streamt Versionen in den Speicher, Grenze von 512 MiB bleibt
* [x] `ProjectFileWriter` streamt Versionen aus dem Speicher
* [x] Kopieren, Thumbnails und Fehlerarten verhalten sich wie bisher

## Aufgabe 4: Inhalts-Server in `lib/video`

* [x] `ContentSource` beschreibt Größe und Öffnen eines lesbaren, springbaren Kanals
* [x] Server nur auf der Loopback-Adresse mit Zufalls-Token in der Adresse, per `jdk.httpserver`
* [x] Bereichsanfragen und mehrere gleichzeitige Verbindungen bedienen
* [x] Server schließt mit seinem Nutzer; danach ist die Adresse ungültig
* [x] Server ist nur innerhalb von `lib/video` sichtbar; die Bibliothek startet und schließt ihn selbst
* [x] `probe` nimmt auch eine `ContentSource`

## Aufgabe 5: Import in `lib/fx-model`

* [x] Eine Liste der Videoendungen in `MediaCategory`, ergänzt um `flv`, `ts`, `m2ts`, `3gp`, `ogv`
* [x] Bilder, die `ImageIO` liest, bleiben Bilder wie bisher
* [x] Videos per `probe` der Quelldatei annehmen: bewegtes Bild; Einzelbild und Titelbild ablehnen
* [x] Import streamt den Inhalt, ohne die Datei ganz in den Speicher zu laden
* [x] Ablehnungsgründe: nicht unterstützt statt `NOT_AN_IMAGE`, neu „Video nicht verfügbar“
* [x] `ProjectManager` erhält `VideoTools` und öffnet Inhalte eines Eintrags als `ContentSource`

## Aufgabe 6: Oberfläche

* [x] Dateiauswahl, Drag-and-Drop und System-Zwischenablage nehmen Videos an
* [x] Icon `media-video` war vorhanden und wird wiederverwendet
* [x] Kachel und Verlaufszeile zeigen bei Videos dieses Icon ohne Hinweis „nicht unterstützt“
* [x] Meldung nach dem Import nennt die neuen Ablehnungsgründe
* [x] Englische Schlüssel anpassen, Deutsch ausschließlich per `translator`-Agent

## Aufgabe 7: Tests

* [x] Kanal: beliebige Positionen, Blockgrenzen, veränderte und abgeschnittene Dateien
* [x] Projekt mit großem Video speichern und laden, mit und ohne Passwort, Inhalt identisch
* [x] Temporärverzeichnis enthält nie Klartext
* [x] Server: Bereiche, falsches Token, geschlossener Server; `probe` liest darüber
* [x] Import: Video, Einzelbild, Ton mit Titelbild, defekte Datei, fehlendes FFmpeg
* [x] Export, Ziehen und Kopieren liefern identische Bytes
* [x] `MainWindow`-Tests: Import per Dialogfreiem Weg, Drop, Zwischenablage, Kachel-Icon
* [x] Bestehende Tests für Bilder bleiben grün

## Aufgabe 8: Dokumentation und Build

* [x] README, MkDocs `main-window.md`, KDoc, CHANGELOG ergänzen
* [x] Beschreibung von FP-001 korrigieren: Versionen werden gestreamt statt ganz im Speicher gehalten
* [x] Architekturregel: `lib/fx-model` nutzt `lib/video`
* [x] Screenshot-Beispieldaten um ein Video ergänzen
* [ ] Build über die Pipeline statt lokal: alle Prüfungen des Pull Requests grün

## Aufgabe 9: Abschluss

* [ ] Statusdatei: IP-02 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-02 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
