# FolderTreeContextMenu: Kontextmenü des Verzeichnisbaums

## Verhalten

- Menü: Neu, Umbenennen | Ausschneiden, Kopieren, Einfügen | Löschen | Eigenschaften
- Menü erscheint nur auf einem selektierten Eintrag; der Baum bleibt bei Einfachauswahl
- Projektwurzel: nur Neu, Einfügen und Eigenschaften aktiv
- Löschen entfernt Unterordner und Medien samt Versionen, immer mit Rückfrage (Vorgabe: Abbrechen)
- Einfügen bei Namensgleichheit: Zusatz ` (2)`, ` (3)` usw.
- Ausgeschnittenes nicht in sich selbst oder eigene Unterordner einfügbar
- Zwischenablage ist anwendungsintern, wird bei Neu und Öffnen geleert
- Während Speichern, Import, Laden gesperrt: Neu, Umbenennen, Einfügen, Löschen; Löschen auch beim Export
- Keine Tastenkürzel

## 1. Icons

- [ ] Per `icon-creator`: `folder-new`, `rename`, `cut`, `copy`, `paste`, `properties` in 32 px zeichnen
- [ ] Dunkle Varianten ergänzen, falls der Kontrast es verlangt
- [ ] Icons nach `app/ui/src/main/resources/icons` legen; „Löschen“ nutzt vorhandenes `delete`
- [ ] `HocalIconsTest` um die neuen Icons ergänzen

## 2. Modell (`lib/model`)

- [ ] `MediaStore.copy(source, target)`: verschlüsselte Datei direkt kopieren, inklusive `MemoryMediaStore`
- [ ] Neues Paket `model.project.internal`: Ordner tief kopieren mit neuen IDs
- [ ] Dort auch Statistik: Unterordner, Medien, Versionen, Größen, je Dateityp
- [ ] `jpg`/`jpeg` und `tif`/`tiff` als ein Typ zählen
- [ ] Paket qualifiziert nur an `hocal-fx-model` exportieren, `ModuleEncapsulationTest` anpassen
- [ ] Entwicklertests für Kopieren, Statistik und `MediaStore.copy`

## 3. ProjectManager (`lib/fx-model`)

- [ ] `createFolder`, `renameFolder`: Namensregeln und Eindeutigkeit unter Geschwistern prüfen
- [ ] `deleteFolder`: Ordner und alle Medieninhalte entfernen, betroffene Zwischenablage leeren
- [ ] `cutFolder`, `copyFolder`, `pasteFolder`, `canPaste`, beobachtbare Zwischenablage
- [ ] `folderStatistics(container)` als lesende Abfrage
- [ ] Sperren laut `ui-async`, Änderungen markieren das Projekt als geändert
- [ ] Zwischenablage bei `reset` und `load` leeren
- [ ] Entwicklertests je Operation, Sperre und Fehlerfall

## 4. Kontextmenü (`ProjectTree`)

- [ ] `ContextMenu` mit Icons und Trennern in `ProjectTreeView.fxml` deklarieren
- [ ] Nur an belegten Zellen anbieten; Einfachauswahl explizit setzen
- [ ] Einträge als `EventHandler`-Properties nach außen geben, wie bei `Gallery`
- [ ] Sperr-Properties für Ändern, Löschen, Einfügen; Wurzel-Regeln im ViewModel
- [ ] `ProjectTreeDemo` und `ProjectTreeIT` erweitern

## 5. Namensdialog (`FolderNameDialog`)

- [ ] Dialog mit Textfeld nach `dialog`-Vorlage, Registrierung in `HocalDialog`
- [ ] Titel „Neuer Ordner“ (leer) bzw. „Ordner umbenennen“ (vorbelegt, markiert)
- [ ] OK grau bei leerem, ungültigem oder doppeltem Namen
- [ ] ControlsFX-Markierung mit Tooltip bei ungültiger Eingabe
- [ ] OK = Enter, Abbrechen = Esc/X, Fenster-Icon passend
- [ ] `FolderNameDialogDemo` und `FolderNameDialogIT`

## 6. Löschnachfrage

- [ ] Schlichter `Alert` in `HocalDialog` mit Ordnername, Anzahl Unterordner und Medien
- [ ] `DeleteFolderDialogDemo` und `DeleteFolderDialogIT`

## 7. Eigenschaften-Fenster (`FolderPropertiesWindow`)

- [ ] Utility-Fenster, modal, feste Größe, zentriert, Schließen per Button, Esc, X
- [ ] Titel „Eigenschaften – <Name>“, Daten per Property vor dem Anzeigen
- [ ] Oben: Anzahl Unterordner und Medien, rekursiv
- [ ] Reiter „Aktuelle Version“: ungefähre Größe, Tabelle Typ, Anzahl, Größe
- [ ] Reiter „Alle Versionen“: Anzahl Versionen, ungefähre Größe, Tabelle je Typ
- [ ] Größenformatierung als eigene Klasse in `app.util` mit Entwicklertest
- [ ] `FolderPropertiesWindowDemo` und `FolderPropertiesWindowIT`

## 8. Verdrahtung Hauptfenster

- [ ] Handler und Sperr-Bindings in `MainWindowView` und `MainWindowViewModel`
- [ ] Nach Neu und Einfügen den neuen Ordner selektieren
- [ ] Nach Löschen den übergeordneten Ordner selektieren
- [ ] `MainWindowFolderMenuIT`: alle Menüpunkte und jede Zelle der Sperrmatrix
- [ ] Sperrmatrix im Skill `ui-async` um die Ordneroperationen ergänzen

## 9. Texte

- [ ] Englische Schlüssel in `bundle.properties` anlegen
- [ ] Deutsche Übersetzung ausschließlich per `translator`-Agent

## 10. Screenshots und Dokumentation

- [ ] `ScreenshotTour`: Kontextmenü, Namensdialog, Löschnachfrage, beide Reiter der Eigenschaften
- [ ] KDoc, `README.md`, `docs/docs/main-window.md`, `CHANGELOG.md` aktualisieren

## 11. Verifikation und Abschluss

- [ ] Per Agent: `:app:hocal-ui:build`, `build`, `:app:hocal-ui:integrationTest`
- [ ] Per Agent: `:app:hocal-ui:screenshots`, Bilder hell prüfen
- [ ] Dich bitten, Dialoge und Fenster in den Demos hell und dunkel anzusehen
- [ ] Planablage `.claude/plans/implementation/FolderTreeContextMenu.md`, nach Abschluss per `git rm` entfernen
- [ ] Commit und Push auf `claude/festive-einstein-vbdtfb`, kein Pull Request
