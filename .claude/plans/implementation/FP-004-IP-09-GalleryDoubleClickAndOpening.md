# FP-004 IP-09: Gallery Double Click And Opening

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `component`, `window`, `testing` und `project-docs` laden
* [ ] Status von IP-09 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-08 und FP-003 mit echtem Bild und Galerie-Auswahl abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; `Gallery`, `GalleryItem` und Auswahl aus FP-003 untersuchen
* [ ] Festlegen: Galerie meldet ein Aktivierungsereignis mit dem Medium; sie öffnet selbst kein Fenster
* [ ] Festlegen: nur Medien mit Bild-Erweiterung lösen aus, nach derselben Entscheidung wie der Vorschau-Provider
* [ ] Festlegen: das Hauptfenster öffnet das Editor-Fenster und führt die offenen Fenster je Medium in einer Registrierung
* [ ] Festlegen: ein bereits offenes Medium öffnet kein zweites Fenster; sein Fenster wird wiederhergestellt, nach vorn geholt und fokussiert
* [ ] Festlegen: ein Eintrag verlässt die Registrierung, wenn sein Fenster schließt
* [ ] Vor Beginn klären: Verhalten offener Editor-Fenster, wenn „Neu“ oder „Öffnen“ das Projekt ersetzt

## Aufgabe 3: Ereignis

* [ ] Doppelklick auf `GalleryItem` als Ereignis der Kachel ergänzen
* [ ] Galerie reicht das Ereignis als Eigenschaft oder Handler nach außen
* [ ] Medientypen ohne Bild lösen nichts aus

## Aufgabe 4: Öffnen

* [ ] `MainWindowViewModel` reagiert auf das Ereignis und erzeugt das Editor-Fenster für das Medium
* [ ] Fenster wird nicht doppelt für denselben Klick geöffnet

## Aufgabe 5: Registrierung

* [ ] Registrierung der offenen Editor-Fenster je Medium anlegen; Fenster trägt sich beim Öffnen ein und beim Schließen aus
* [ ] Zweiter Doppelklick auf ein offenes Medium stellt das Fenster aus dem Minimierten wieder her, holt es nach vorn und fokussiert es
* [ ] Kein zweites Fenster für dasselbe Medium erzeugen

## Aufgabe 6: Tests

* [ ] Doppelklick auf ein Bild öffnet das Editor-Fenster mit dessen Namen im Titel
* [ ] Doppelklick auf ein anderes Medium öffnet nichts
* [ ] Zwei verschiedene Medien öffnen zwei Fenster
* [ ] Dasselbe Medium zweimal geöffnet ergibt ein Fenster, das nach vorn kommt
* [ ] Minimiertes Fenster wird beim zweiten Doppelklick wiederhergestellt
* [ ] Nach dem Schließen lässt sich das Medium wieder öffnen
* [ ] Einfacher Klick ändert die Auswahl, öffnet aber kein Fenster
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-09 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-09 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-09 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
