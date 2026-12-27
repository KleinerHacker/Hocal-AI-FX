# FP-004 IP-03: File Menu

## Aufgabe 1: Vorbereitung

* [x] Skills `features`, `ui-styling`, `ui-tooling`, `ui-async`, `component`, `window` und `icons` laden
* [x] Skills `fx-model`, `translation`, `testing` und `project-docs` laden
* [x] Status von IP-03 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [x] Prüfen, dass IP-01 und IP-02 abgeschlossen sind
* [x] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus
* [x] Dokumentation von PaneliumFX zu `quickActions` prüfen: FXML, Icon, Tooltip
* [x] Lässt sich eine Schnellaktion nicht in FXML ausdrücken: Nutzer vor der Anlage in Kotlin fragen

## Aufgabe 2: Icons

* [x] Agent `icon-creator` für alle neuen Icons starten; Referenz ist `docs/docs/assets/images/file.png`
* [x] `template-empty@128.png` und `template-media-types@128.png`
* [x] `browse@64.png` und `save@64.png`
* [x] `project-file@48.png` und `folder@48.png`
* [x] `settings@32.png`; `exit@32.png` ist vorhanden
* [x] `HocalIcon` um wählbare Dateigröße erweitern; Standard bleibt 32 geladen, 16 angezeigt

## Aufgabe 3: Projekt aus Vorlage

* [x] `ProjectManager.reset` um eine Liste von Namen für Wurzelordner erweitern; Standard ist leer
* [x] Ordner entstehen in einem Schritt mit dem Projekt; Geändert-Flag bleibt aus
* [x] Ungültige oder doppelte Namen nach `ProjectNameRules` abweisen, bevor sich etwas ändert
* [x] Vorlagen in `app/ui` beschreiben: Icon, Name, Beschreibung, Schlüssel der Ordnernamen
* [x] Vorlage „Leeres Projekt“ ohne Ordner; Vorlage „Nach Medientyp“ mit „Bilder“ und „Videos“

## Aufgabe 4: Eintrags-Komponente

* [x] Agent `component-explore`, danach `component-creator` starten
* [x] Wiederverwendbare Komponente mit Icon, fettem Titel, Beschreibung und `onAction` anlegen
* [x] Höhe, Icon-Größe und Titelgröße als Properties: 150/128 für Vorlagen, 64/48 für Dateien und Ordner
* [x] Beschreibung der Vorlagen umbricht; zu lange Pfade werden gekürzt und stehen vollständig im Tooltip
* [x] Bedienbar mit Maus und Tastatur, sichtbar bei Hover und Fokus
* [x] Demo mit beiden Größen und langem Pfad anlegen

## Aufgabe 5: Seiten

* [x] Eintrag „Projekt“ entfernen; Einträge „Neu“, „Öffnen“ und „Speichern“ mit eigener Seite in FXML anlegen
* [x] „Neu“: Liste der Vorlagen; Klick startet das Projekt nach der Frage zu ungespeicherten Änderungen
* [x] „Öffnen“: Knopf „Durchsuchen“ mit 128 Pixeln, Trenner, Liste aus `openRecent` mit Dateiname und Pfad
* [x] „Speichern“: Knöpfe „Speichern“ und „Durchsuchen“ mit 128 Pixeln, Trenner, Liste der Ordner
* [x] Ordnerliste: Ordner aus `recentlySaved`, danach aus `openRecent`, ohne Doppelte und nicht vorhandene
* [x] Ordnereintrag: Titel ist der letzte Ordnername, darunter der voll qualifizierte Pfad
* [x] Listen scrollen und folgen `AppSettings` über Bindungen; Hinweistext bei leerer Liste
* [x] Erster Eintrag ist beim Öffnen des Menüs ausgewählt

## Aufgabe 6: Aktionen

* [x] `open` und Klick auf eine Datei nutzen denselben Ablauf; nur die Herkunft der Datei unterscheidet sich
* [x] Fehlende Datei: bekannte Fehlermeldung zeigen und `removeRecent` aufrufen
* [x] `HocalDialog.saveProjectFile` um ein Startverzeichnis erweitern; Klick auf einen Ordner nutzt es
* [x] Schnellaktion „Einstellungen“ öffnet `SettingsWindow` mit dem Hauptfenster als Besitzer
* [x] Schnellaktion „Beenden“ nutzt den bestehenden Ablauf `viewModel.exit()`
* [x] Sperren: „Neu“ und „Öffnen“ mit `replaceBlocked`, „Speichern“ mit `saveDisabled`, übrige Speicherwege mit `changingRunning`
* [x] Backstage schließt vor jeder Aktion, auch vor den Schnellaktionen
* [x] Strg+Umschalt+S bleibt am Knopf „Durchsuchen“ der Seite „Speichern“ und wirkt bei geschlossenem Menü
* [x] Englische Texte ergänzen, nicht mehr genutzte Schlüssel entfernen; Agent `translator` für Deutsch starten

## Aufgabe 7: Tests

* [x] `ProjectManager`: Ordner aus Vorlage, Flag aus, ungültige Namen, Abweisung bei laufender Operation
* [x] `RibbonSupport` und bestehende Tests des Hauptfensters an das neue Menü anpassen
* [x] Seiten zeigen ihre Einträge und folgen Änderungen der Einstellungen
* [x] Vorlagen erzeugen die erwarteten Ordner; Abbruch der Rückfrage lässt das Projekt unverändert
* [x] Klick auf eine Datei öffnet sie; fehlende Datei verschwindet aus der Liste
* [x] Ordnerliste: Reihenfolge, keine Doppelten, nicht vorhandene fehlen
* [x] Sperren aller Einträge, Schnellaktionen und Tastenkürzel prüfen
* [x] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 8: Dokumentation, Build und Abschluss

* [x] Skill `project-docs` anwenden; README, `docs/docs/main-window.md`, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [x] Abschnitt „Ribbon And Caption Bar“ des Skills `window` an das neue Menü anpassen
* [ ] Build über einen Agenten mit `:lib:hocal-fx-model:build` und `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-03 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-03 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-03 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
