# UiControllers: Business-Logik aus der Oberfläche in Controller

## Aufteilung der vier Klassen

- Controller: `<Name>Controller` neben Fenster oder Komponente, nur bei vorhandener Business-Logik
- Controller: ändert das Projekt, startet Async-Aktionen, arbeitet mit Dateien und Ablagen
- Controller: keine Dialoge, keine Controls, keine Texte aus dem Bundle
- ViewModel: hält den Anzeigezustand, liest Modelle, besitzt den Controller und delegiert
- View: bindet, fragt den Benutzer per Dialog, ruft ausschließlich das ViewModel
- Fenster und Komponente: rufen ebenfalls ausschließlich das ViewModel
- `fx:controller` in FXML bezeichnet weiterhin die View

## 1. `MainWindowController`

- [x] Projekt: neu aus Vorlage, Passwortbedarf, Laden, Speichern, „zuletzt verwendet“ pflegen
- [x] Medien: Import, Export, Umbenennen, Löschen, Ausschneiden, Kopieren, Einfügen, Verschieben
- [x] Ordner: Anlegen, Umbenennen, Löschen, Ausschneiden, Kopieren, Einfügen, Verschieben, Statistik
- [x] Einfügen von außen: Dateien trennen, Bild benennen, Zwischendatei schreiben und entfernen
- [x] Herausziehen und Kopieren nach außen über `DragExport` und `SystemClipboard`
- [x] Fensterstatus, Einstellungen, Vorlagen laden und speichern; Aufräum-Aufgabe starten
- [x] Offene Bearbeitungen verwerfen, Aufgabe oder laufende Aktion abbrechen
- [x] `MainWindowView`, `MainWindowViewModel`, `MainWindow` ohne ändernde `ProjectManager`- oder `AsyncTasks`-Aufrufe
- [x] Konfliktfragen, Rückfragen und Fehlertexte bleiben in der View

## 2. `ImageEditorWindowController`

- [x] Async-Aufgabe einer Bearbeitung aufbauen und einreihen
- [x] Medium per ID finden, Versionsgrenze prüfen, Ergebnis speichern
- [x] Fehler als Ergebnistyp melden; den Text bildet das ViewModel
- [x] Zähler fehlgeschlagener Bearbeitungen aus der View übernehmen
- [x] Bild der neuesten Version laden
- [x] Fensterstatus laden und speichern

## 3. `CropController` und `SettingsWindowController`

- [x] `CropController`: Zuschnitt rechnen und Async-Schritte liefern
- [x] `CropTool` behält nur Overlay und Gesten
- [x] `SettingsWindowController`: Einstellungen lesen und übernehmen
- [x] `SettingsWindowViewModel` behält Umrechnung und Texte

## Ohne Controller

- Reine Anzeige: Galerie, Baum, Statusleiste, Queue, Historie, Thumbnail, Zoom, Ordnereigenschaften, Dialoge
- `FilterRuntime`, `MediaExport`, `DragExport`, `SystemClipboard`, `EditorWindows` bleiben eigene Klassen

## 4. Tests

- [x] Je Controller ein Entwicklertest ohne Fenster: `<Name>ControllerTest`
- [ ] Bestehende Oberflächentests bleiben ohne Verhaltensänderung grün
- [x] Ohne feste Wartezeiten, nur auf Zustände oder Ergebnisse warten
- [ ] Prüfung ausschließlich über die GitHub-Pipeline, kein lokaler Build

## 5. Skill `ui-architecture` und Verweise

- [x] Neues Skill `ui-architecture` mit der Aufteilung in vier Klassen
- [x] Aus `ui-styling` umziehen: Architektur, Controls in FXML, Bindings, Einbinden von Komponenten
- [x] `ui-styling` behält Darstellung und I18N; Beschreibung entsprechend anpassen
- [x] Verweise in `component`, `window`, `dialog`, `ui-async` auf `ui-architecture` umstellen
- [x] Agenten `component-*`, `window-*`, `dialog-*` laden zusätzlich `ui-architecture`
- [x] Kommandos `image-tool.md`, `image-filter.md` verweisen auf `ui-architecture`
- [x] `component`, `window`, `testing`: Controller und seinen Test nennen
- [x] Vorlagen `TemplateComponentController.kt` und `TemplateWindowController.kt` ergänzen
- [x] `image-tool.md`: Controller eines Werkzeugs beschreiben
- [x] README, MkDocs und CHANGELOG bleiben unverändert

## 6. Ablage und Abschluss

- [x] Plan nach `.claude/plans/implementation/UiControllers.md` übernehmen
- [ ] Commits auf `claude/relaxed-turing-qyz6ow`, Teil von PR #61
- [ ] Danach in `claude/copyright-years-2026-2027` mergen, neue Dateiköpfe auf 2026-2027
- [ ] Fertigen Plan im selben Änderungssatz per `git rm` entfernen
