# FP-006 IP-03: Project Manager Thumbnail Access

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `testing` und `project-docs` laden
* [ ] Status von IP-03 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-02 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `model-explore` starten; Aufbau von `ProjectManager` und der Modelle der History erfassen
* [ ] Festlegen: `ProjectManager.thumbnail(entry)` liefert lesbaren Inhalt als Strom, nie einen Pfad
* [ ] Festlegen: beobachtbare Liste der Einträge ohne Thumbnail aus jeder Quelle: geladene Datei, Import, neue Version
* [ ] Festlegen: ein internes Speichern eines Thumbnails für IP-04; setzt das Geändert-Flag nicht
* [ ] Festlegen: alle öffentlichen Aufrufe nur auf dem FX-Thread, geprüft wie bei `reset()`

## Aufgabe 3: Zugriff

* [ ] `ProjectManager.thumbnail(entry)` ergänzen; ohne Thumbnail kommt ein leeres Ergebnis
* [ ] Beobachtbare Liste fehlender Thumbnails ergänzen; sie folgt dem gehaltenen Projekt
* [ ] Speichern eines Thumbnails für einen Eintrag intern ergänzen; der Eintrag verlässt danach die Liste

## Aufgabe 4: Lebensdauer

* [ ] Beim Ersetzen des Projekts die Liste und die Thumbnails mit dem alten Media-Store verwerfen

## Aufgabe 5: Tests

* [ ] Gespeichertes Thumbnail ist lesbar, wird gespeichert und nach dem Laden wieder geliefert
* [ ] Geladene Datei ohne Thumbnails füllt die Liste der fehlenden
* [ ] Import und neue Version tragen ihren Eintrag in die Liste ein
* [ ] Speichern eines Thumbnails nimmt den Eintrag aus der Liste und setzt das Geändert-Flag nicht
* [ ] Ersetzen des Projekts leert die Liste
* [ ] Aufruf abseits des FX-Threads wird abgewiesen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:lib:hocal-fx-model:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-03 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-03 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-03 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
