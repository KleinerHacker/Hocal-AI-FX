# FP-007-IP-02: Generierungsdienst

## Voraussetzungen

* IP-01, FP-005 IP-04, FP-006 IP-05

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-component-lifecycle` und `testing` laden
* [ ] Prüfen, dass FP-006 IP-05 ComfyUI mit `--preview-method auto` startet, sonst dort ergänzen
* [ ] Text-Ergebnis der Prompt-Optimierung aus `outputs.<Knoten>.text` der History lesen, Annahme mit einem echten Lauf bestätigen

## Aufgabe 2: Aufträge

* [ ] `GenerationService` und `GenerationJob` in `lib/comfy`, Paket `generation`, ohne JavaFX
* [ ] Zustände: vorbereitend, Dienst startet, wartend mit Position, laufend mit Stufe und Prozent, fertig, fehlgeschlagen, abgebrochen
* [ ] Mehrere Aufträge gleichzeitig, beobachtbare Liste in der Reihenfolge des Sendens, ein aktiver Lauf
* [ ] Warteschlange liegt in der Anwendung, nicht in ComfyUI

## Aufgabe 3: Stufen eines Laufs

* [ ] Stufenfolge bestimmen: Optimierung (Schalter, erstes `text`-Modell), Erstellung, Upscaling (Bild-Flow, Schalter, erstes `upscale`-Modell); abgeschaltete Stufen überspringen
* [ ] `ensureRunning()` aus FP-006 aufrufen
* [ ] Je Stufe Workflow über den Builder bauen und absenden, eigene `prompt_id` je Stufe
* [ ] Ergebnis einer Stufe als Eingabe der nächsten weiterreichen: Text als optimierter Prompt, Bild nach ComfyUI hochladen
* [ ] Ereignisse vor der Rückkehr von `submit` puffern und danach zuordnen

## Aufgabe 4: Fortschritt

* [ ] Prozent des Laufs: jede Stufe gleicher Anteil, in der Stufe Sampler-Schritte und Anteil fertiger Knoten, Cache-Knoten als erledigt
* [ ] Neuestes Vorschaubild je Auftrag bereitstellen, Bündelung übernimmt die Oberfläche
* [ ] Bei verlorenem WebSocket das Ende der Stufe über die History ermitteln

## Aufgabe 5: Ende und Abbruch

* [ ] Nach dem Endereignis der letzten Stufe History lesen und Bild oder Video herunterladen
* [ ] Daten jeder Stufe (Modell, Parameter, optimierter Prompt, Seed) am Auftrag bereitstellen
* [ ] Fehlgeschlagene Stufe im Fehler nennen, gesperrten Knoten aus der Fassade mit Grund und Knotentyp melden
* [ ] Abbruch über `interrupt` der laufenden Stufe, wartende Aufträge aus der Warteschlange der Anwendung entfernen
* [ ] Neustart des Dienstes markiert alle Aufträge als abgebrochen

## Aufgabe 6: Tests und Doku

* [ ] Tests mit Attrappen für `ComfyClient` und `ComfyEventHook`: Ablauf mit einer, zwei und drei Stufen, Warteschlange, Fehler, Abbruch, Verlust
* [ ] Test: gesperrter Knoten ergibt „fehlgeschlagen“ mit Grund, ohne Aufruf am Server
* [ ] KDoc und README prüfen

## Abschluss

* [ ] Gradle `build` über einen Agenten mit vollem Pfad ausführen
* [ ] Skill `project-docs`: README, MkDocs, KDoc prüfen, CHANGELOG nur bei sichtbarer Änderung
* [ ] Plan-Datei mit `git rm` entfernen, Feature-Plan und Feature-Status im selben Änderungssatz abhaken
