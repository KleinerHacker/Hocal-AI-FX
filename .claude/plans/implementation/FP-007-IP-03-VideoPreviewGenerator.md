# FP-007 IP-03: Video Preview Generator

## Aufgabe 1: Vorbereitung

* [x] Skills `features`, `fx-model`, `ui-async`, `testing`, `ci-pipeline`, `project-docs` laden
* [x] Prüfen, dass IP-02 abgeschlossen ist
* [x] Status von IP-03 in der Statusdatei auf `IN_PROGRESS` setzen
* [x] Vorschlagswerte mit dem Nutzer bestätigen: 40 Einzelbilder bei 8 Bildern pro Sekunde

## Aufgabe 2: Vorschau in `lib/video`

* [x] `preview(ContentSource)` liefert ein animiertes WebP als Bytes
* [x] Einzelbilder gleichmäßig über die ganze Dauer verteilt, kurze Videos mit allen Bildern
* [x] Einzelbilder per Sprung holen statt das ganze Video zu dekodieren
* [x] Verkleinern in die Box 256 x 72 unter Beibehaltung des Seitenverhältnisses, Drehung beachten
* [x] Ohne Ton, Endlosschleife, feste Bildrate
* [x] Eingang über den Inhalts-Server, Ausgabe in den Speicher, keine Datei
* [x] Über 1 MiB mit niedrigerer Qualität erneut erzeugen
* [x] Prüfen, dass das in einen Datenstrom geschriebene WebP gültig ist
* [x] Abbruch der Aufgabe beendet den FFmpeg-Prozess

## Aufgabe 3: `lib/thumbnail`

* [x] `ThumbnailType.VIDEO` mit Dateiende `video`
* [x] `ThumbnailCreator` erhält eine springbare Quelle statt eines `InputStream`
* [x] `ThumbnailGenerator` reicht die Quelle durch, ohne den Inhalt ganz zu lesen
* [x] `VideoThumbnailCreator` nutzt `lib/video`
* [x] Videoersteller wird mit `VideoTools` angemeldet und fehlt ohne FFmpeg
* [x] Gespeicherte Videovorschauen bleiben auch ohne FFmpeg gültig und im Projekt erhalten

## Aufgabe 4: `lib/fx-model` und Anwendung

* [x] `ProjectThumbnails` übergibt Quellen und meldet Videoersteller an
* [x] Fehlende Videovorschauen entstehen bei Import und Öffnen wie bei Bildern
* [x] Kachel zeigt weiter das Video-Icon, während der Erzeugung mit Fortschrittsanzeige
* [x] Architekturregel: `lib/thumbnail` darf von `lib/video` abhängen

## Aufgabe 5: Tests

* [x] WebP ist animiert, hat erwartete Bildzahl, Größe, Endlosschleife und keinen Ton
* [x] Sehr kurzes, sehr langes, hochkantes und tonloses Video
* [x] Größenlimit wird eingehalten
* [x] Keine Klartextdatei im Temporärverzeichnis während der Erzeugung
* [x] Speichern und Laden behält `<id>.thumb.video`, auch ohne FFmpeg
* [x] Defektes Video: Fortschrittsanzeige endet, Icon bleibt
* [x] Löschen und Projektwechsel beenden laufende Prozesse
* [x] Bildvorschauen verhalten sich unverändert

## Aufgabe 6: Dokumentation und Build

* [x] README, KDoc prüfen; CHANGELOG nur bei sichtbarer Änderung ergänzen
* [x] Beschreibung von FP-006 korrigieren: zweite Art `video` und Quelle statt Bytes
* [ ] Build über einen Agenten: alle geänderten Module und `:app:hocal-ui:build`
* [ ] Fehler beheben und Ergebnis melden

## Aufgabe 7: Abschluss

* [ ] Statusdatei: IP-03 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-03 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
