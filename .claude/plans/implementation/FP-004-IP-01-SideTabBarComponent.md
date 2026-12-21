# FP-004 IP-01: Side Tab Bar Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `component`, `icons`, `testing` und `project-docs` laden
* [ ] Status von IP-01 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-002 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; bestehende Komponenten aus FP-002 als Vorlage untersuchen
* [ ] Festlegen: Komponente `SideTabBar` hat Seite (links, rechts, unten), Tab-Liste und gewählten Tab als Eigenschaften
* [ ] Festlegen: genau ein Tab ist immer gewählt; ein Abwählen ist nicht möglich
* [ ] Festlegen: ein Tab besteht aus Kennung, Icon-Name und Tooltip-Schlüssel; der Inhalt gehört nicht zur Leiste

## Aufgabe 3: Komponente

* [ ] Agent `component-creator` starten; `SideTabBar`, View, ViewModel und FXML anlegen
* [ ] Icon-Schaltflächen in einer `ToggleGroup` anordnen, die ein Abwählen verhindert
* [ ] Leiste vertikal anordnen; Icons für die Seite links, rechts und unten passend ausrichten
* [ ] Tooltip pro Tab aus dem Message-Bundle befüllen
* [ ] Gewählten Tab als Eigenschaft nach außen melden und von außen setzbar machen
* [ ] Nicht vorhandenen oder leeren Tab-Satz abfangen; die Leiste bleibt dann leer

## Aufgabe 4: Icons und Texte

* [ ] Agent `icon-creator` starten; Icons für Werkzeuge, Filter, AI und History zeichnen
* [ ] Icons über `HocalIcons` registrieren
* [ ] Message-Schlüssel der Tooltips anlegen; Agent `translator` für die Übersetzungen starten

## Aufgabe 5: Demo

* [ ] Demo `SideTabBarDemo` im Quellsatz `demo` anlegen, je eine Leiste pro Seite

## Aufgabe 6: Tests

* [ ] Genau ein Tab ist nach dem Aufbau gewählt
* [ ] Ein Klick auf den gewählten Tab lässt die Wahl bestehen
* [ ] Ein Wechsel meldet den neuen Tab nach außen
* [ ] Von außen gesetzter Tab wird angezeigt
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-01 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
