# FP-004 IP-01: Settings Storage And Usage

## Aufgabe 1: Vorbereitung

* [ ] Skills `features`, `ui-styling`, `ui-tooling`, `component`, `testing` und `project-docs` laden
* [ ] Status von IP-01 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus
* [ ] `jackson-dataformat-yaml` und für Tests `json-schema-validator` in `app/ui/build.gradle.kts` ergänzen; Versionen wie in `lib/model`
* [ ] `module-info.java`: YAML-Modul einbinden, Paket `data` für `tools.jackson.databind` öffnen
* [ ] Lizenzprüfung des Builds beachten; fehlende Lizenz beim Nutzer melden

## Aufgabe 2: Datenklassen und Schema

* [ ] `Settings` mit `GeneralSettings` und `AppearanceSettings` im Paket `data` anlegen
* [ ] `GeneralSettings`: `openRecent`, `recentlySaved` als Listen von Strings, `maxOpenRecent` mit Standard 10
* [ ] `AppearanceSettings`: `tileScale` mit Standard 1,0 und `hoverZoom` mit Standard 1,25
* [ ] Grenzen als Konstanten: `maxOpenRecent` ab 0, `tileScale` 0,75 bis 1,25, `hoverZoom` 1,0 bis 1,5
* [ ] Bindung über `@JsonCreator` und `@JsonProperty` wie bei den Klassen des Manifests
* [ ] `settings.schema.json` nach JSON Schema 2020-12 mit Beschreibung, Standardwerten und Grenzen anlegen

## Aufgabe 3: Store

* [ ] `AppHome.settingsFile` für `.hocal-ai/settings.yaml` ergänzen
* [ ] `SettingsStore` mit `load()` und `save()` nach dem Muster von `StatusStore` anlegen
* [ ] Fehlende oder unlesbare Datei ergibt die Standardwerte und wird neu geschrieben
* [ ] Fehlende oder unbrauchbare Einzelwerte ergeben ihren Standard; Werte außerhalb der Grenzen werden begrenzt; beides wird geloggt
* [ ] Unbekannte Schlüssel verhindern das Lesen nicht
* [ ] Atomares Schreiben über temporäre Datei; gemeinsamen Code mit `StatusStore` in einen Helfer ziehen
* [ ] Fehler beim Lesen und Schreiben erreichen den Aufrufer nie

## Aufgabe 4: Gemeinsamer Zustand

* [ ] `AppSettings` als einziges Objekt mit FX-Properties für alle Werte anlegen
* [ ] Listen nach außen nur lesbar; Änderungen über `recordOpened`, `recordSaved`, `removeRecent` und `apply`
* [ ] `recordOpened` trägt in `openRecent` ein, `recordSaved` in `recentlySaved` und `openRecent`
* [ ] Pfade absolut und normalisiert vergleichen; vorhandener Eintrag rückt nach vorn, nie doppelt
* [ ] Beide Listen auf `maxOpenRecent` kürzen, auch sofort beim Verkleinern; 0 leert sie
* [ ] Jede Änderung schreibt die Datei; `apply` übernimmt mehrere Werte mit einem Schreibvorgang
* [ ] Settings-Datei für Tests und Demos austauschbar machen; kein Test berührt die Datei des Nutzers

## Aufgabe 5: Verknüpfung

* [ ] `MainWindowView`: nach erfolgreichem Laden `recordOpened` mit der Datei aufrufen
* [ ] `MainWindowView`: nach erfolgreichem Speichern und Speichern unter `recordSaved` aufrufen
* [ ] Fehler und Abbruch ändern keine Liste
* [ ] `Gallery` erhält Properties `tileScale` und `hoverZoom`; `MainWindowView` bindet sie an `AppSettings`
* [ ] Layoutgröße der Kachel: `ITEM_WIDTH` und `ITEM_HEIGHT` mal `tileScale`, als Bindung
* [ ] `GalleryItem` erhält Property `hoverZoom`; die Animation nutzt sie statt `HOVER_SCALE`
* [ ] Transformation nutzt nur `hoverZoom`; `tileScale` steckt bereits in der Layoutgröße
* [ ] Demos von `Gallery` und `GalleryItem` um Regler für beide Faktoren ergänzen

## Aufgabe 6: Tests

* [ ] Schreiben und Lesen ergibt dieselben Einstellungen; geschriebene Datei besteht die Prüfung gegen das Schema
* [ ] Fehlende Datei, kaputtes YAML, falscher Typ und Wert außerhalb der Grenzen einzeln prüfen, mit Log-Eintrag
* [ ] Listen: Reihenfolge, keine Doppelten, Kürzen, Maximum 0, Speichern landet in beiden Listen
* [ ] Galerie: Standardwerte ergeben die heutige Größe; Änderung wirkt auf bereits angezeigte Kacheln
* [ ] Zoom ist Kachelgröße mal `hoverZoom`, auch bei `tileScale` 0,75 und 1,25
* [ ] Laden und Speichern über das Hauptfenster füllen die Listen; ein Fehler nicht
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
