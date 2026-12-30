# ImageEditorRibbon: Ribbon mit Zoom im Bildeditor

## Verhalten: Ribbon

- Das Editorfenster erhält ein Ribbon mit genau einer Karte „Ansicht“ und der Gruppe „Zoom“
- Kein Dateimenü: weder „Datei“-Karte noch Backstage
- Drei große Schaltflächen mit Icon, Text und Tooltip: „Hineinzoomen“, „Hinauszoomen“, „Zurücksetzen“
- Zurücksetzen stellt 100 % her
- Deaktiviert: Hineinzoomen bei 200 %, Hinauszoomen bei 50 %, Zurücksetzen bei 100 %
- Zoom bleibt auch bei gesperrter Bearbeitung möglich, etwa während des Speicherns
- Kürzel Strg+Plus, Strg+Minus, Strg+0, jeweils auch über den Ziffernblock
- Gemerkter Zoom, Fenstergröße und Mindestgröße bleiben unverändert
- Das Ribbon ist wie im Hauptfenster nicht einklappbar

## Verhalten: Einstellung

- Neue Kategorie „Bildeditor“ im Einstellungsfenster mit dem Schieberegler „Zoom-Schrittweite“
- Standard 10 %, einstellbar von 5 % bis 50 % in 5er-Schritten
- Die Schrittweite gilt für Strg + Mausrad, Strg+Plus, Strg+Minus und die Ribbon-Schaltflächen
- Schritte zählen ab 100 %; 100 % wird immer getroffen, Grenzen bleiben 50 % und 200 %
- Bei krummem gemerktem Zoom führt der nächste Schritt auf die nächste Stufe
- Offene Editorfenster übernehmen die Änderung sofort mit „OK“, der aktuelle Zoom bleibt stehen
- Speicherort: `imageEditor.zoomStep` in `settings.yaml`; bestehende Dateien ohne Wert erhalten den Standard

## 1. Icons

- [x] `icon-creator`-Agent zeichnet `zoom-in@32.png`, `zoom-out@32.png`, `zoom-reset@32.png` nach der Designvorlage
- [x] Ablage in `app/ui/src/main/resources/icons`, Zugriff nur über `HocalIcons` und `HocalIcon`

## 2. Einstellungsdaten (`app/ui`, Paket `data`)

- [x] Neue Klasse `ImageEditorSettings` mit `zoomStep`, Standard und Grenzen nach dem Muster von `AppearanceSettings`
- [x] `Settings`, `SettingsDocument`: Abschnitt `imageEditor` tolerant lesen und schreiben
- [x] `AppSettings`: `imageEditorZoomStepProperty`, Laden, `apply` und Speichern ergänzen
- [x] `settings.schema.json`: Abschnitt `imageEditor` im selben Änderungssatz

## 3. Einstellungsfenster

- [x] `SettingsWindowView.fxml`: dritter Kategorieeintrag und Inhaltsbereich mit Schieberegler und Wertanzeige
- [x] `SettingsWindowView`, `SettingsWindowViewModel`: Wert in Prozent binden und mit „OK“ übernehmen

## 4. Komponente `ZoomImageView`

- [x] `ZoomImageView`: neue Eigenschaft `zoomStepProperty`
- [x] `ZoomImageViewViewModel`: feste Stufenliste durch Berechnung aus Schrittweite und Grenzen ersetzen, ohne Rundungsfehler
- [x] `ZoomImageViewViewModel`: `resetZoom()` und drei Bindings für die Deaktivierung ergänzen
- [x] `ZoomImageView`: `zoomIn()`, `zoomOut()`, `resetZoom()` und die drei Zustände nach außen anbieten
- [x] `ZoomImageViewDemoApplication`: Schaltflächen für die drei Aktionen und Regler für die Schrittweite

## 5. Fenster `ImageEditorWindow`

- [x] `ImageEditorWindowView.fxml`: Wurzel von `ChromePane` auf `MenuChromePane` umstellen, bisherigen Inhalt in `body`
- [x] `ImageEditorWindowView.fxml`: `FXMenuPane` ohne `fileTab` und ohne `backstageContent`, je Schaltfläche eine `FXMenuGroupLargeBox`
- [x] `ImageEditorWindowView.fxml`: bevorzugte Größe an der Wurzel statt am Inhalt setzen
- [x] `ImageEditorWindowView`: Karte aktivieren, Aktionen an `imgView` weiterreichen, Deaktivierung binden
- [x] `ImageEditorWindowView`: Schrittweite von `imgView` an `AppSettings` binden
- [x] `ImageEditorWindowView`: `registerShortcuts(scene)` nach dem Muster von `MainWindowView`
- [x] `ImageEditorWindow`: Kürzel an der Szene aus `useChromeFrame` registrieren

## 6. Texte

- [x] `bundle.properties`: Schlüssel für Karte, Gruppe, drei Beschriftungen und drei Tooltips mit Kürzel
- [x] `bundle.properties`: Schlüssel für Kategorie „Bildeditor“ und „Zoom-Schrittweite“
- [x] `bundle_de.properties`: Übersetzung ausschließlich durch den `translator`-Agent

## 7. Tests

- [x] `AppSettingsTest`, `SettingsStoreTest`, `SchemaKeysTest`: neuer Abschnitt, Standard, Grenzen, unbrauchbare Werte
- [x] `SettingsWindowIT`: neue Kategorie, Anzeige, Übernahme mit „OK“, Verwerfen mit „Abbrechen“
- [x] `ZoomImageViewIT`: Stufen für mehrere Schrittweiten, Grenzen, krummer Startwert, Zurücksetzen, Deaktivierung
- [x] `ImageEditorWindowIT`: Ribbon mit einer Karte, einer Gruppe, drei Schaltflächen und ohne Dateimenü
- [x] `ImageEditorWindowIT`: Schaltflächen ändern das angezeigte Bild und werden an den Grenzen deaktiviert
- [x] `ImageEditorWindowIT`: alle Kürzel einschließlich Ziffernblock, wirkungslos bei deaktivierter Schaltfläche
- [x] `ImageEditorWindowIT`: geänderte Schrittweite wirkt im offenen Fenster auf Mausrad, Kürzel und Schaltflächen
- [x] Vorhandene Tests mit 25-%-Stufen auf den neuen Standard anpassen

## 8. Dokumentation und Regeln

- [x] KDoc der geänderten Klassen, `README.md`, `CHANGELOG.md`
- [x] `docs/docs/image-editor.md`: Ribbon, Kürzel, Schrittweite; `docs/docs/main-window.md`: neue Einstellung
- [x] Skill `window` und seine Vorlagen: Ribbon auch im Bildeditor erlauben, dort ohne Dateimenü
- [x] Skill `features`: `FP-004` um die Einstellung, `FP-005` um Ribbon, Kürzel und Schrittweite ergänzen

## 9. Prüfung und Abschluss

- [ ] Planablage `.claude/plans/implementation/ImageEditorRibbon.md`, nach Abschluss per `git rm` entfernen
- [ ] Build, Tests und Bildschirmfotos ausschließlich über die GitHub-Pipeline
- [ ] Bildschirmfotos von Editor- und Einstellungsfenster aus der Pipeline ansehen und zeigen
- [ ] Commit und Push auf `claude/great-turing-6dtsw4`, kein Pull Request
