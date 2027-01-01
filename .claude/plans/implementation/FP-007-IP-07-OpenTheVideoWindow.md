# FP-007 IP-07: Open The Video Window

## Aufgabe 1: Vorbereitung

* [ ] Skills `features`, `window`, `component`, `ui-architecture`, `ui-styling`, `translation` laden
* [ ] Skills `testing` und `project-docs` laden
* [ ] Prüfen, dass IP-06 abgeschlossen ist
* [ ] Status von IP-07 in der Statusdatei auf `IN_PROGRESS` setzen

## Aufgabe 2: Öffnen

* [ ] Doppelklick auf Videokacheln löst `onActivate` aus
* [ ] `EditorWindows` verwaltet Bild- und Videofenster gemeinsam, eines je Medium
* [ ] Art des Fensters folgt der aktuellen Version des Mediums
* [ ] Ohne FFmpeg erscheint eine Meldung statt eines Fensters
* [ ] Englische Schlüssel anlegen, Deutsch ausschließlich per `translator`-Agent

## Aufgabe 3: Verhalten offener Fenster

* [ ] Entferntes oder ersetztes Medium schließt sein Fenster, verschobenes behält es
* [ ] „Neu“, „Öffnen“ und Beenden fragen auch bei offenen Videofenstern
* [ ] Fragen beim Löschen und Ersetzen nennen offene Videofenster
* [ ] Geschlossene Fenster beenden Wiedergabe, Prozesse und Server

## Aufgabe 4: Tests

* [ ] Doppelklick öffnet das Fenster, zweiter Doppelklick holt es nach vorn
* [ ] Löschen, Verschieben, Projektwechsel und Beenden bei offenem Videofenster
* [ ] Bild- und Videofenster gleichzeitig
* [ ] Fehlendes FFmpeg zeigt die Meldung
* [ ] Andere Medienarten öffnen weiterhin nichts

## Aufgabe 5: Dokumentation und Build

* [ ] Neue MkDocs-Seite zum Videofenster, Navigation und `main-window.md` ergänzen
* [ ] README, KDoc, CHANGELOG ergänzen
* [ ] Build über einen Agenten mit `:app:hocal-ui:build`
* [ ] Nutzer bitten, Import, Vorschau und Wiedergabe auf seinem System auszuprobieren

## Aufgabe 6: Abschluss des Plans

* [ ] Statusdatei: IP-07 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-07 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen

## Aufgabe 7: Feature Completion

* [ ] Feature Plan nach `.claude/commands/feature-plan.md` auf das Gebaute verdichten, ohne Plan-IDs
* [ ] Statusdatei, Übersichtsdatei und restliche Plandateien des Features entfernen
* [ ] Feature Plan per `git mv` nach `.claude/skills/features/` verschieben
* [ ] Index in `.claude/skills/features/SKILL.md` ergänzen
* [ ] Verweise auf alten Pfad ersetzen, Verweise auf `IP-` im Repository entfernen
* [ ] Commit und Push auf den Branch des Features
