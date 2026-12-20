# FP-002 IP-05: Status Bar Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `component`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-05 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Erkundung

* [ ] Agent `component-explore` starten; Muster der Komponenten aus IP-02 verwenden, falls vorhanden
* [ ] Festlegen: die Komponente erhält zwei Zahlen-Eigenschaften von außen und kennt kein Projektmodell
* [ ] Klassenname `ProjectStatusBar` festlegen, da ControlsFX eine Klasse `StatusBar` besitzt

## Aufgabe 3: Komponente

* [ ] Agent `component-creator` starten; nichts davon inline schreiben
* [ ] `ProjectStatusBar`, `ProjectStatusBarView` und `ProjectStatusBarViewModel` im Paket `ui.component` anlegen
* [ ] FXML mit `fx:root` in dasselbe Ressourcenverzeichnis legen
* [ ] Eigenschaften `totalCountProperty()` und `folderCountProperty()` anbieten
* [ ] Links die Anzahl aller Medien, rechts die Anzahl der Medien im Ordner anzeigen
* [ ] Beide Texte bleiben beim Ändern der Fenstergröße an ihrer Seite

## Aufgabe 4: Texte

* [ ] I18N-Schlüssel mit Platzhaltern für beide Anzeigen im Basispaket anlegen
* [ ] Agent `translator` für die neuen Schlüssel starten; nichts inline übersetzen

## Aufgabe 5: Tests

* [ ] Testpakete spiegeln die Produktionspakete; Test an den echten Beschriftungen
* [ ] Geänderte Zahl-Eigenschaft ändert die jeweilige Beschriftung sofort
* [ ] Anfangswerte, null und große Zahlen werden korrekt angezeigt
* [ ] Beide Sprachen zeigen die Platzhalter korrekt gefüllt
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch
* [ ] Demo `ProjectStatusBarDemo` im Source Set `demo` anlegen, Start mit `runDemo -Pdemo=ProjectStatusBar`; Abschnitt Demo des Skills `component`

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-05 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-05 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-05 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
