# FP-003-IP-02: Projektdatei-Formate

## Voraussetzungen

* keine (FP-001 und FP-002 sind abgeschlossen); parallel zu IP-01 möglich

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `testing`, `project-docs` und `ui-styling` laden
* [ ] Agent `model-explore` vor jeder Änderung am Property-Modell verwenden

## Aufgabe 2: Feldmenge festlegen

* [ ] Feldmenge von `Medium` mit dem Benutzer abstimmen; Vorschlag: `flow`, `prompt`, `optimizedPrompt`, `stages`, `seed`
* [ ] Eintrag der Stufenliste festlegen: Stufenname, Modell-Id, Parameter als Text je Parameter-Id
* [ ] Entscheiden, ob die Medium-weite `parameters`-Map entfällt; Vorschlag: Parameter wandern in die Stufen
* [ ] Das Einzelfeld `model` entfällt

## Aufgabe 3: POJOs in `lib/model`

* [ ] `Medium` um die festgelegten Felder erweitern, Feld `model` entfernen, KDoc anpassen
* [ ] Neue Datenklasse für den Stufeneintrag im Paket `project` anlegen
* [ ] Jackson-Abbildung prüfen, Standardwerte beibehalten, damit leere Felder `null` bleiben
* [ ] Validierung in `ProjectValidator` ergänzen, falls Stufenname oder Modell-Id leer sein darf
* [ ] `ProjectFormat.FORMAT_VERSION` bleibt unverändert bei 1
* [ ] Keine Migration, keine Übergangslogik und keine Prüfung auf ältere Dateien schreiben

## Aufgabe 4: Property-Modelle in `lib/fx-model`

* [ ] Agent `model-creator` für `MediumProperty` und das neue Property-Modell des Stufeneintrags verwenden
* [ ] Feldspiegelung, Änderungsweitergabe bis zur Wurzel und `refresh()` nach Skill `fx-model` umsetzen
* [ ] Pflicht-Tests des Skills für beide Property-Modelle anlegen
* [ ] `ReferenceProperty` und `ProjectManager` auf Folgeänderungen prüfen

## Aufgabe 5: Anpassung in `app/ui`

* [ ] `MediumDetails` an die neuen Felder anpassen
* [ ] `ProjectMediaSource` liest die neuen Felder statt `model` und `flow`
* [ ] Generierungs-Details zeigen vorerst Flow-Id und Modell-Ids der Stufen als Text
* [ ] Aussehen der Details bleibt ansonsten unverändert, die Umgestaltung folgt in IP-04
* [ ] `ProjectMediaSourceTest`, `MediaTestData`, `GenerationDetailsViewModelTest` und `GenerationDetailsViewTest` anpassen

## Aufgabe 6: Tests und Dokumentation

* [ ] Tests: `MediumTest`, `ProjectFormatTest`, `StorageFixtures`, Rundlauf Schreiben und Lesen
* [ ] `ProjectManagerTest`, `ReferencePropertyTest` und `HistoryListTest` auf das neue `Medium` anpassen
* [ ] Jede Testmethode mit KDoc-Anwendungsfall
* [ ] Formatbeschreibung in KDoc von `Medium` und, wo vorhanden, in README und MkDocs anpassen

## Abschluss

* [ ] Gradle `build` über einen Agenten mit vollem Pfad ausführen
* [ ] Skill `project-docs`: README, MkDocs, KDoc prüfen, CHANGELOG nur bei sichtbarer Änderung
* [ ] Plan-Datei mit `git rm` entfernen, Feature-Plan und Feature-Status im selben Änderungssatz abhaken
