# FP-003 IP-03: Open Save And Save As Wiring

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `window`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-03 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-02 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] `FileChooser`-Filter für `.hai` einmal zentral anlegen, von Open und Save As genutzt
* [ ] Ablauf „Open“ festlegen: Datei wählen, `requiresPassword` prüfen, bei Bedarf Dialog, dann `load`
* [ ] Ablauf „Save As“ festlegen: Datei wählen, Passwort-Wahl-Dialog, dann `save(file, password)`
* [ ] Fehlerfall festlegen: jeder gescheiterte Aufruf zeigt den Fehler-Alert aus IP-02

## Aufgabe 3: MainWindowViewModel

* [ ] Aktionen `open()`, `save()`, `saveAs()` im `MainWindowViewModel` anlegen
* [ ] Menü- und Toolbar-Einträge „Open“, „Save“, „Save As“ aktivieren und verdrahten
* [ ] „Save“ ohne gehaltene Datei ruft dieselbe Aktion wie „Save As“ auf
* [ ] Titel folgt weiter der gehaltenen Datei, wie in FP-002 angelegt

## Aufgabe 4: Tests

* [ ] „Open“ einer gültigen unverschlüsselten Datei ersetzt das gezeigte Projekt
* [ ] „Open“ einer verschlüsselten Datei fragt zuerst nach dem Passwort
* [ ] „Open“ einer ungültigen Datei zeigt den Fehler-Alert, Projekt bleibt unverändert
* [ ] „Save“ ohne gehaltene Datei verhält sich wie „Save As“
* [ ] „Save As“ mit gewähltem Passwort schreibt eine verschlüsselte Datei
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 5: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-03 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-03 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
