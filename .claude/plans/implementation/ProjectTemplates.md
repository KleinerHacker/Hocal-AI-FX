# Projekt-Templates aus YAML-Dateien

## Format einer Template-Datei

```yaml
name: Short film                  # Pflicht
description: Folders for a film.  # optional
translations:                     # optional
  de:
    name: Kurzfilm
    description: Ordner für einen Film.
folders:                          # optional, beliebig tief
  - name: Scenes                  # Pflicht
    translations:                 # optional
      de: Szenen
    folders:
      - name: Drafts
```

## Aufgabe 1: Plan ablegen

* [x] Plan nach `.claude/plans/implementation/ProjectTemplates.md` übernehmen und committen

## Aufgabe 2: Data Class, Schema, Built-ins

* [x] Data Classes `ProjectTemplate` und `ProjectTemplateFolder` in `app/ui`, Paket `data`, anlegen
* [x] JSON-Schema `project-template.schema.json` neben `settings.schema.json` ablegen
* [x] Built-ins `empty.yaml` und `media-types.yaml` unter `resources/.../data/templates` anlegen
* [x] Deutsche Texte unverändert aus `bundle_de.properties` in die Built-ins übernehmen
* [x] Schlüssel `window.main.template.*` aus beiden Message-Bundles entfernen
* [x] Sprache nach geladenem Bundle wählen; ohne passende Übersetzung gilt der Standardtext
* [x] Enum `ui.window.ProjectTemplate` entfernen

## Aufgabe 3: Laden

* [x] `ProjectTemplateStore`: erst Built-ins, dann `*.yaml`/`*.yml` aus `~/.hocal-ai/templates` nach Dateiname
* [x] `AppHome.templatesDirectory` ergänzen; fehlender Ordner wird beim Öffnen des Hauptfensters angelegt
* [x] Fehlerhafte Datei (YAML, fehlender Name, ungültiger oder doppelter Ordnername): überspringen, `WARN` loggen
* [x] Unbekannte Schlüssel ignorieren; der Store wirft nie
* [x] `MainWindow` bekommt Parameter `templatesDirectory` mit Standardwert, für Tests ersetzbar

## Aufgabe 4: Ordnerstruktur im Projekt

* [x] Data Class `FolderStructure` (Name, Unterordner) in `lib/fx-model` anlegen
* [x] `ProjectManager.reset` nimmt verschachtelte Struktur statt Liste von Namen
* [x] Namen rekursiv mit `ProjectNameRules` prüfen, eindeutig je Ebene
* [x] Tests in `ProjectManagerTest` anpassen und für verschachtelte Ordner ergänzen

## Aufgabe 5: Oberfläche

* [x] Icon `template-default@128.png` per `icon-creator` für eigene Templates zeichnen
* [x] Built-ins behalten Icons `template-empty` und `template-media-types` (Zuordnung im Code)
* [x] Seite „Neu“: zwei feste Knöpfe durch scrollbare Liste (`boxTemplates`) im FXML ersetzen
* [x] View erzeugt je Template einen `EntryButton`, gesperrt über `replaceBlocked`
* [x] Liste bei jedem Öffnen der Seite „Datei“ neu einlesen

## Aufgabe 6: Tests

* [x] `ProjectTemplateStoreTest`: Reihenfolge, Übersetzungen, Verschachtelung, fehlerhafte Dateien, fehlender Ordner
* [x] Built-ins gegen das Schema prüfen (`SchemaSupport`)
* [x] `MainWindow*IT` auf neue Knopf-IDs und temporären Template-Ordner umstellen
* [x] `MainWindowFileMenuIT`: eigenes Template aus Datei erscheint und erzeugt seine Ordner

## Aufgabe 7: Dokumentation

* [x] Neue Seite `docs/docs/project-templates.md`: Ordner, Format, Beispiel, Regeln, Fehlerverhalten
* [x] Seite in `mkdocs.yml` aufnehmen und aus `main-window.md` verlinken
* [x] `README.md`, `CHANGELOG.md` und KDoc aktualisieren
* [x] Feature-Dokument `FP-004-ApplicationSettings.md` an die neuen Templates anpassen
* [x] Skill `translation`: Hinweis, dass auch die Built-in-Template-YAMLs Übersetzungen (`translations`) enthalten
* [x] Dort festhalten: Übersetzungen in diesen Dateien erstellt und prüft ebenfalls der `translator`-Agent

## Aufgabe 8: Auslieferung und Prüfung

* [ ] Kein lokaler Build und keine lokalen Tests
* [ ] Commit und Push auf `claude/relaxed-sagan-1nl7gv`; die Änderung landet in PR #37
* [ ] Pipeline von PR #37 prüfen und Fehler beheben
* [ ] Plandatei nach grüner Pipeline mit `git rm` entfernen
