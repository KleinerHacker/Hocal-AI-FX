# FP-003 IP-05: Real Image In Gallery And Preview

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `component`, `fx-component-lifecycle`, `testing` und `project-docs` laden
* [ ] Status von IP-05 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; bestehenden Bild-Provider der Medien-Vorschau aus FP-002 untersuchen
* [ ] Festlegen: Provider liest über `ProjectManager.resolveContent`, nie über einen Pfad
* [ ] Festlegen: Dekodierfehler fällt auf das bestehende Icon „Inhalt nicht darstellbar“ zurück
* [ ] Festlegen: kein Zwischenspeichern des dekodierten Bildes in dieser Umsetzung

## Aufgabe 3: Bild-Provider

* [ ] Bestehenden Bild-Provider so ändern, dass er `resolveContent` statt nur das Icon nutzt
* [ ] `ImageIO.read(InputStream)` auf den gelieferten Inhalt anwenden
* [ ] Bei `null`-Ergebnis oder Fehler das bestehende Fallback-Icon zeigen
* [ ] Jeder andere Medientyp bleibt beim bisherigen Icon

## Aufgabe 4: Tests

* [ ] Ein geladenes Bild-Medium zeigt das echte Bild in Kachel und Vorschau
* [ ] Ein importiertes Bild-Medium zeigt ebenfalls das echte Bild
* [ ] Nicht dekodierbarer Inhalt zeigt das Fallback-Icon statt eines Fehlers
* [ ] Jeder andere Medientyp bleibt unverändert beim bisherigen Icon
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
