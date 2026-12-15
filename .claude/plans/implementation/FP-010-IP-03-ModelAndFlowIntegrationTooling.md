# FP-010-IP-03: Werkzeuge zur Modell- und Flow-Integration

## Voraussetzungen

* FP-003 IP-01, FP-003 IP-03
* FP-007 IP-01 (Abschnitt `workflow` der Modell-Datei)

## Aufgabe 1: Skill `ai-model`

* [ ] Skill `project-docs` laden, vorhandene Skills als Vorlage für Aufbau ansehen
* [ ] `.claude/skills/ai-model/SKILL.md` anlegen, Auslöser: Änderung unter `catalog` in den Ressourcen von `lib/flow`
* [ ] Format nur per Verweis auf KDoc, Schemas und Docs-Seite aus FP-003 IP-01 beschreiben, keine Regel doppelt
* [ ] Regeln für Ids und Dateinamen festhalten
* [ ] Liste der Angaben, die von Hand geprüft werden müssen: URL, Revision, Prüfsumme, Lizenz, Login

## Aufgabe 2: Ablauf neues Modell

* [ ] Schritte festlegen: Quelle und Lizenz prüfen, gesperrte Modelle mit Login ablehnen und den Benutzer fragen
* [ ] Repository, festgeschriebene Revision und Dateien mit Zielordner bestimmen
* [ ] Größe und SHA-256 aus der echten Datei ermitteln, sonst beim Benutzer erfragen
* [ ] Modell-Datei mit Typ `image` oder `video` anlegen, Eintrag in `catalog/index.yml`
* [ ] Workflow als unveränderten ComfyUI-API-Export ablegen, nichts aus Beispielen kopieren
* [ ] Abschnitt `workflow` der Modell-Datei ergänzen: Eingabe-Ziele, Datei-Ids des Modells, Parameter mit `mode`
* [ ] Workflow auf gesperrte Knotentypen prüfen, etwa `GemmaAPITextEncode`, solche Workflows nicht aufnehmen
* [ ] Katalog-Test ausführen, README-Lizenzvermerk ergänzen

## Aufgabe 3: Ablauf neuer Flow

* [ ] Flow-Datei mit Wurzelschlüssel `image-flow` oder `video-flow` anlegen
* [ ] Pflichtstufe und optionale Stufen mit Modellen passenden Typs belegen
* [ ] Prüfen, dass jedes genannte Modell im Katalog existiert und seine Dateien dem Benutzer bekannt sind
* [ ] Eintrag in `catalog/index.yml`, Reihenfolge beachten: der erste Flow eines Typs wird genutzt
* [ ] Katalog-Test ausführen

## Aufgabe 4: Agent `ai-model-integrator`

* [ ] `.claude/agents/ai-model-integrator.md` anlegen, Skill `ai-model` als Pflichtlektüre
* [ ] Eingabe: Modell oder Flow, Quelle, Ziel; fehlende Angaben beim Benutzer erfragen
* [ ] Keine URL, Revision, Prüfsumme oder Knoten-Bindung erfinden
* [ ] Änderungen nur an Ressourcen und Tests von `lib/flow` sowie Dokumentation
* [ ] Bericht: was geprüft ist, was ungeprüft bleibt, Ergebnis des Katalog-Tests
* [ ] Der Agent startet selbst keine weiteren Agenten

## Aufgabe 5: Befehle

* [ ] `.claude/commands/add-model.md` anlegen: Argument Modellname, lädt den Skill, startet den Agenten
* [ ] `.claude/commands/add-flow.md` anlegen: Argumente Flow-Typ und Flow-Name, gleicher Ablauf
* [ ] Fehlende Argumente beim Benutzer erfragen, Konsole auf Deutsch

## Aufgabe 6: Einbindung und Erprobung

* [ ] Skill in der Liste in `.claude/CLAUDE.md` mit Auslöser eintragen
* [ ] Ablauf an einem Testmodell und einem Testflow durchspielen, Ergebnis danach verwerfen
* [ ] Katalog-Test muss bei beiden Abläufen grün sein

## Abschluss

* [ ] Gradle `build` über einen Agenten mit vollem Pfad ausführen
* [ ] Skill `project-docs`: README, MkDocs, KDoc prüfen, CHANGELOG nur bei sichtbarer Änderung
* [ ] Plan-Datei mit `git rm` entfernen, Feature-Plan und Feature-Status im selben Änderungssatz abhaken
