# FP-007 IP-03: Video Preview Generator

## Aufgabe 1: Vorbereitung

* [ ] Skills `features`, `fx-model`, `ui-async`, `testing`, `ci-pipeline`, `project-docs` laden
* [ ] Prüfen, dass IP-02 abgeschlossen ist
* [ ] Status von IP-03 in der Statusdatei auf `IN_PROGRESS` setzen
* [ ] Vorschlagswerte mit dem Nutzer bestätigen: 40 Einzelbilder bei 8 Bildern pro Sekunde

## Aufgabe 2: Vorschau in `lib/video`

* [ ] `preview(ContentSource)` liefert ein animiertes WebP als Bytes
* [ ] Einzelbilder gleichmäßig über die ganze Dauer verteilt, kurze Videos mit allen Bildern
* [ ] Einzelbilder per Sprung holen statt das ganze Video zu dekodieren
* [ ] Verkleinern in die Box 256 x 72 unter Beibehaltung des Seitenverhältnisses, Drehung beachten
* [ ] Ohne Ton, Endlosschleife, feste Bildrate
* [ ] Eingang über den Inhalts-Server, Ausgabe in den Speicher, keine Datei
* [ ] Über 1 MiB mit niedrigerer Qualität erneut erzeugen
* [ ] Prüfen, dass das in einen Datenstrom geschriebene WebP gültig ist
* [ ] Abbruch der Aufgabe beendet den FFmpeg-Prozess

## Aufgabe 3: `lib/thumbnail`

* [ ] `ThumbnailType.VIDEO` mit Dateiende `video`
* [ ] `ThumbnailCreator` erhält eine springbare Quelle statt eines `InputStream`
* [ ] `ThumbnailGenerator` reicht die Quelle durch, ohne den Inhalt ganz zu lesen
* [ ] `VideoThumbnailCreator` nutzt `lib/video`
* [ ] Videoersteller wird mit `VideoTools` angemeldet und fehlt ohne FFmpeg
* [ ] Gespeicherte Videovorschauen bleiben auch ohne FFmpeg gültig und im Projekt erhalten

## Aufgabe 4: `lib/fx-model` und Anwendung

* [ ] `ProjectThumbnails` übergibt Quellen und meldet Videoersteller an
* [ ] Fehlende Videovorschauen entstehen bei Import und Öffnen wie bei Bildern
* [ ] Kachel zeigt weiter das Video-Icon, während der Erzeugung mit Fortschrittsanzeige
* [ ] Architekturregel: `lib/thumbnail` darf von `lib/video` abhängen

## Aufgabe 5: Tests

* [ ] WebP ist animiert, hat erwartete Bildzahl, Größe, Endlosschleife und keinen Ton
* [ ] Sehr kurzes, sehr langes, hochkantes und tonloses Video
* [ ] Größenlimit wird eingehalten
* [ ] Keine Klartextdatei im Temporärverzeichnis während der Erzeugung
* [ ] Speichern und Laden behält `<id>.thumb.video`, auch ohne FFmpeg
* [ ] Defektes Video: Fortschrittsanzeige endet, Icon bleibt
* [ ] Löschen und Projektwechsel beenden laufende Prozesse
* [ ] Bildvorschauen verhalten sich unverändert

## Aufgabe 6: Dokumentation und Build

* [ ] README, KDoc prüfen; CHANGELOG nur bei sichtbarer Änderung ergänzen
* [ ] Beschreibung von FP-006 korrigieren: zweite Art `video` und Quelle statt Bytes
* [ ] Build über einen Agenten: alle geänderten Module und `:app:hocal-ui:build`
* [ ] Fehler beheben und Ergebnis melden

## Aufgabe 7: Abschluss

* [ ] Statusdatei: IP-03 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-03 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
