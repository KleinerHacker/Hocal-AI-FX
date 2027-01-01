# FP-007 IP-02: Video Import And Export

## Aufgabe 1: Vorbereitung

* [ ] Skills `features`, `fx-model`, `ui-async`, `ui-architecture`, `ui-styling`, `icons`, `translation` laden
* [ ] Skills `testing` und `project-docs` laden
* [ ] Prüfen, dass IP-01 abgeschlossen ist
* [ ] Status von IP-02 in der Statusdatei auf `IN_PROGRESS` setzen

## Aufgabe 2: Blockweise Verschlüsselung in `lib/crypto`

* [ ] Schreiber verschlüsselt eine Datei blockweise mit eigenem Zufalls-IV je Datei
* [ ] `SeekableByteChannel` liest beliebige Stellen und entschlüsselt nur die betroffenen Blöcke
* [ ] Jeder Block wird einzeln authentifiziert, abgeschnittene Dateien werden erkannt
* [ ] Klartextpuffer beim Schließen überschreiben

## Aufgabe 3: Speicher und Projektdatei in `lib/model`

* [ ] `MediaStore` schreibt aus einem `InputStream` und liefert Größe und CRC
* [ ] `MediaStore` öffnet Inhalte als `SeekableByteChannel`
* [ ] `EncryptedTempMediaStore` verschlüsselt Inhalte blockweise
* [ ] `ProjectFileReader` streamt Versionen in den Speicher, Grenze von 512 MiB bleibt
* [ ] `ProjectFileWriter` streamt Versionen aus dem Speicher
* [ ] Kopieren, Thumbnails und Fehlerarten verhalten sich wie bisher

## Aufgabe 4: Inhalts-Server in `lib/video`

* [ ] `ContentSource` beschreibt Größe und Öffnen eines lesbaren, springbaren Kanals
* [ ] Server nur auf der Loopback-Adresse mit Zufalls-Token in der Adresse, per `jdk.httpserver`
* [ ] Bereichsanfragen und mehrere gleichzeitige Verbindungen bedienen
* [ ] Server schließt mit seinem Nutzer; danach ist die Adresse ungültig
* [ ] Server ist nur innerhalb von `lib/video` sichtbar; die Bibliothek startet und schließt ihn selbst
* [ ] `probe` nimmt auch eine `ContentSource`

## Aufgabe 5: Import in `lib/fx-model`

* [ ] Eine Liste der Videoendungen in `MediaCategory`, ergänzt um `flv`, `ts`, `m2ts`, `3gp`, `ogv`
* [ ] Bilder, die `ImageIO` liest, bleiben Bilder wie bisher
* [ ] Videos per `probe` der Quelldatei annehmen: bewegtes Bild; Einzelbild und Titelbild ablehnen
* [ ] Import streamt den Inhalt, ohne die Datei ganz in den Speicher zu laden
* [ ] Ablehnungsgründe: nicht unterstützt statt `NOT_AN_IMAGE`, neu „Video nicht verfügbar“
* [ ] `ProjectManager` erhält `VideoTools` und öffnet Inhalte eines Eintrags als `ContentSource`

## Aufgabe 6: Oberfläche

* [ ] Dateiauswahl, Drag-and-Drop und System-Zwischenablage nehmen Videos an
* [ ] Agent `icon-creator` zeichnet `media-video`; in `HocalIcons` eintragen
* [ ] Kachel und Verlaufszeile zeigen bei Videos dieses Icon ohne Hinweis „nicht unterstützt“
* [ ] Meldung nach dem Import nennt die neuen Ablehnungsgründe
* [ ] Englische Schlüssel anpassen, Deutsch ausschließlich per `translator`-Agent

## Aufgabe 7: Tests

* [ ] Kanal: beliebige Positionen, Blockgrenzen, veränderte und abgeschnittene Dateien
* [ ] Projekt mit großem Video speichern und laden, mit und ohne Passwort, Inhalt identisch
* [ ] Temporärverzeichnis enthält nie Klartext
* [ ] Server: Bereiche, falsches Token, geschlossener Server; `probe` liest darüber
* [ ] Import: Video, Einzelbild, Ton mit Titelbild, defekte Datei, fehlendes FFmpeg
* [ ] Export, Ziehen und Kopieren liefern identische Bytes
* [ ] `MainWindow`-Tests: Import per Dialogfreiem Weg, Drop, Zwischenablage, Kachel-Icon
* [ ] Bestehende Tests für Bilder bleiben grün

## Aufgabe 8: Dokumentation und Build

* [ ] README, MkDocs `main-window.md`, KDoc, CHANGELOG ergänzen
* [ ] Beschreibung von FP-001 korrigieren: Versionen werden gestreamt statt ganz im Speicher gehalten
* [ ] Architekturregel: `lib/fx-model` nutzt `lib/video`
* [ ] Screenshot-Beispieldaten um ein Video ergänzen
* [ ] Build über einen Agenten: alle geänderten Module und `:app:hocal-ui:build`

## Aufgabe 9: Abschluss

* [ ] Statusdatei: IP-02 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-02 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
