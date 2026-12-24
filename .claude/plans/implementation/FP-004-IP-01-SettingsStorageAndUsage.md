# FP-004 IP-01: Settings Storage And Usage

* Nach Freigabe ersetzt dieser Inhalt `.claude/plans/implementation/FP-004-IP-01-SettingsStorageAndUsage.md`
* Neu gegenüber bisher: Status Store wird auf `status.yaml` mit Schema und Datenklassen umgestellt
* Alte `status.properties` wird ignoriert; das Fenster startet einmalig mit Standardwerten

## Aufgabe 1: Vorbereitung

* [ ] Skills `features`, `ui-styling`, `ui-tooling`, `component`, `testing` und `project-docs` laden
* [ ] Status von IP-01 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus
* [ ] `app/ui/build.gradle.kts`: `jackson-dataformat-yaml`, für Tests `json-schema-validator`; Versionen wie `lib/model`
* [ ] `module-info.java`: Jackson und YAML einbinden, Paket `data` für `tools.jackson.databind` öffnen
* [ ] Lizenzprüfung des Builds beachten; fehlende Lizenz beim Nutzer melden

## Aufgabe 2: Gemeinsame YAML-Basis

* [ ] Internen Helfer im Paket `data` für Lesen als YAML-Baum und atomares Schreiben anlegen
* [ ] Fehlende oder unlesbare Datei ergibt die Standardwerte und wird neu geschrieben
* [ ] Fehlende oder unbrauchbare Einzelwerte ergeben ihren Standard; Werte außerhalb der Grenzen werden begrenzt
* [ ] Unbrauchbare und begrenzte Werte loggen; Fehler beim Lesen und Schreiben erreichen den Aufrufer nie
* [ ] Schreiben über `@JsonProperty`; Lesen wertweise aus dem Baum, ohne `@JsonCreator`

## Aufgabe 3: Status Store auf YAML

```yaml
mainWindow:
  bounds:
    x: 30.0
    y: 40.0
    width: 1280.0
    height: 800.0
  maximized: false
  dividers:
    treeGallery: 0.25
```

* [ ] Datenklassen `ApplicationStatus`, `MainWindowStatus`, `WindowBounds`, `MainWindowDividers` passend zur Struktur anlegen
* [ ] Ohne Position fehlen `x` und `y`; nur eines von beiden wird verworfen und geloggt
* [ ] `status.schema.json` nach JSON Schema 2020-12 mit Beschreibung, Standardwerten und Grenzen anlegen
* [ ] `AppHome.statusFile` zeigt auf `.hocal-ai/status.yaml`
* [ ] `StatusStore` behält `load()` und `save()`, nutzt den Helfer statt `Properties`
* [ ] `save` schreibt die Datei vollständig aus den Datenklassen; unbekannte Schlüssel entfallen
* [ ] `MainWindow` an die neuen Datenklassen anpassen

## Aufgabe 4: Settings-Datenklassen, Schema und Store

* [ ] `Settings`, `GeneralSettings`, `AppearanceSettings` im Paket `data` anlegen
* [ ] `GeneralSettings`: `openRecent`, `recentlySaved` als String-Listen, `maxOpenRecent` Standard 10, ab 0
* [ ] `AppearanceSettings`: `tileScale` 1,0 (0,75 bis 1,25), `hoverZoom` 1,25 (1,0 bis 1,5)
* [ ] `settings.schema.json` nach JSON Schema 2020-12 mit Beschreibung, Standardwerten und Grenzen anlegen
* [ ] `AppHome.settingsFile` für `.hocal-ai/settings.yaml` ergänzen
* [ ] `SettingsStore` mit `load()` und `save()` auf dem gemeinsamen Helfer anlegen
* [ ] Unbekannte Schlüssel verhindern das Lesen nicht

## Aufgabe 5: Gemeinsamer Zustand

* [ ] `AppSettings` als einziges Objekt mit FX-Properties für alle Werte anlegen
* [ ] Listen nach außen nur lesbar; Änderungen über `recordOpened`, `recordSaved`, `removeRecent`, `apply`
* [ ] `recordOpened` trägt in `openRecent` ein, `recordSaved` in `recentlySaved` und `openRecent`
* [ ] Pfade absolut und normalisiert vergleichen; vorhandener Eintrag rückt nach vorn, nie doppelt
* [ ] Beide Listen auf `maxOpenRecent` kürzen, auch sofort beim Verkleinern; 0 leert sie
* [ ] Jede Änderung schreibt die Datei; `apply` übernimmt mehrere Werte mit einem Schreibvorgang
* [ ] Datei erst durch `load(file)` wählen; ohne `load` wird nichts geschrieben

## Aufgabe 6: Verknüpfung

* [ ] `MainWindow` erhält Parameter `settingsFile` neben `statusFile` und lädt `AppSettings`
* [ ] `MainWindowView`: nach erfolgreichem Laden `recordOpened`, nach Speichern und Speichern unter `recordSaved`
* [ ] Fehler und Abbruch ändern keine Liste
* [ ] `Gallery` erhält Properties `tileScale`, `hoverZoom`; `MainWindowView` bindet sie an `AppSettings`
* [ ] Layoutgröße der Kachel: `ITEM_WIDTH` und `ITEM_HEIGHT` mal `tileScale`, als Bindung
* [ ] `GalleryItem` erhält Property `hoverZoom`; die Animation nutzt sie statt `HOVER_SCALE`
* [ ] Transformation nutzt nur `hoverZoom`; `tileScale` steckt bereits in der Layoutgröße
* [ ] Demos von `Gallery` und `GalleryItem` um Regler für beide Faktoren ergänzen

## Aufgabe 7: Tests

* [ ] Beide Stores: Rundlauf; geschriebene Dateien bestehen die Prüfung gegen ihr Schema
* [ ] Fehlende Datei, kaputtes YAML, falscher Typ, Grenzverletzung einzeln prüfen, mit Log-Eintrag
* [ ] Bestehende Status-Tests auf YAML umstellen; alle Fenster-Tests nutzen eigene Dateien
* [ ] Listen: Reihenfolge, keine Doppelten, Kürzen, Maximum 0, Speichern landet in beiden Listen
* [ ] Galerie: Standardwerte ergeben heutige Größe; Änderung wirkt auf bereits angezeigte Kacheln
* [ ] Zoom ist Kachelgröße mal `hoverZoom`, auch bei `tileScale` 0,75 und 1,25
* [ ] Hauptfenster: „Speichern“ füllt beide Listen, ein Fehler nicht
* [ ] Öffnen und „Speichern unter“ brauchen Dateidialoge; dort deckt nur der `AppSettings`-Test ab
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 8: Dokumentation

* [ ] Skill `project-docs` anwenden; README, MkDocs `main-window.md` und KDoc anpassen
* [ ] CHANGELOG: Eintrag zu `status.properties` korrigieren, Settings-Datei ergänzen
* [ ] FP-005 und dessen IP-10: Status-Format und Schlüsselnamen auf YAML anpassen
* [ ] Feature Plan FP-004: Umstellung des Status Stores im Abschnitt von IP-01 vermerken

## Aufgabe 9: Build und Abschluss

* [ ] Build über einen Agenten mit dem Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle Abschnitt 6, Überschrift Abschnitt 7, Abhängigkeitsgraph Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Auf `claude/lucid-noether-zqjtf3` committen und pushen, ohne Pull Request
