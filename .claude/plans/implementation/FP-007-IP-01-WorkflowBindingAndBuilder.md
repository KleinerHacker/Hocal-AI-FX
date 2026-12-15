# FP-007-IP-01: Workflow-Anbindung und Builder

## Voraussetzungen

* FP-005 IP-03, FP-003 IP-01, FP-003 IP-03

## Aufgabe 1: Vorbereitung

* [ ] Skills `testing` und `project-docs` laden
* [ ] Formate und Schemas aus FP-003 IP-01 prüfen, Änderungen erfolgen an Ort und Stelle ohne neue Version

## Aufgabe 2: Format

* [ ] Abschnitt `workflow` der Modell-Datei festlegen: Datei, Eingaben, Ausgabe, Parameter
* [ ] Eingaben: `prompt`, `seed`, `input-image` bei Bedarf, `model-files` mit einem Ziel je Datei-Id des Modells
* [ ] Ziel als `"<Knoten-Id>.<Eingabename>"`, Ausgabe als Knoten mit Art Text, Bild oder Video; Text über einen Textausgabe-Knoten wie `PreviewAny`
* [ ] Parameter mit Id, Name, Typ, Vorgabe, Grenzen, Werteliste, `mode` (`editable`, `read-only`, `constant`) und Ziel
* [ ] Voreinstellung von Parameterwerten im Schritt eines Flows ergänzen
* [ ] Schemas, Datenklassen, Konsistenztest und Docs-Seite von FP-003 anpassen

## Aufgabe 3: Ressourcen und Prüfung

* [ ] Ordner `catalog/workflows` anlegen, Index nennt die Workflow-Dateien
* [ ] Demo-Modelle aus FP-003 IP-01 um `workflow` und Workflow-Dateien ergänzen, Angaben mit dem Benutzer prüfen
* [ ] Prüfung beim Laden: Ziele zeigen auf vorhandene Knoten und Eingaben, Pflichteingaben der Stufenart vorhanden
* [ ] Prüfung beim Laden: Vorgabe passt zu Typ und Grenzen, Parameter-Ids eindeutig
* [ ] Workflow mit gesperrtem Knotentyp ablehnen, der Lader erhält die gesperrten Typen als Parameter

## Aufgabe 4: Builder

* [ ] `WorkflowBuilder` in `lib/comfy`, Paket `workflow`, arbeitet auf einer Kopie, der Katalog bleibt unverändert
* [ ] Werte einer Stufe schreiben: Prompt, Dateinamen des Modells, Seed, Eingabebild, Parameter
* [ ] Neuer zufälliger Seed bei jedem Senden, solange der Benutzer ihn nicht festgelegt hat
* [ ] Konstanten (`constant`) in den Workflow schreiben
* [ ] Nicht vorhandenes Ziel als typisierten Fehler melden

## Aufgabe 5: Prüfung am Server

* [ ] Installierte Dateinamen über `objectInfo` der Fassade lesen und mit dem Modell vergleichen
* [ ] Ziele gegen die dem Server bekannten Knoten prüfen

## Aufgabe 6: Tests und Doku

* [ ] Tests: jedes Ziel, Seed zufällig und fest, Konstanten, fehlendes Ziel, gesperrter Knoten, Modellvergleich mit WireMock
* [ ] KDoc, README und MkDocs-Seite der Formate prüfen

## Abschluss

* [ ] Gradle `build` über einen Agenten mit vollem Pfad ausführen
* [ ] Skill `project-docs`: README, MkDocs, KDoc prüfen, CHANGELOG nur bei sichtbarer Änderung
* [ ] Plan-Datei mit `git rm` entfernen, Feature-Plan und Feature-Status im selben Änderungssatz abhaken
