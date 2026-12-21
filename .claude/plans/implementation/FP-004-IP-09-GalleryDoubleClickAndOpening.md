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
* [ ] Festlegen: das Hauptfenster öffnet das Editor-Fenster; mehrere Fenster sind erlaubt

## Aufgabe 3: Ereignis

* [ ] Doppelklick auf `GalleryItem` als Ereignis der Kachel ergänzen
* [ ] Galerie reicht das Ereignis als Eigenschaft oder Handler nach außen
* [ ] Medientypen ohne Bild lösen nichts aus

## Aufgabe 4: Öffnen

* [ ] `MainWindowViewModel` reagiert auf das Ereignis und erzeugt das Editor-Fenster für das Medium
* [ ] Fenster wird nicht doppelt für denselben Klick geöffnet

## Aufgabe 5: Tests

* [ ] Doppelklick auf ein Bild öffnet das Editor-Fenster mit dessen Namen im Titel
* [ ] Doppelklick auf ein anderes Medium öffnet nichts
* [ ] Zwei Medien öffnen zwei Fenster
* [ ] Einfacher Klick ändert die Auswahl, öffnet aber kein Fenster
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-09 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-09 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-09 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
