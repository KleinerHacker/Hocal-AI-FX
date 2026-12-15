# FP-010-IP-01: Modell-Download und Entfernen

## Voraussetzungen

* FP-003 IP-03, FP-006 IP-01, FP-006 IP-02, FP-006 IP-04

## Aufgabe 1: Vorbereitung

* [ ] Skills `testing` und `project-docs` laden
* [ ] Prüfen, ob ComfyUI neue Dateien ohne Neustart sieht

## Aufgabe 2: Installer

* [ ] `ModelInstaller` in `lib/comfy-runtime`, Paket `models`
* [ ] Modell-Dateien aus `ModelDefinition` des Katalogs (`lib/flow`) lesen, nichts duplizieren
* [ ] Zielpfad je Datei aus Zielordner und Datenverzeichnis bestimmen
* [ ] Installiert-Prüfung: alle Dateien vorhanden mit richtiger Größe, ohne laufenden Dienst
* [ ] Halb installiertes Modell zählt als nicht installiert

## Aufgabe 3: Download

* [ ] Dateien von der festgeschriebenen Revision laden, mit Fortschritt, Abbruch und Fortsetzen
* [ ] Teildateien im temporären Bereich des Datenverzeichnisses, nie in den Modellordnern
* [ ] Größe und SHA-256 vor dem Verschieben prüfen, freien Speicher vorab prüfen
* [ ] Mehrere Modelle gleichzeitig, ein Download je Modell, ohne Begrenzung
* [ ] Anzahl der Plätze als Parameter vorsehen, ohne Wert unbegrenzt, Zustand „wartend“ für FP-011 IP-06
* [ ] Dasselbe Modell kann nicht zweimal starten

## Aufgabe 4: Entfernen und Fehler

* [ ] Entfernen eines installierten Modells löscht alle seine Dateien
* [ ] Abfrage, welche Flows des Katalogs das Modell nutzen, für die Rückfrage der Oberfläche bereitstellen
* [ ] Typisierte Fehler: nicht erreichbar, nicht gefunden, gesperrt, Prüfsumme falsch, Speicher voll

## Aufgabe 5: Tests und Doku

* [ ] Tests mit WireMock: Erfolg, Abbruch, Fortsetzen, falsche Prüfsumme, parallele Downloads, Entfernen
* [ ] KDoc und README prüfen

## Abschluss

* [ ] Gradle `build` über einen Agenten mit vollem Pfad ausführen
* [ ] Skill `project-docs`: README, MkDocs, KDoc prüfen, CHANGELOG nur bei sichtbarer Änderung
* [ ] Plan-Datei mit `git rm` entfernen, Feature-Plan und Feature-Status im selben Änderungssatz abhaken
