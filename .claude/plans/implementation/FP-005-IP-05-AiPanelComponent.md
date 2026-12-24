# FP-005 IP-05: AI Panel Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `component` und `testing` laden
* [ ] Status von IP-05 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-002 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Festlegen: `ImageAiPanel` bleibt ohne Inhalt und ohne Eigenschaften
* [ ] Festlegen: KDoc nennt den späteren Zweck, damit ein späterer Feature Plan ohne Änderung am Fenster auskommt

## Aufgabe 3: Komponente

* [ ] Agent `component-creator` starten; `ImageAiPanel` mit View, ViewModel und FXML anlegen
* [ ] Leeren Container ohne Texte und ohne Platzhalter anlegen
* [ ] Demo `ImageAiPanelDemo` im Quellsatz `demo` anlegen

## Aufgabe 4: Tests

* [ ] Komponente lässt sich anzeigen und bleibt leer
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 5: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-05 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-05 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-05 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
