# FP-005 IP-08: Editor Window Assembly

## Aufgabe 1: Vorbereitung

* [ ] Skills `window`, `ui-styling`, `ui-tooling`, `component`, `fx-component-lifecycle`, `testing` und `project-docs` laden
* [ ] Status von IP-08 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 bis IP-07 abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `window-explore` starten; `MainWindow` als Vorlage untersuchen
* [ ] Nutzer nach den Fenster-Eigenschaften fragen: Titel, modal, Größe, Position, feste Größe, Icon
* [ ] Festlegen: Fenster hat keinen Owner, ist nicht modal und erscheint eigenständig in der Taskleiste
* [ ] Festlegen: Titel `<Medienname> - Hocal AI`; ein Medium ist höchstens in einem Fenster offen, verschiedene Medien in mehreren
* [ ] Festlegen: Anzeigebild ist der Inhalt des neuesten History-Eintrags; die Komponenten kennen einander nicht

## Aufgabe 3: Fenster

* [ ] Agent `window-creator` starten; `ImageEditorWindow`, View, ViewModel und FXML anlegen
* [ ] Pakete in `module-info.java` für `javafx.fxml` und `de.saxsys.mvvmfx` öffnen

## Aufgabe 4: Layout

* [ ] `SplitPane` links, Bild, rechts anlegen; rechts ein vertikaler `SplitPane` aus oben und unten
* [ ] Linke Leiste mit Werkzeug-Tab; rechts oben Leiste mit Filter-Tab und AI-Tab; rechts unten Leiste mit History-Tab
* [ ] Tab-Wechsel tauscht den Inhalt der jeweiligen Seite aus; Komponenten werden in `initialize` gebunden

## Aufgabe 5: Verbindungen

* [ ] Aktives Werkzeug als `ImageInteraction` an die Bildkomponente übergeben; Ergebnis von `release` speichern
* [ ] `imageProperty` des Filter-Panels an das angezeigte Bild binden, `onApply` an die Speicherstelle anschließen
* [ ] Ergebnis eines Werkzeugs und Anwenden eines Filters über `ProjectManager.addHistoryEntry` mit Namen speichern, neues Bild anzeigen
* [ ] Eine einzige Stelle speichert jede Bearbeitung; keine Bildänderung ohne History-Eintrag
* [ ] `mediaProperty` des History-Panels an das Medium des Fensters binden
* [ ] `refreshIntervalProperty` des History-Panels an `AppSettings.historyRefreshSecondsProperty` binden
* [ ] Dekodierfehler beim Lesen des Inhalts zeigt das Fallback-Icon statt Fehler

## Aufgabe 6: Tests

* [ ] Fenster öffnet sich für ein Medium mit allen drei Seiten und Standardgrößen
* [ ] Linke und rechte Leiste haben immer einen gewählten Tab
* [ ] Ziehen mit dem Zuschneiden-Werkzeug dunkelt ab, Loslassen schneidet das Bild zu und legt einen History-Eintrag an
* [ ] Anwenden des Negativ-Filters ändert das Bild und legt einen History-Eintrag an
* [ ] Jede Bildänderung erzeugt genau einen Eintrag mit gespeichertem Namen
* [ ] Neuer Eintrag erscheint in der History-Liste
* [ ] Fenster ist nicht modal und hat keinen Owner
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-08 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-08 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-08 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
