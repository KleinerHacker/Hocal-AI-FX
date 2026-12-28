# FP-005 IP-01: Side Tab Bar Component

## Aufgabe 1: Vorbereitung

* [x] Skills `ui-styling`, `ui-tooling`, `component`, `icons`, `testing` und `project-docs` laden
* [x] Status von IP-01 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [x] Prüfen, dass FP-002 abgeschlossen ist
* [x] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [x] Agent `component-explore` starten; bestehende Komponenten aus FP-002 als Vorlage untersuchen
* [x] Festlegen: Komponente `SideTabBar` hat Seite (links, rechts, unten), Tab-Liste und gewählten Tab als Eigenschaften
* [x] Festlegen: genau ein Tab ist immer gewählt; ein Abwählen ist nicht möglich
* [x] Festlegen: ein Tab besteht aus Kennung, Icon-Name und Tooltip-Schlüssel; der Inhalt gehört nicht zur Leiste

## Aufgabe 3: Komponente

* [x] Agent `component-creator` starten; `SideTabBar`, View, ViewModel und FXML anlegen
* [x] Icon-Schaltflächen in einer `ToggleGroup` anordnen, die ein Abwählen verhindert
* [x] Leiste vertikal anordnen; Icons für die Seite links, rechts und unten passend ausrichten
* [x] Tooltip pro Tab aus dem Message-Bundle befüllen
* [x] Gewählten Tab als Eigenschaft nach außen melden und von außen setzbar machen
* [x] Nicht vorhandenen oder leeren Tab-Satz abfangen; die Leiste bleibt dann leer

## Aufgabe 4: Icons und Texte

* [x] Agent `icon-creator` starten; Icons für Werkzeuge, Filter, AI und History zeichnen
* [x] Icons über `HocalIcons` registrieren
* [x] Message-Schlüssel der Tooltips anlegen; Agent `translator` für die Übersetzungen starten

## Aufgabe 5: Demo

* [x] Demo `SideTabBarDemo` im Quellsatz `demo` anlegen, je eine Leiste pro Seite

## Aufgabe 6: Tests

* [x] Genau ein Tab ist nach dem Aufbau gewählt
* [x] Ein Klick auf den gewählten Tab lässt die Wahl bestehen
* [x] Ein Wechsel meldet den neuen Tab nach außen
* [x] Von außen gesetzter Tab wird angezeigt
* [x] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [x] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [x] Abweichungen vom Plan im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-01 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
