# DragAndDropMove: Ordner und Medien verschieben

## Verhalten: Ordner

- Ordner auf Ordner oder Projektwurzel ziehen, ohne Nachfrage; die Wurzel selbst ist nicht ziehbar
- Nicht ablegbar: auf sich selbst, eigene Unterordner, bisherigen Elternordner
- Ausschneiden und Einfügen verhält sich identisch; Kopieren bleibt mit ` (2)`
- Namensgleicher Ordner am Ziel: Dialog Ersetzen, Zusammenführen, Umbenennen, Abbrechen
- Zusammenführen: gleichnamige Unterordner rekursiv vereinen; doppelte Medien einmal für alle abfragen

## Verhalten: Medien

- In der Galerie selektierte Medien auf Ordner oder Projektwurzel im Baum ziehen
- Ziehen einer nicht selektierten Kachel selektiert zuerst nur diese
- Nicht ablegbar: auf den Ordner, in dem die Medien bereits liegen
- Danach bleibt der Quellordner geöffnet; die Medienauswahl ist leer

## Verhalten: Gemeinsam

- Doppelte Medien: Ersetzen, Umbenennen (` (2)`), Abbrechen; gilt für alle doppelten
- Jedes Ersetzen verlangt eine zweite Bestätigung (Vorgabe: Abbrechen); während Export gesperrt
- Verschieben läuft asynchron mit blockierendem Pop-up; wegen der kurzen Dauer kaum sichtbar
- Kein Ziehen während Speichern, Import, Laden oder Verschieben
- Gleiche Namen nebeneinander bleiben verboten
- Neu und Umbenennen lehnen auf derselben Ebene vergebene Namen ab (vorhanden, bleibt)
- Nicht enthalten: Umsortieren, automatisches Aufklappen beim Ziehen, Ausschneiden für Medien

## 1. ProjectManager: Ordner (`lib/fx-model`)

- [x] `canMove(folder, target)` und Abfrage des gleichnamigen Zielordners
- [x] `moveFolder(folder, target, Entscheidungen, onResult)` über vorhandenes `background`, mit `movingProperty`
- [x] Modell in einem Schritt ändern; ersetzte Mediendateien im Hintergrund löschen
- [x] Zuerst Quelle aushängen, damit Zusammenführen und Ersetzen mit dem Elternordner funktionieren
- [x] `moving` in `busy`, `abort` und `checkChangingAllowed` aufnehmen; Ersetzen bei Export verweigern
- [x] `pasteFolder` behält nur das Kopieren; Ausschneiden läuft über `moveFolder`
- [x] Zwischenablage nach Verschieben oder Entfernen des gehaltenen Ordners leeren
- [x] Entwicklertests je Variante, Sperre, Fehlerfall und Verschachtelung

## 2. ProjectManager: Medien (`lib/fx-model`)

- [x] `canMoveMedia(media, target)` und Abfrage der doppelten Medien, auch beim Zusammenführen
- [x] `moveMedia(media, target, Entscheidung, onResult)` mit derselben Hintergrundmechanik wie `moveFolder`
- [x] Ersetzte Zielmedien samt allen Versionen entfernen; Umbenennen über vorhandenes `uniqueName`
- [x] Entwicklertests je Variante, Sperre und Fehlerfall

## 3. Verzeichnisbaum (`ProjectTree`)

- [x] Ordner an den Zellen ziehen; Ablegen von Ordnern und Medien annehmen
- [x] Gültiges Ziel während des Ziehens per CSS hervorheben
- [x] Ereignis-Properties `onMoveFolder` und `onMoveMedia`, wie die Kontextmenü-Einträge
- [x] Property `moveDisabled` für die Sperre
- [x] `ProjectTreeDemo` und `ProjectTreeIT` mit echten Mausgesten erweitern

## 4. Galerie (`Gallery`)

- [x] Ziehen an den Kacheln starten; Dragboard mit eigenem Format für Medien
- [x] Mehrfachauswahl beim Ziehen erhalten
- [x] Property `moveDisabled` für die Sperre
- [x] `GalleryDemo` und `GalleryIT` erweitern

## 5. Dialoge (`HocalDialog`)

- [x] Schlichter `Alert` „Ordner verschieben“: vier Knöpfe, Esc und X = Abbrechen
- [x] Schlichter `Alert` „Medien doppelt“: Anzahl nennen, drei Knöpfe
- [x] Bestätigung „Ersetzen“ mit Anzahl zu löschender Ordner und Medien
- [x] Umbenennen nutzt `FolderNameDialog`, vorbelegt, gegen Namen am Ziel geprüft
- [x] Demos und ITs je Dialog

## 6. Hauptfenster

- [x] Ein Ablauf für Ordner ablegen und einfügen: Abfragen, Pop-up, Verschieben, Ergebnis
- [x] Gleicher Ablauf für abgelegte Medien
- [x] `HocalDialog.showBusy` mit Text zum Verschieben, Fehler über vorhandenen Fehlerdialog
- [x] Nach Ordnern: Ziel aufklappen, verschobenen beziehungsweise vereinten Ordner selektieren
- [x] `MainWindowFolderMenuIT` anpassen; neues IT für Verschieben samt Sperren

## 7. Texte

- [x] Englische Schlüssel in `bundle.properties` anlegen
- [x] Deutsche Übersetzung ausschließlich per `translator`-Agent

## 8. Dokumentation und Screenshots

- [x] Sperrmatrix im Skill `ui-async` um das Verschieben ergänzen
- [x] `ScreenshotTour` um die neuen Dialoge ergänzen
- [x] KDoc, `README.md`, `docs/docs/main-window.md`, `CHANGELOG.md` aktualisieren

## 9. Abschluss

- [ ] Planablage `.claude/plans/implementation/DragAndDropMove.md`, nach Abschluss per `git rm` entfernen
- [ ] Commit und Push auf `claude/festive-einstein-vbdtfb` (PR #38), keine lokalen Builds
- [ ] Pipeline prüfen und Fehler beheben
- [ ] Screenshots dir schicken
