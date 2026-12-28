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

- Unverschlüsselte Projekte: keine Hinweisbox
- Verschlüsselte Projekte: Hinweisbox vor jedem Kopieren nach draußen, ohne Ausnahme
- Ablauf: nach draußen ziehen, Box erscheint ohne Kopie, bestätigen, erneut ziehen
- Die Bestätigung gilt für genau einen Zug nach draußen
- Verschieben innerhalb des Fensters braucht keine Bestätigung und verbraucht keine
- Box: Titel „Verschlüsseltes Projekt“, Hinweis auf unverschlüsselte Kopien, OK/Abbrechen, Vorgabe Abbrechen
- Box: Fragezeichen-Symbol, modal zum Hauptfenster
- Temporäre Dateien werden beim Beenden gelöscht
- Reste nach einem Absturz werden beim nächsten Start im Hintergrund gelöscht

## 0. Offenes aus den vorigen Aufgaben

- [ ] Falschen Import von `FolderStructure` in `MainWindowDropIT` korrigieren, Pipeline grün bekommen
- [ ] `DragAndDropMove.md` und `MediaClipboard.md` abhaken und per `git rm` entfernen
- [ ] Screenshots aus der Pipeline schicken

## 1. Temporäre Dateien (`app/ui`)

- [ ] Neue Klasse `DragExport`: Sitzungsverzeichnis mit Sperrdatei, je Ziehen ein Unterverzeichnis
- [ ] Zuerst leere Platzhalter anlegen, Inhalte später über `ProjectManager.resolveContent` füllen
- [ ] Letzten Verlaufseintrag und Namen über vorhandenes `MediaExport.fileName` und `toFolder` bilden
- [ ] Neue Hilfe `FileNames`: `.`, `..`, Windows-Gerätenamen, Punkte am Ende, Steuerzeichen, Überlänge bereinigen
- [ ] Ordner rekursiv abbilden, Medien ohne Inhalt auslassen
- [ ] Ungefülltes nach dem Ziehen löschen, Sitzungsverzeichnis beim Schließen löschen
- [ ] Fremde, nicht gesperrte Verzeichnisse beim Start löschen
- [ ] Entwicklertests je Fall

## 2. ProjectManager (`lib/fx-model`)

- [ ] `passwordProtected` lesbar machen
- [ ] Entwicklertest: neu, geschützt geladen, ungeschützt gespeichert

## 3. Komponenten

- [ ] `Gallery` und `ProjectTree` fragen die Dateien per Ereignis `DragOutEvent` beim Aufrufer an
- [ ] Ziehen erlaubt Kopieren und Verschieben
- [ ] Bei gesperrtem Verschieben nur Dateien mitgeben, keine internen Formate
- [ ] Ablegen prüft zuerst interne Formate, danach Dateien
- [ ] Demos, `GalleryIT` und `ProjectTreeIT` ergänzen

## 4. Hauptfenster

- [ ] Ereignis beantworten, beim Verlassen des Fensters füllen, nach dem Ziehen aufräumen
- [ ] Verschlüsselte Projekte: Box nach Ablegen außerhalb, Freigabe nach einem Zug verwerfen
- [ ] `HocalDialog.confirmDragOut` als einfacher Alert, mit Demo
- [ ] Aufräumen beim Start nach dem Anzeigen des Fensters, kein Splash-Schritt
- [ ] Temporäres Verzeichnis für Tests ersetzbar machen
- [ ] Neues `MainWindowDragOutIT`: Dateien, Ordner, Sperren, Hinweisbox

## 5. Texte

- [ ] Englische Schlüssel für die Hinweisbox
- [ ] Deutsche Übersetzung ausschließlich per `translator`-Agent

## 6. Dokumentation und Abschluss

- [ ] Skill `ui-async`: Ziehen nach draußen einordnen
- [ ] `ScreenshotTour` um die Hinweisbox ergänzen
- [ ] KDoc, `README.md`, `docs/docs/main-window.md`, `CHANGELOG.md`
- [ ] Planablage `.claude/plans/implementation/DragOut.md`, nach Abschluss per `git rm` entfernen
- [ ] Commit und Push auf `claude/festive-einstein-vbdtfb`, keine lokalen Builds
- [ ] Ziehen nach draußen auf deinem System ausprobieren, Hinweisbox in Hell und Dunkel ansehen
