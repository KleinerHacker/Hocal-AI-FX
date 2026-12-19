# FP-001 IP-04: FX Property Models

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `testing` und `project-docs` laden
* [ ] Status von IP-04 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-02 abgeschlossen ist und alle POJOs vorliegen
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Erkundung

* [ ] Agent `model-explore` starten: Muster für POJO und Property-Modell sammeln
* [ ] Ergebnis auswerten; `lib/fx-model` enthält noch keine Referenzpakete, das Muster kommt dann aus dem Skill
* [ ] Festlegen: `ProjectPartProperty<Pojo>` wird angelegt und erweitert `SimpleObjectProperty<Pojo?>`
* [ ] Festlegen: `ProjectProperty` ist die Wurzel und erweitert `SimpleObjectProperty<Project?>` mit Startobjekt

## Aufgabe 3: Infrastruktur

* [ ] Paket `org.pcsoft.app.hocal.fx.model.internal` anlegen; es bleibt im Modul
* [ ] `BeanFields` anlegen mit `string`, `integer`, `boolean`, `list`, `model`, `reference`
* [ ] `BeanFields` verbindet Felder über die Adapter-Builder von `javafx.beans.property.adapter` und `get<Name>()`/`set<Name>()`
* [ ] Änderungen über `InvalidationListener` an die Elterneigenschaft bis zur Wurzel melden
* [ ] `refresh()` liest alle Felder neu und meldet einmal am Modell selbst
* [ ] `ProjectPartProperty` mit offenem `refresh()` anlegen
* [ ] Listen von POJOs mit eigenem Modell: Elementmodelle je Eintrag halten, Änderung, Hinzufügen, Entfernen und Austausch propagieren
* [ ] Die Regel für Listen verschachtelter Modelle im Skill `fx-model` ergänzen

## Aufgabe 4: Property-Modelle

* [ ] Pakete `org.pcsoft.app.hocal.fx.model.project` und `org.pcsoft.app.hocal.fx.model.project.history` anlegen
* [ ] Agent `model-creator` für die Modelle starten; nichts davon inline schreiben
* [ ] `ProjectInfoProperty`: `name` als `string`, `created` und `modified` als `reference`
* [ ] `ProjectFolderProperty`: `id` als `reference`, `name` als `string`, `folders` und `media` als Modelllisten
* [ ] `ProjectMediaProperty`: `id` als `reference`, `name` als `string`, `history` als Modellliste
* [ ] `HistoryEntryProperty` im Paket `project.history`: `id`, `created`, `change` als `reference`, `extension` als `string`
* [ ] `ProjectProperty`: `info` als `model`, `folders` und `media` als Modelllisten; keine `root`-Eigenschaft
* [ ] Gemeinsamen FX-Obertyp über `ProjectProperty` und `ProjectFolderProperty` anlegen, Spiegel von `ProjectContainer`
* [ ] Obertyp bietet `foldersProperty()` und `mediaProperty()`; Baum und Galerie binden ihn
* [ ] Jedes Modell erhält `val <feld>Property`, `var <feld>` und `refresh()` mit genau `fields.refresh()`

## Aufgabe 5: Moduldeskriptor

* [ ] Pakete `project` und `project.history` in `module-info.java` von `lib/fx-model` exportieren
* [ ] Paket `internal` nicht exportieren
* [ ] Öffentliche Modelle zeigen keine Mitglieder von `internal`-Typen
* [ ] Prüfen, dass `app/ui` die Modelle über das Modul sieht

## Aufgabe 6: Tests

* [ ] Testpakete spiegeln die Produktionspakete
* [ ] Je Modell und Feld: Wert aus dem POJO lesen
* [ ] Je Modell und Feld: Schreiben über die Eigenschaft und über ein Binding erreicht das POJO
* [ ] Änderung feuert an allen Objekteigenschaften bis zur Wurzel
* [ ] Änderung am POJO mit anschließendem `refresh()` ist über die Eigenschaften sichtbar
* [ ] Austausch des umschlossenen Objekts aktualisiert alle Felder und feuert bis zur Wurzel
* [ ] Austausch gegen ein Objekt mit gleichen Werten hält die Felder still
* [ ] Verschachtelter Baum wird über die Wurzel getestet: Ordner in Ordner, Medium, Verlaufseintrag
* [ ] Listen: Hinzufügen, Entfernen und Austausch von Einträgen in beide Richtungen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `fx-model` an den neuen Stand anpassen: Hinweis „existiert noch nicht“ entfernen
* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-04 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-04 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-04 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
