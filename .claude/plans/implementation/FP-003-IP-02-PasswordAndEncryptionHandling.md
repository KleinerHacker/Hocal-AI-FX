# FP-003 IP-02: Password And Encryption Handling

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `dialog`, `ui-styling`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-02 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Erkundung und Festlegungen

* [ ] Agent `dialog-explore` starten; `app/ui` enthält noch keine Dialog-Vorlage
* [ ] Festlegen: Passwort-Eingabe-Dialog, Passwort-Wahl-Dialog und Fehler-Alert als erste Dialoge
* [ ] Festlegen: `load` prüft den Header zuerst, fragt nur bei Bedarf nach einem Passwort
* [ ] Rückgabewert des Header-Checks festlegen: braucht Passwort ja/nein, ohne es zu verlangen

## Aufgabe 3: ProjectManager

* [ ] `ProjectManager.load(file, password: CharArray? = null)` anlegen; nutzt FP-001s Passwort-Pfad
* [ ] `requiresPassword(file): Boolean` anlegen; nutzt `readHeader(Path)` aus FP-001
* [ ] `ProjectManager.save`/`save(file)` um optionalen `password: CharArray?`-Parameter erweitern
* [ ] Übergebenes Passwort nach Gebrauch überschreiben, nie als `String` weiterreichen

## Aufgabe 4: Dialoge

* [ ] Agent `dialog-creator` für den Passwort-Eingabe-Dialog starten; nichts davon inline schreiben
* [ ] Agent `dialog-creator` für den Passwort-Wahl-Dialog starten
* [ ] Agent `dialog-creator` für den Fehler-Alert starten; wiederverwendbar für spätere Fehler
* [ ] Agent `icon-creator` für ein Schloss-Icon starten, falls die Dialoge eines brauchen
* [ ] Agent `translator` für alle neuen Schlüssel starten; nichts inline übersetzen

## Aufgabe 5: Tests

* [ ] Rundlauf mit Passwort; falsches Passwort ändert das gehaltene Projekt nicht
* [ ] `requiresPassword` erkennt beide Fälle, ohne ein Passwort zu verlangen
* [ ] Passwort-Eingabe-Dialog liefert das eingegebene Passwort als `CharArray`
* [ ] Passwort-Wahl-Dialog liefert `null` oder ein gewähltes Passwort
* [ ] Fehler-Alert zeigt die übergebene Meldung
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `dialog` um die entstandene Vorlage ergänzen
* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit den voll qualifizierten Gradle-Zielen `:lib:hocal-fx-model:build` und `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-02 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-02 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
