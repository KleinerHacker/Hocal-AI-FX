# FP-003-IP-03: Laden der Ressourcen

## Voraussetzungen

* IP-01

## Aufgabe 1: Vorbereitung

* [ ] Skills `testing` und `project-docs` laden

## Aufgabe 2: Index

* [ ] `CatalogLoader` liest `catalog/index.yml` über den Klassenlader des Moduls
* [ ] Index gegen sein Schema prüfen und auf `CatalogIndex` abbilden
* [ ] Reihenfolge der Index-Einträge als Reihenfolge der Flows übernehmen
* [ ] Eintrag ohne zugehörige Datei als Fehler melden

## Aufgabe 3: Laden der Dateien

* [ ] Jede Modell-Datei und jede Flow-Datei laden, gegen ihr Schema prüfen und abbilden (Mittel aus IP-01)
* [ ] Typ der Flow-Datei am Wurzelschlüssel `image-flow` oder `video-flow` erkennen
* [ ] Fehler einer Datei als `CatalogException` mit Dateiname und Grund weitergeben
* [ ] Katalog mit einem Fehler wird nie teilweise geladen

## Aufgabe 4: Prüfung zwischen den Dateien

* [ ] Ids der Modelle und Ids der Flows müssen eindeutig sein
* [ ] Jede Modell-Id eines Schritts muss existieren, sonst Fehler `unbekannte Modell-Referenz`
* [ ] Modelltyp muss zur Stufe passen: `image-creation` mit `image`, `video-creation` mit `video`
* [ ] Katalog liefert als Modell der Prompt-Optimierung das erste Modell vom Typ `text`, als Modell des Upscalings das erste vom Typ `upscale`, in Index-Reihenfolge; ohne ein solches ist die Stufe nicht verfügbar, kein Fehler
* [ ] Neue Fehlerklassen anlegen: Modell-Referenz, Typ-Konflikt, doppelte Id, unbekannter Index-Eintrag

## Aufgabe 5: Katalog

* [ ] `FlowCatalog` unveränderlich und threadsicher anlegen
* [ ] Abfragen: alle Modelle, Modell nach Id, alle Flows, Flows eines Typs, erster Flow eines Typs
* [ ] Abfrage: Modell eines Schritts
* [ ] Katalog einmal laden und zwischenspeichern, Einstieg ohne JavaFX nutzbar
* [ ] Katalog ohne Flow eines Typs ist gültig, Abfrage liefert leeres Ergebnis

## Aufgabe 6: Tests

* [ ] Test-Kataloge in Testressourcen: ein gültiger und je einer pro Fehlerfall
* [ ] Test: erster Flow eines Typs entspricht der Index-Reihenfolge
* [ ] Test: der echte Katalog mit dem Demo-Inhalt aus IP-01 lädt und besteht die Prüfung
* [ ] Test: jede YAML-Datei der Ressourcenordner steht im Index (nur im Test prüfbar, im JAR ist der Ordner nicht listbar)
* [ ] Jede Testmethode mit KDoc-Anwendungsfall

## Aufgabe 7: Dokumentation

* [ ] MkDocs-Seite der Formate um die Laderegeln und die Prüfungen ergänzen
* [ ] KDoc von `FlowCatalog` und `CatalogLoader` vervollständigen

## Abschluss

* [ ] Gradle `build` über einen Agenten mit vollem Pfad ausführen
* [ ] Skill `project-docs`: README, MkDocs, KDoc prüfen, CHANGELOG nur bei sichtbarer Änderung
* [ ] Plan-Datei mit `git rm` entfernen, Feature-Plan und Feature-Status im selben Änderungssatz abhaken
