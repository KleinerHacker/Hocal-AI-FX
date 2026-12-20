# FP-002 IP-04: Gallery Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `component`, `fx-component-lifecycle`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-04 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-03 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Erkundung

* [ ] Agent `component-explore` starten; Muster der Komponenten aus IP-02 und IP-03 verwenden
* [ ] Festlegen: die Komponente erhält den gewählten Behälter über eine einzige Eigenschaft von außen
* [ ] Behälter ist `ProjectContainerProperty`; er deckt Ordner und Projektwurzel ab
* [ ] Kachel-Steuerelement festlegen; Dokumentation von ControlsFX unter `https://controlsfx.github.io/` verwenden
* [ ] Festlegen, wie die Kachel die Vorschau-Komponente je Medium hält und beim Austausch wiederverwendet

## Aufgabe 3: Komponente

* [ ] Agent `component-creator` starten; nichts davon inline schreiben
* [ ] `Gallery`, `GalleryView` und `GalleryViewModel` im Paket `ui.component` anlegen, je Klasse eine Datei
* [ ] FXML mit `fx:root` in dasselbe Ressourcenverzeichnis legen
* [ ] Eigenschaft `folderProperty()` anbieten
* [ ] Eine Kachel je Medium des Behälters: `MediaPreview` und Name; Medien von Unterordnern nicht anzeigen

## Aufgabe 4: Verhalten

* [ ] Hinzufügen, Entfernen, Umbenennen und Austausch von Medien im Modell in den Kacheln nachführen
* [ ] Austausch des gebundenen Behälters gibt die alte Bindung frei und baut die neue auf
* [ ] Behälter ohne Medien oder ohne Behälter zeigt einen kurzen Hinweistext
* [ ] Auswahl oder Aktion auf einer Kachel gibt es noch nicht
* [ ] Registrierung am langlebigen Modell an `showingBinding()` binden, `onShow()` und `onHide()` symmetrisch

## Aufgabe 5: Texte

* [ ] I18N-Schlüssel des Hinweistexts im Basispaket anlegen
* [ ] Agent `translator` für die neuen Schlüssel starten; nichts inline übersetzen

## Aufgabe 6: Tests

* [ ] Testpakete spiegeln die Produktionspakete; Test am echten Kachel-Steuerelement
* [ ] Modell → Oberfläche: Medium über Property-Modell schreiben, am POJO schreiben mit `refresh()`
* [ ] Medium hinzufügen, entfernen, umbenennen und austauschen; die übrigen Kacheln bleiben unberührt
* [ ] Austausch des gebundenen Behälters zeigt dessen Medien; der alte Behälter bleibt unberührt
* [ ] Gebundene Projektwurzel zeigt die Medien direkt im Projekt
* [ ] Medien von Unterordnern erscheinen nicht; leerer Behälter zeigt den Hinweistext
* [ ] Kachel zeigt die Vorschau passend zum Medientyp
* [ ] Lebenszyklus: unsichtbar, aus der Szene entfernt, Fenster verborgen; erneutes Zeigen stellt die Registrierung her
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch
* [ ] Demo `GalleryDemo` im Source Set `demo` anlegen, Start mit `runDemo -Pdemo=Gallery`; Abschnitt Demo des Skills `component`

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-04 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-04 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-04 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
