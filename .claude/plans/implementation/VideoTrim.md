# Video-Zeitleiste und Trimmen

## 1. Komponente `VideoTimeline`

- [x] Neue Komponente ersetzt Positions-Slider im Videofenster, Slider-Logik wandert mit.
- [x] Anklicken und Ziehen springen wie bisher.
- [x] Strg+Klick setzt Startmarke und gibt der Leiste den Fokus.
- [x] Zweiter Strg+Klick setzt Endmarke, Bereich dazwischen wird hinterlegt.
- [x] Liegt der zweite Klick vor der Startmarke, werden Start und Ende getauscht.
- [x] Strg+Klick bei bestehendem Bereich ersetzt ihn durch eine neue Startmarke.
- [x] Einzelne Startmarke verschwindet bei Fokusverlust oder Verschieben des Reglers.
- [x] Laufende Wiedergabe entfernt keine Marke, ein anderes Video entfernt alle.
- [x] Bereich als nur lesbare Properties, einzelne Startmarke ergibt keinen Bereich.

## 2. Wiedergabe im Bereich

- [x] `VideoPlayer` und `VideoView` erhalten einen optionalen Bereich aus `lib/video`.
- [x] Neuer Schalter „Nur Bereich abspielen“ neben der Endlosschleife.
- [x] Play außerhalb oder am Ende des Bereichs startet am Bereichsbeginn.
- [x] Wiedergabe stoppt am Bereichsende, mit Endlosschleife beginnt sie dort neu.
- [x] Springen außerhalb des Bereichs bleibt möglich.
- [x] Ohne Bereich läuft trotz aktivem Schalter das ganze Video.
- [x] Schalterzustand in `status.yaml` speichern, Marken nicht.

## 3. Trimmen: Bibliotheken

- [x] `VideoTools.trim` schneidet bildgenau und kodiert neu: MP4, H.264 (`libopenh264`), AAC.
- [x] Ergebnis kommt als fragmentiertes MP4 über private Pipe, nie unverschlüsselt auf Platte.
- [x] Ein Interrupt beendet FFmpeg.
- [x] `lib/model`: neue Verlaufsart `TrimEntryData` mit Start und Ende, Schema angepasst.
- [x] `ProjectManager` legt großen Inhalt im Hintergrund verschlüsselt ab, statt als Byte-Array.
- [x] Eintrag mit Endung `mp4` entsteht erst nach vollständigem Schnitt auf dem FX-Thread.
- [x] Fehler, Abbruch oder über 512 MiB verwerfen den abgelegten Inhalt.

## 4. Trimmen: Oberfläche

- [x] Knopf „Trimmen“ in der Werkzeugleiste wird vom Umschalter zum Auslöser.
- [x] Klick behält nur den markierten Bereich als neuen Verlaufseintrag.
- [x] Knopf gesperrt ohne Bereich und solange das Video nicht abspielbar ist.
- [x] Knopf gesperrt bei offenem Trimmen des Mediums, vollem Verlauf oder ladendem Projekt.
- [x] `VideoEdit` liefert den Inhalt als Strom.
- [x] `VideoEditorWindowController` startet abbrechbare Hintergrundaufgabe mittlerer Priorität.
- [x] Videofenster zeigt danach die neue Version ohne Marken.
- [x] Verlauf benennt den Eintrag, Statusleiste zeigt die laufende Aufgabe.
- [x] Fehler erscheinen als Meldung wie im Image Editor.

## 5. Beiwerk

- [x] Plan unter `.claude/plans/implementation/VideoTrim.md` ablegen, am Ende `git rm`.
- [x] Icon für den Bereichsschalter per `icon-creator`.
- [x] Neue Texte per `translator`.
- [x] Screenshot-Tour zeigt Videofenster mit markiertem Bereich und aktivem Trimm-Knopf.
- [x] `video-editor.md`, CHANGELOG, FP-007-Beschreibung und Beschreibung von PR #72 anpassen.

## 6. Prüfung

- [x] `VideoTimelineIT`: Klickfolge, Tausch, Entfernen der Startmarke, Springen.
- [x] `VideoPlayerTest`: Stopp, Wiederholung und Start im Bereich.
- [x] Trimm-Tests: Länge, mit und ohne Ton, ein Bild, viele Bilder, Abbruch.
- [x] Tests für `TrimEntryData`, Schema und Ablegen über den `ProjectManager`.
- [x] `VideoEditorWindowIT`: gesperrter und aktiver Knopf, Trimmen bis zum neuen Eintrag.
- [ ] Build, Tests und Screenshots über die GitHub-Pipeline auf PR #72.
