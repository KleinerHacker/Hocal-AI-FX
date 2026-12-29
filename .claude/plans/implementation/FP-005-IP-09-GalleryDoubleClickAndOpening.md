# FP-005 IP-09: Gallery Double Click And Opening

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `component`, `dialog`, `window`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-09 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-08 und FP-003 mit echtem Bild, Galerie-Auswahl, Dialogen und Abfrage nach ungespeicherten Änderungen abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; `Gallery`, `GalleryItem` und Auswahl aus FP-003 untersuchen
* [ ] Festlegen: Galerie meldet ein Aktivierungsereignis mit dem Medium; sie öffnet selbst kein Fenster
* [ ] Festlegen: nur Medien mit Bild-Erweiterung lösen aus, nach derselben Entscheidung wie der Vorschau-Provider
* [ ] Festlegen: das Hauptfenster öffnet das Editor-Fenster und führt die offenen Fenster je Medium in einer Registrierung
* [ ] Festlegen: ein bereits offenes Medium öffnet kein zweites Fenster; sein Fenster wird wiederhergestellt, nach vorn geholt und fokussiert
* [ ] Festlegen: ein Eintrag verlässt die Registrierung, wenn sein Fenster schließt
* [ ] Festlegen: „Neu“, „Öffnen“ und das Schließen des Hauptfensters warnen zuerst, solange Editor-Fenster offen sind; der Nutzer wählt Ja oder Nein
* [ ] Festlegen: die Warnung kommt vor der Abfrage nach ungespeicherten Änderungen; Abbrechen in einer von beiden stoppt die Aktion
* [ ] Festlegen: ein Dialog dient allen drei Aktionen; beim Beenden fragt er „Wirklich beenden?“ und schließt bei „Ja“ alle Editor-Fenster mit
* [ ] Festlegen: nach Fortfahren schließen sich alle Editor-Fenster, sobald das Projekt ersetzt ist; ein fehlgeschlagenes „Öffnen“ lässt sie offen

## Aufgabe 3: Ereignis

* [ ] Doppelklick auf `GalleryItem` als Ereignis der Kachel ergänzen
* [ ] Galerie reicht das Ereignis als Eigenschaft oder Handler nach außen
* [ ] Medientypen ohne Bild lösen nichts aus

## Aufgabe 4: Öffnen

* [ ] `MainWindowViewModel` reagiert auf das Ereignis und erzeugt das Editor-Fenster für das Medium
* [ ] Fenster wird nicht doppelt für denselben Klick geöffnet
* [ ] Editor-Fenster vor dem Anzeigen mit `centerOver` platzieren; eine gemerkte Position hat Vorrang

## Aufgabe 5: Registrierung

* [ ] Registrierung der offenen Editor-Fenster je Medium anlegen; Fenster trägt sich beim Öffnen ein und beim Schließen aus
* [ ] Zweiter Doppelklick auf ein offenes Medium stellt dessen Fenster wieder her, holt es nach vorn und fokussiert es
* [ ] Kein zweites Fenster für dasselbe Medium erzeugen
* [ ] Verlässt ein Medium das Projekt, schließt sein Editor-Fenster augenblicklich und ohne Rückfrage

## Aufgabe 6: Warnung und Schließen

* [ ] Agent `dialog-explore` und `dialog-creator` starten; Warndialog mit Ja und Nein nach Skill `dialog` anlegen
* [ ] Texte in die Bundles aufnehmen; Übersetzungen über den Agenten `translator` erzeugen
* [ ] „Neu“, „Öffnen“ und das Schließen des Hauptfensters warnen nur bei offenen Editor-Fenstern, vor der Abfrage nach ungespeicherten Änderungen
* [ ] Registrierung schließt nach „Ja“ alle Editor-Fenster, sobald das Projekt ersetzt ist; Schließen schreibt den Fensterstatus wie sonst
* [ ] Beim Beenden schließen sich nach beiden Zustimmungen alle Editor-Fenster zusammen mit dem Hauptfenster
* [ ] Rückfragen zum Löschen und Ersetzen nennen zusätzlich, dass betroffene Medien gerade geöffnet sind

## Aufgabe 7: Tests

* [ ] Doppelklick auf ein Bild öffnet das Editor-Fenster mit dessen Namen, auf andere Medien nichts
* [ ] Zwei verschiedene Medien öffnen zwei Fenster
* [ ] Dasselbe Medium zweimal geöffnet ergibt ein Fenster, das nach vorn kommt
* [ ] Minimiertes Fenster wird beim zweiten Doppelklick wiederhergestellt
* [ ] Nach dem Schließen lässt sich das Medium wieder öffnen
* [ ] Warnung nur bei offenen Editor-Fenstern; Fortfahren schließt alle; Abbrechen und ein fehlgeschlagenes „Öffnen“ lassen sie offen
* [ ] Beenden mit offenen Editor-Fenstern warnt; „Nein“ lässt alles offen, „Ja“ schließt Editor-Fenster und Hauptfenster
* [ ] Einfacher Klick ändert die Auswahl, öffnet aber kein Fenster
* [ ] Löschen und Ersetzen nennen offene Medien; „Ja“ schließt deren Editor-Fenster, „Nein“ lässt sie offen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 8: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] MkDocs: gemerkten Zustand des Editorfensters und den Eintrag `imageEditorWindow` beschreiben
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-09 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-09 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-09 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
