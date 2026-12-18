# FP-003 IP-04: Modified Flag And Unsaved Changes Confirmation

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `dialog`, `ui-styling`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-04 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-03 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: ProjectManager

* [ ] `ProjectManager`: nur lesbare Eigenschaft `hasUnsavedChanges` anlegen
* [ ] `markModified()` als internen Einstiegspunkt für mutierende Aufrufe anlegen
* [ ] `load`, `reset`, `save` und `save(file)` setzen die Eigenschaft bei Erfolg auf `false`
* [ ] Eigenschaft startet `false` für ein neues oder frisch geladenes Projekt

## Aufgabe 3: Dialog und Ablauf

* [ ] Agent `dialog-creator` für den Speichern/Verwerfen/Abbrechen-Dialog starten
* [ ] Agent `translator` für die neuen Schlüssel starten; nichts inline übersetzen
* [ ] Ablauf festlegen: „Speichern“ ruft zuerst die Save-Aktion aus IP-03, danach die ursprüngliche Aktion
* [ ] Ablauf festlegen: „Abbrechen“ stoppt die ursprüngliche Aktion vollständig

## Aufgabe 4: Verdrahtung

* [ ] „New“ und „Open“ fragen zuerst den Dialog, wenn `hasUnsavedChanges` wahr ist
* [ ] Schließen-Anfrage des Hauptfensters fragt denselben Dialog und kann das Schließen abbrechen
* [ ] `WindowEvent.consume()` verwenden, um das Schließen bei „Abbrechen“ zu stoppen
* [ ] Ohne ungespeicherte Änderungen läuft jede der drei Aktionen ohne Rückfrage

## Aufgabe 5: Tests

* [ ] Eine Änderung setzt `hasUnsavedChanges`, ein erfolgreiches Speichern löscht es
* [ ] `reset()` und `load()` setzen die Eigenschaft auf `false`
* [ ] „New“/„Open“ fragen nur bei ungespeicherten Änderungen
* [ ] „Speichern“ im Dialog speichert und führt danach die ursprüngliche Aktion aus
* [ ] „Abbrechen“ im Dialog führt die ursprüngliche Aktion nicht aus
* [ ] Schließen-Anfrage mit „Abbrechen“ lässt das Fenster offen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit den voll qualifizierten Gradle-Zielen `:lib:hocal-fx-model:build` und `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-04 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-04 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
