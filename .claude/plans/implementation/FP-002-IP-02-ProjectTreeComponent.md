# FP-002 IP-02: Project Tree Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `component`, `fx-component-lifecycle`, `icons`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-02 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Erkundung

* [ ] Agent `component-explore` starten; es gibt noch keine Vorlage, das Muster kommt aus den Skills
* [ ] Festlegen: die Komponente erhält `ProjectProperty?` über eine einzige Eigenschaft von außen
* [ ] Festlegen: der Projektknoten selbst ist die Baumwurzel; es gibt keinen Wurzelordner
* [ ] Gewählter Behälter ist der FX-Obertyp aus FP-001 IP-04, Spiegel von `ProjectContainer`
* [ ] Festlegen: ausgewählter Ordner als beschreibbare Eigenschaft der Komponente, Identität des Property-Modells als Schlüssel
* [ ] Festlegen: die Auswahl kann die Projektwurzel sein, nicht nur ein `ProjectFolderProperty`
* [ ] Festlegen, wie Auswahl und Aufgeklappt-Zustand beim Austausch des Modells erhalten bleiben

## Aufgabe 3: Komponente

* [ ] Agent `component-creator` starten; nichts davon inline schreiben
* [ ] `ProjectTree`, `ProjectTreeView` und `ProjectTreeViewModel` im Paket `ui.component` anlegen, je Klasse eine Datei
* [ ] FXML mit `fx:root` und einem Baum-Steuerelement in dasselbe Ressourcenverzeichnis legen
* [ ] Eigenschaften `projectProperty()` und `selectedFolderProperty()` der Komponente anbieten
* [ ] Baum nur aus Ordnern bilden, Medien nicht anzeigen

## Aufgabe 4: Verhalten

* [ ] Wurzelbeschriftung: Projektname, sonst I18N-Text
* [ ] Hinzufügen, Entfernen, Umbenennen und Austausch von Ordnern im Modell im Baum nachführen
* [ ] Auswahl und Aufgeklappt-Zustand über Objektidentität des Property-Modells halten
* [ ] Auswahl eines Knotens schreibt den ausgewählten Ordner; Setzen von außen wählt den Knoten
* [ ] Austausch des gebundenen Projekts gibt die alte Bindung frei, baut die neue auf und wählt die Projektwurzel
* [ ] Registrierung am langlebigen Modell an `showingBinding()` binden, `onShow()` und `onHide()` symmetrisch

## Aufgabe 5: Icon und Texte

* [ ] Agent `icon-creator` starten: Icon `folder@32.png`, Dark-Variante nur bei Kontrastbedarf
* [ ] Icon über `git add` aufnehmen und in `HocalIcons` registrieren
* [ ] I18N-Schlüssel der Wurzelbeschriftung im Basispaket anlegen
* [ ] Agent `translator` für die neuen Schlüssel starten; nichts inline übersetzen

## Aufgabe 6: Tests

* [ ] Testpakete spiegeln die Produktionspakete; Test an dem echten Baum-Steuerelement
* [ ] Modell → Oberfläche: Wert über Property-Modell schreiben, am POJO schreiben mit `refresh()`
* [ ] Oberfläche → Modell: Auswahl eines Knotens steht in der ausgewählten Eigenschaft
* [ ] Auswahl des Wurzelknotens meldet die Projektwurzel, nicht einen Ordner
* [ ] Ordner hinzufügen, entfernen, umbenennen und austauschen in beide Richtungen
* [ ] Austausch des gebundenen Projekts: neuer Baum, altes Projekt bleibt unberührt
* [ ] Lebenszyklus: unsichtbar, aus der Szene entfernt, Fenster verborgen; erneutes Zeigen stellt die Registrierung her
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `component` an den Stand anpassen: `VirtualFolder` und `folderProperty()` durch `ProjectProperty` und `ProjectFolderProperty` ersetzen
* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-02 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-02 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-02 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
