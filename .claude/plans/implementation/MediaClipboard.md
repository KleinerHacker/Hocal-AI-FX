# MediaClipboard: Medien ausschneiden, kopieren, einfügen

## Verhalten: Bedienung

- Neue Ribbon-Gruppe „Zwischenablage“ auf „Start“: drei Symbol-Buttons nebeneinander, zwischen „Medien“ und „Auswahl“
- Ausschneiden und Kopieren nehmen nur die Galerie-Auswahl; Strg+X, Strg+C, Strg+V ebenso
- Kachel-Kontextmenü erhält Ausschneiden, Kopieren, Einfügen
- Ribbon, Kachelmenü und Strg+V fügen nur Medien in den geöffneten Ordner ein
- Einfügen im Baum-Kontextmenü fügt Ordner oder Medien in den gewählten Knoten ein
- Eine gemeinsame Zwischenablage: Medien ersetzen den Ordner darin und umgekehrt

## Verhalten: Einfügen

- Ausgeschnitten: verschieben wie beim Ziehen; danach ist die Zwischenablage leer
- Kopiert: Kopien mit eigenen Dateien; die Zwischenablage bleibt gefüllt
- Vergebene Namen: Dialog wie beim Ziehen (Ersetzen mit Rückfrage, Umbenennen, Abbrechen)
- Kopie in den Quellordner: ohne Nachfrage nummerieren, z. B. „Foto (2)“
- Ausgeschnittene Medien in ihren eigenen Ordner: Einfügen gesperrt
- Gelöschte oder verschobene Medien verlassen die Zwischenablage
- Einfügen läuft asynchron mit blockierendem Pop-up, Sperren wie beim Verschieben
- Nicht enthalten: Abdunkeln ausgeschnittener Kacheln, Kontextmenü auf leerer Galeriefläche

## 0. Offenes aus Drag-and-drop

- [ ] Pipeline grün bekommen (zwei Zieh-Tests des Baums)
- [ ] `.claude/plans/implementation/DragAndDropMove.md` per `git rm` entfernen

## 1. ProjectManager (`lib/fx-model`)

- [ ] `FolderClipboard` zu `ProjectClipboard` (Ordner oder Medien) erweitern statt zweiter Zwischenablage
- [ ] `cutMedia` und `copyMedia`; `canPaste` um Medien ergänzen
- [ ] Ausgeschnittenes läuft unverändert über `moveMedia`
- [ ] `pasteMedia` für Kopien nutzt Verschiebe-Rahmen `move`, `movingProperty`, `place` und `uniqueName`
- [ ] Dateikopien über vorhandenes `copyStoredContent`
- [ ] Entwicklertests je Variante, Konflikt, Sperre und Fehlerfall

## 2. Oberfläche: Komponenten

- [ ] `Gallery`: `onCut`, `onCopy`, `onPaste`, `pasteDisabled` und Einträge im Kachelmenü
- [ ] `ProjectTree`: `onPasteFolder` wird `onPaste`, bedient Ordner und Medien
- [ ] Vorhandene Symbole `cut`, `copy`, `paste` verwenden
- [ ] Demos und `GalleryIT`, `ProjectTreeIT` anpassen

## 3. Hauptfenster

- [ ] Ribbon-Gruppe im Stil der Import/Export-Buttons, gemeinsame Style-Klasse für beide Gruppen
- [ ] Tastenkürzel über die vorhandene Zuordnung in `registerShortcuts`
- [ ] Ziehen und Einfügen teilen sich einen Ablauf für Medien: Abfrage, Pop-up, Ergebnis
- [ ] Vorhandene Dialoge `confirmMediaConflict` und `confirmReplaceMedia` wiederverwenden
- [ ] Dialogtitel „Medien doppelt“ neutral fassen, passend für Verschieben und Einfügen
- [ ] Neues `MainWindowClipboardIT`: Ribbon, Menüs, Kürzel, Sperren

## 4. Texte

- [ ] Englische Schlüssel für Gruppe, Tooltips, Menüeinträge und Pop-up
- [ ] Deutsche Übersetzung ausschließlich per `translator`-Agent

## 5. Dokumentation und Abschluss

- [ ] Skill `ui-async` um das Einfügen von Medien ergänzen
- [ ] `ScreenshotTour` um das Kachelmenü ergänzen
- [ ] KDoc, `README.md`, `docs/docs/main-window.md`, `CHANGELOG.md`
- [ ] Planablage `.claude/plans/implementation/MediaClipboard.md`, nach Abschluss per `git rm` entfernen
- [ ] Commit und Push auf `claude/festive-einstein-vbdtfb` (PR #38), keine lokalen Builds
- [ ] Pipeline prüfen, Fehler beheben, Screenshots schicken
