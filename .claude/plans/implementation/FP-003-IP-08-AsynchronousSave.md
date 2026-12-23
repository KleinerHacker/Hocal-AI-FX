# FP-003 IP-08: Asynchronous Save

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `ui-async`, `ui-tooling`, `ui-styling`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-08 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-03, IP-04 und IP-06 abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Festlegen: `save()` und `save(file)` starten den Schreibvorgang im Hintergrund und kehren sofort zurück
* [ ] Festlegen: Ergebnis (Erfolg oder Fehler) kommt auf dem FX-Thread an, über `runOnFxThread`
* [ ] Festlegen: nur lesbare Eigenschaft `saving`; sie ist `true`, solange ein Speichervorgang läuft
* [ ] Festlegen: eigene Ausnahme für „Speichern läuft bereits“; auch `load`, `reset` und `import` werfen sie während des Speicherns
* [ ] Festlegen: Passwort wird erst nach dem Ende des Hintergrund-Vorgangs gelöscht
* [ ] Festlegen: Speichern ist „ändernd“ nach Skill `ui-async`; Sperre und Ausnahme so bauen, dass IP-10 sie erweitert
* [ ] Festlegen: „Export“ bleibt während des Speicherns nutzbar; „Neu“, „Öffnen“, „Speichern“, „Speichern unter“, „Import“ und „Löschen“ nicht
* [ ] Festlegen: eine neue Schließen-Anfrage des Nutzers wird während des Speicherns zurückgehalten; Annahme, mit dem Nutzer bestätigen
* [ ] Festlegen: das Schließen, das „Ja“ der Abfrage nach dem eigenen Speichern fortsetzt, wird durchgelassen

## Aufgabe 3: ProjectManager

* [ ] Agent `model-explore` starten; bestehende `save`-Aufrufe und Prüfungen des FX-Threads erfassen
* [ ] Eigenschaft `saving` anlegen; nur auf dem FX-Thread änderbar
* [ ] Schreibvorgang in einen Hintergrund-Thread verlegen, der Projekt und Media-Store nur liest
* [ ] Zweiten Speicheraufruf während eines laufenden Vorgangs mit der eigenen Ausnahme abweisen
* [ ] `load`, `reset` und `import` während eines laufenden Vorgangs mit derselben Ausnahme abweisen
* [ ] Nach Ende des Vorgangs `saving` zurücksetzen, Geändert-Flag und gehaltene Datei wie bisher setzen und Ergebnis melden
* [ ] Fehler beim Schreiben melden; Projekt und gehaltene Datei bleiben unverändert

## Aufgabe 4: Statuszeile

* [ ] `ProjectStatusBar` um eine von außen gebundene Eigenschaft für das laufende Speichern erweitern
* [ ] Endlos-Fortschrittsanzeige mit dem Text „Speichern“ zeigen, solange die Eigenschaft wahr ist
* [ ] Hauptfenster bindet die Eigenschaft von `ProjectManager` an die Statuszeile
* [ ] Message-Schlüssel anlegen; Agent `translator` für die Übersetzungen starten; nichts inline übersetzen
* [ ] Demo `ProjectStatusBarDemo` um den Zustand „Speichern läuft“ ergänzen

## Aufgabe 5: Menü, Werkzeugleiste und Ablauf

* [ ] Eine Bindung im ViewModel des Hauptfensters aus `saving` ableiten und für Menü und Werkzeugleiste gemeinsam nutzen
* [ ] „Neu“, „Öffnen“, „Speichern“, „Speichern unter“, „Import“ und „Löschen“ (Menü und Kontextmenü) sind deaktiviert, solange `saving` wahr ist
* [ ] Abfrage nach ungespeicherten Änderungen: „Speichern“ führt die ursprüngliche Aktion erst nach erfolgreichem Ende aus
* [ ] Fehlgeschlagenes Speichern bricht die ursprüngliche Aktion ab und zeigt den bestehenden Fehlerdialog
* [ ] Schließen-Anfrage des Nutzers während des Speicherns zurückhalten und nach dem Ende wieder zulassen
* [ ] „Ja“ beim Schließen wartet auf das Ende des Speicherns und schließt danach, nur bei Erfolg

## Aufgabe 6: Tests

* [ ] Speichern kehrt sofort zurück und `saving` ist während des Vorgangs wahr, danach falsch
* [ ] Zweites Speichern während eines laufenden Vorgangs wirft die Ausnahme und ändert nichts
* [ ] `load`, `reset` und `import` während des Speicherns werfen die Ausnahme
* [ ] Fehlgeschlagenes Speichern lässt Projekt und gehaltene Datei unverändert und meldet den Fehler
* [ ] Statuszeile zeigt Anzeige und Text nur während des Speicherns
* [ ] Alle fünf Einträge sind in Menü und Werkzeugleiste während des Speicherns deaktiviert
* [ ] „Speichern“ der Abfrage führt „Neu“ oder „Öffnen“ erst nach dem Ende aus; ein Fehler bricht sie ab
* [ ] Schließen-Anfrage des Nutzers während des Speicherns wird zurückgehalten
* [ ] „Ja“ beim Schließen schließt erst nach erfolgreichem Speichern; ein Fehler lässt das Fenster offen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit den voll qualifizierten Gradle-Zielen `:lib:hocal-fx-model:build` und `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-08 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-08 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-08 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
