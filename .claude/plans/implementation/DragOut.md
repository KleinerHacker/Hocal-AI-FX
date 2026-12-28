# DragOut: Medien und Ordner nach draußen ziehen

## Verhalten: Ziehen

- Ausgewählte Medien aus der Galerie kommen im Dateimanager als einzelne Dateien an
- Ein Ordner aus dem Baum kommt als Verzeichnis mit Unterordnern und Medien an
- Es wird immer kopiert, im Projekt ändert sich nichts
- Von jedem Medium zählt immer nur der letzte Verlaufseintrag
- Dateiname ist der Medienname plus Endung dieses Eintrags; gleiche Namen werden nummeriert
- Namen, die das Dateisystem nicht verträgt, werden bereinigt, auch bei Ordnern
- Die Projektwurzel lässt sich nicht ziehen
- Ziehen nach draußen geht auch während Speichern, Import und Export; Verschieben bleibt dann gesperrt
- Inhalte werden erst geschrieben, wenn die Maus das Fenster verlässt
- Verschieben innerhalb des Fensters bleibt dadurch so schnell wie bisher
- Eigenes Gezogenes wird in Galerie und Baum nie als Datei importiert

## Verhalten: Klartext

- Keine Hinweisbox, auch bei verschlüsselten Projekten; Kopien nach außen sind unverschlüsselt
- Temporäre Dateien werden beim Beenden gelöscht
- Reste nach einem Absturz werden beim nächsten Start im Hintergrund gelöscht

## 0. Offenes aus den vorigen Aufgaben

- [x] Falschen Import von `FolderStructure` in `MainWindowDropIT` korrigieren, Pipeline grün bekommen
- [x] `DragAndDropMove.md` und `MediaClipboard.md` abhaken und per `git rm` entfernen
- [x] Screenshots aus der Pipeline schicken

## 1. Temporäre Dateien (`app/ui`)

- [x] Neue Klasse `DragExport`: Sitzungsverzeichnis mit Sperrdatei, je Ziehen ein Unterverzeichnis
- [x] Zuerst leere Platzhalter anlegen, Inhalte später über `ProjectManager.resolveContent` füllen
- [x] Letzten Verlaufseintrag und Namen über vorhandenes `MediaExport.fileName` und `toFolder` bilden
- [x] Neue Hilfe `FileNames`: `.`, `..`, Windows-Gerätenamen, Punkte am Ende, Steuerzeichen, Überlänge bereinigen
- [x] Ordner rekursiv abbilden, Medien ohne Inhalt auslassen
- [x] Ungefülltes nach dem Ziehen löschen, Sitzungsverzeichnis beim Schließen löschen
- [x] Fremde, nicht gesperrte Verzeichnisse beim Start löschen
- [x] Entwicklertests je Fall

## 2. Komponenten

- [x] `Gallery` und `ProjectTree` fragen die Dateien per Ereignis `DragOutEvent` beim Aufrufer an
- [x] Ziehen erlaubt Kopieren und Verschieben
- [x] Bei gesperrtem Verschieben nur Dateien mitgeben, keine internen Formate
- [x] Ablegen prüft zuerst interne Formate, danach Dateien
- [x] Demos, `GalleryIT` und `ProjectTreeIT` ergänzen

## 3. Hauptfenster

- [x] Ereignis beantworten, beim Verlassen des Fensters füllen, nach dem Ziehen aufräumen
- [x] Aufräumen beim Start nach dem Anzeigen des Fensters, kein Splash-Schritt
- [x] Temporäres Verzeichnis für Tests ersetzbar machen
- [x] Neues `MainWindowDragOutIT`: Dateien, Ordner, Sperren

## 4. Dokumentation und Abschluss

- [x] Skill `ui-async`: Ziehen nach draußen einordnen
- [x] KDoc, `README.md`, `docs/docs/main-window.md`, `CHANGELOG.md`
- [x] Planablage `.claude/plans/implementation/DragOut.md`, nach Abschluss per `git rm` entfernen
- [x] Commit und Push auf `claude/festive-einstein-vbdtfb`, keine lokalen Builds
- [ ] Ziehen nach draußen auf deinem System ausprobieren
