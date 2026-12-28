# PropertiesAndYaml: Properties als `val`, YAML nur über Data Classes

## Verhalten

- Oberfläche und Dateiformate bleiben unverändert
- Kaputter Einzelwert: nur dieser Wert wird Standard und protokolliert
- Schlüssel ohne Wert: gilt als fehlend, ohne Protokoll
- Wert außerhalb der Grenzen: wird begrenzt und protokolliert
- Unbrauchbare Vorlage: wird ganz ausgelassen und protokolliert

## 1. Properties (`app/ui`)

- [x] Jedes `fun xyzProperty()` der Komponenten wird `val xyzProperty`
- [x] Gleiches für `FolderPropertiesWindow`
- [x] `var onXyz` für FXML bleibt und nutzt die neue Property
- [x] Aufrufer in Hauptcode, Tests, Demos und `ScreenshotTour` anpassen
- [x] Regel in Skill `component` samt Vorlagen aufnehmen, auch für `window`

## 2. Einstellungen und Status (`app/ui`, Paket `data`)

- [x] Data Classes `SettingsDocument` und `StatusDocument` samt Unterabschnitten, Felder nullbar
- [x] `YamlFile` liest direkt in diese Data Classes, ohne `JsonNode`
- [x] Jackson-Deserialisierer je Werttyp melden unbrauchbare Werte mit Schlüsselname
- [x] Keine automatische Typumwandlung einzelner Werte
- [x] Standardwerte und Grenzen beim Übertragen der Data Classes in `Settings`, `MainWindowStatus`
- [x] `YamlSection.kt` per `git rm` entfernen

## 3. Projektvorlagen

- [x] `ProjectTemplate`, `ProjectTemplateTexts`, `ProjectTemplateFolder` direkt per Jackson lesen
- [x] Pflichtfelder und Ordnerstruktur beim Erzeugen der Data Classes prüfen
- [x] `ProjectTemplateReader.kt` per `git rm` entfernen

## 4. JSON-Schemas

- [x] Vorhandene drei Schemas gegen neue Data Classes abgleichen, keine Abweichung
- [x] Jede neu entstehende YAML-Struktur erhält ein eigenes JSON-Schema
- [x] `SchemaKeysTest`: Schlüssel von Schema und Data Classes stimmen überein

## 5. Skill `yaml`

- [x] Neu `.claude/skills/yaml/SKILL.md`
- [x] Skill in `.claude/CLAUDE.md` verpflichtend eintragen

## 6. Tests

- [x] `MainWindowStatusTest` liest über `StatusStore`
- [x] Neue Fälle: Abschnitt ist kein Mapping, Zahl als Text, Schlüssel ohne Wert

## 7. Abschluss

- [x] KDoc, `module-info.java`-Kommentar, Feature-Datei `FP-004-ApplicationSettings.md`
- [x] `README.md`, `docs`, `CHANGELOG.md` prüfen
- [ ] Commit und Push auf `claude/festive-einstein-vbdtfb` (PR #38), keine lokalen Builds
- [ ] Pipeline prüfen, bis alle Jobs grün sind
