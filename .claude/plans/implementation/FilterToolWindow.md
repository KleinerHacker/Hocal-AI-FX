# Plan: FilterToolWindow

## 1. Filter-Schnittstelle und Laufzeit (`ui.component.provider.editor`)

- [x] `ImageFilter`: `settingsNode` und `settings` durch `createSettings(): FilterSettings?` ersetzen
- [x] Neues Interface `FilterSettings`: Bedienelement `node` und beobachtbare Einstellungswerte
- [x] `FilterRuntime.request(filter, name, settings)`: Einstellungen werden beim Anwenden festgehalten
- [x] Neu `FilterRuntime.preview(filter, image, settings)`: rechnet das Vorschaubild auf dem Prozessor
- [x] Neue Hilfsklasse `PreviewScaler`: verkleinert seitentreu auf höchstens 400×340, ohne Vergrößern

## 2. Schwarz-Weiß-Filter

- [x] `BlackWhiteFilter` mit ID `blackWhite` in `ImageFilter.standard()` registrieren
- [x] Mittelwert aus R, G, B (0–1) über Schwellwert ergibt helle, sonst dunkle Farbe
- [x] Gleichstand mit dem Schwellwert ergibt die dunkle Farbe; Alphakanal bleibt erhalten
- [x] CPU- und GPU-Kernel vergleichen `r + g + b` mit `3 × Schwellwert`
- [x] Einstellungen: `threshold` 0,5, `inverted` aus, `light` `#FFFFFF`, `dark` `#000000`
- [x] „Invertieren“ tauscht helle und dunkle Farbe
- [x] Komponente `BlackWhiteSettings`: Schieberegler 0–1 mit Wertanzeige, Checkbox, zwei `ColorPicker`

## 3. Filter-Leiste

- [x] Neue Komponente `ImageFilterButton`: Schaltfläche 64×64 mit 48er-Icon, Filtername darunter
- [x] `ImageFilterPanel`: Gruppen bleiben; Auswahl, Einstellungsbereich und „Anwenden“ entfallen
- [x] Klick meldet `onOpenFilter` mit dem gewählten Filter; `ImageFilterList` entfällt
- [x] `ImageOperationGroupPane`: beliebige Knoten statt nur `ImageOperationButton` aufnehmen
- [x] Werkzeug-Leiste bleibt unverändert

## 4. Tool-Window `ImageFilterWindow` (`ui.window`)

- [x] `ChromePane`, `FixedWindow.css`, fest 720×480, fenstermodal zum Editor, mittig darüber
- [x] Titel `<Filtername> - Hocal AI`, Anwendungsicon
- [ ] Minimieren und Maximieren sperren, sobald PaneliumFX die Optionen dafür anbietet
- [x] Links Vorschaubild, rechts Einstellungen; ohne Einstellungen ein Hinweistext
- [x] Darunter Trenner; unten rechts „Anwenden“, dann „Abbrechen“; Enter und Escape
- [x] Änderungen an den Einstellungen berechnen nur die Vorschau neu
- [x] „Anwenden“ reiht die Bearbeitung des großen Bilds ein und schließt das Fenster
- [x] „Abbrechen“ schließt ohne Änderung und ohne Verlaufseintrag
- [x] Vorschau folgt dem aktuellen Bild; „Anwenden“ ist ohne Bild oder beim Projektladen gesperrt
- [x] `ImageEditorWindowView` öffnet das Fenster und übernimmt die Anforderung

## 5. Icons und Texte

- [x] `negative@48.png` und `black-white@48.png` durch `icon-creator` zeichnen lassen
- [x] `negative@32.png` mit `git rm` entfernen
- [x] Englische Schlüssel für Filter, Einstellungen, Fenster und Hinweistext anlegen
- [x] Ungenutzten Schlüssel `component.imageFilterPanel.apply` entfernen
- [x] Deutsche Texte durch `translator` erstellen lassen

## 6. Tests

- [x] `BlackWhiteFilterTest`: Schwellwert, Gleichstand, Invertieren, Farben, Alpha, CPU gleich GPU
- [x] `PreviewScalerTest` neu; `FilterRuntimeTest`, `CpuFilterExecutorTest`, `FilterTestData` anpassen
- [x] `ImageFilterPanelIT` auf die neuen Schaltflächen umstellen
- [x] `ImageFilterWindowIT` neu: Vorschau, Einstellungen, Anwenden, Abbrechen, Original unverändert
- [x] `ImageEditorWindowIT` und `HocalIconsTest` anpassen

## 7. Beispielbilder der Filter in MkDocs

- [x] Festes Beispielmotiv als `docs/docs/assets/images/filters/original.png` einchecken
- [x] Neue Gradle-Aufgabe `:app:hocal-ui:filterExamples`: erzeugt je registriertem Filter `<name>.png`
- [x] Beispielbild zeigt nur das Ergebnis mit den Standardeinstellungen
- [x] Neue Seite `docs/docs/filters.md`: Originalbild, je Filter Beschreibung, Einstellungen, Beispielbild
- [x] Seite in `docs/mkdocs.yml` eintragen und aus `image-editor.md` verlinken
- [x] Test: jeder Filter hat ein aktuelles Beispielbild und steht in `filters.md`
- [x] `.claude/commands/image-filter.md`: Beispielbild und Beschreibung sind für neue Filter Pflicht
- [x] Skills `project-docs` und `ci-pipeline`: Regeln zu Filter-Beispielbildern und Screenshots ergänzen

## 8. Demo, Screenshots, Dokumentation

- [x] `ImageFilterWindowDemo` mit je einem Knopf pro Filter anlegen
- [x] `ScreenshotTour`: je ein Bild des Filterfensters für „Negativ“ und „Schwarz-Weiß“
- [x] `docs/docs/image-editor.md`, `CHANGELOG.md`, `README.md` und KDoc aktualisieren
- [x] `.claude/commands/image-filter.md` und Feature-Index FP-005 an den neuen Ablauf anpassen

## 9. Abschluss

- [ ] `:app:hocal-ui:build` und `build` über einen Agenten ausführen
- [ ] `:app:hocal-ui:screenshots` ausführen; Bilder des neuen Fensters an dich senden
- [x] Auf `claude/exciting-fermi-ezhldx` committen und pushen, ohne Pull Request
- [ ] Plan unter `.claude/plans/implementation/FilterToolWindow.md` führen und am Ende mit `git rm` entfernen
