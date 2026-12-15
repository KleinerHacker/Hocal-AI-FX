# FP-003-IP-01: YAML- und JSON-Dateien mit Datenklassen

## Voraussetzungen

* keine; Freigabe der Abhängigkeiten wird in Aufgabe 1 bei der Ausführung eingeholt

## Aufgabe 1: Vorbereitung und Freigaben

* [ ] Skills `ci-pipeline`, `project-docs` und `testing` laden
* [ ] Benutzer um Freigabe der neuen Abhängigkeiten bitten: YAML-Lesen, JSON-Schema-Validierung, eventuell Kotlin-Modul für Jackson
* [ ] Dokumentation der Bibliotheken beim Benutzer erfragen, da sie in `external-docs.md` nicht verlinkt ist
* [ ] Video-, Text- und Upscaling-Demomodell vom Benutzer nennen lassen
* [ ] Gradle-Lizenzprüfung beachten, fehlende Lizenz dem Benutzer melden

## Aufgabe 2: Modul

* [ ] Modul `lib/flow` (`hocal-flow`) in `settings.gradle.kts` eintragen
* [ ] `build.gradle.kts` nach dem Muster von `lib/model` anlegen, ohne JavaFX und ohne Abhängigkeit auf andere Anwendungsmodule
* [ ] Freigegebene Abhängigkeiten ergänzen
* [ ] `module-info.java` anlegen, nur die öffentlichen Pakete exportieren
* [ ] Ressourcenordner `catalog` und `schemas` anlegen, beide keine Pakete

## Aufgabe 3: Datenklassen des Modells

* [ ] Enum `ModelType` mit `IMAGE`, `VIDEO`, `TEXT` und `UPSCALE` anlegen; `TEXT` und `UPSCALE` nur für die impliziten Stufen
* [ ] `ModelDefinition` mit Schema-Version, Id, Name, Typ, Beschreibung, Hugging Face, Lizenz und Hardware-Hinweis anlegen
* [ ] `HuggingFaceRef` mit URL, Revision und Dateiliste anlegen
* [ ] `ModelFile` mit Id, Pfad, Zielordner, SHA-256 und Größe in Bytes anlegen
* [ ] `LicenseRef` mit Name und URL, `HardwareHint` mit Mindest-Grafikspeicher anlegen
* [ ] KDoc an jeder Klasse und jedem Feld

## Aufgabe 4: Datenklassen des Flows

* [ ] Enum `FlowType` mit `IMAGE` und `VIDEO` anlegen
* [ ] Sealed-Klasse `FlowDefinition` mit `ImageFlow` und `VideoFlow`, je mit Schema-Version, Id und Name
* [ ] `ImageFlow` mit der Stufe `image-creation` anlegen; Prompt-Optimierung und Upscaling sind keine Stufen der Datei
* [ ] `VideoFlow` mit der Stufe `video-creation` anlegen
* [ ] Sealed-Klasse `FlowStep` mit `ModelStep` (Modell-Id) als einziger Schrittart anlegen
* [ ] `CatalogIndex` mit geordneter Liste der Modell- und Flow-Dateien anlegen

## Aufgabe 5: Lesen und Fehler

* [ ] Leser einer YAML-Datei in die Datenklassen mit Kebab-Case-Benennung anlegen
* [ ] Unbekannte Felder, unbekannte Stufen und unbekannte Schrittarten ablehnen
* [ ] Wurzelschlüssel `image-flow` oder `video-flow` als einzigen Schlüssel der obersten Ebene erkennen
* [ ] Fehlerhierarchie `CatalogException` anlegen: Datei nicht gefunden, ungültiges YAML, Schema-Verletzung
* [ ] Fehlermeldungen nennen Datei und Feldpfad

## Aufgabe 6: JSON-Schemas

* [ ] Schemas `index`, `model`, `image-flow` und `video-flow` (Draft 2020-12) unter `schemas` handschriftlich anlegen
* [ ] Zusätzliche Eigenschaften in allen Schemas verbieten
* [ ] Stufe der Basis-Flows in den Schemas ausdrücken
* [ ] Prüfung eines YAML-Baums gegen sein Schema vor dem Abbilden auf die Datenklassen
* [ ] Fehler der Schema-Prüfung nennen Datei und Pfad des Feldes
* [ ] Konsistenztest: jede Schema-Eigenschaft existiert in der Klasse und umgekehrt

## Aufgabe 7: Demo-Inhalt

* [ ] Modell-Datei für Krea 2 anlegen; Lizenz, Gating, Repository, Revision, Dateien, Größen und Prüfsummen mit dem Benutzer prüfen
* [ ] Modell-Datei für das vom Benutzer genannte Video-Modell anlegen
* [ ] Modell-Datei vom Typ `text` für die Prompt-Optimierung anlegen, Modell vom Benutzer nennen lassen
* [ ] Modell-Datei vom Typ `upscale` für das Upscaling anlegen, Modell vom Benutzer nennen lassen
* [ ] Image-Flow und Video-Flow mit der Pflichtstufe anlegen
* [ ] Index-Datei `catalog/index.yml` mit den sechs Dateien anlegen
* [ ] Kommentarzeile `# yaml-language-server: $schema=...` in jede YAML-Datei setzen
* [ ] Keine URL, Revision oder Prüfsumme erfinden; fehlende Angaben beim Benutzer erfragen

## Aufgabe 8: Tests und Dokumentation

* [ ] Tests: gültige Dateien werden gelesen, jede Art von Verletzung schlägt mit präziser Meldung fehl
* [ ] Test: jede Demo-Datei besteht ihr Schema und wird auf die Datenklassen abgebildet
* [ ] Jede Testmethode mit KDoc-Anwendungsfall
* [ ] `.claude/rules/architecture.md`, README-Strukturabschnitt und Modulliste der CI-Pipeline ergänzen
* [ ] MkDocs-Seite zu den Formaten mit Verweis auf die Schemas anlegen

## Abschluss

* [ ] Gradle `build` über einen Agenten mit vollem Pfad ausführen
* [ ] Skill `project-docs`: README, MkDocs, KDoc prüfen, CHANGELOG nur bei sichtbarer Änderung
* [ ] Plan-Datei mit `git rm` entfernen, Feature-Plan und Feature-Status im selben Änderungssatz abhaken
