# FP-005 IP-10: Window Status Extension

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `window`, `testing` und `project-docs` laden
* [ ] Status von IP-10 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-08 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Bestehende `StatusStore` und `MainWindowStatus` untersuchen
* [ ] Festlegen: ein Status je Fenstertyp; der Editor liegt unter `imageEditorWindow` in `status.yaml`
* [ ] Festlegen: gespeichert werden Bounds, maximiert, drei Teiler, gewählte Tabs, Zoom und offene Akkordeon-Gruppen
* [ ] Festlegen: Status wird beim Schließen jedes Fensters geschrieben; das zuletzt geschlossene gewinnt
* [ ] Festlegen: Verhalten bei fehlenden oder kaputten Schlüsseln wie beim Hauptfenster

## Aufgabe 3: Status

* [ ] `ImageEditorWindowStatus` mit Standardwerten, Lesen und Schreiben analog `MainWindowStatus` anlegen
* [ ] `StatusStore` für mehrere Fenstertypen erweitern; `status.schema.json` um `imageEditorWindow` ergänzen
* [ ] Einträge anderer Fenster beim Schreiben aus der gelesenen Datei übernehmen

## Aufgabe 4: Fenster

* [ ] Fenster liest den Status beim Öffnen und setzt Bounds, Teiler, Tabs, Zoom und Gruppen
* [ ] Fenster schreibt den Status beim Schließen
* [ ] Wiederherstellung begrenzt Werte auf sinnvolle Bereiche, auch Zoom auf 0,5 bis 2,0

## Aufgabe 5: Tests

* [ ] Lesen und Schreiben ergibt denselben Status
* [ ] Fehlende und kaputte Werte ergeben Standardwerte und einen Log-Eintrag
* [ ] Schlüssel des Hauptfensters bleiben unverändert
* [ ] Zwei Fenster geschlossen nacheinander: der Status des zweiten gewinnt
* [ ] Neues Fenster öffnet mit dem gespeicherten Zustand
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-10 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-10 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-10 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
