# FP-002 IP-07: Project Manager

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `ui-styling`, `testing` und `project-docs` laden
* [ ] Status von IP-07 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-001 abgeschlossen ist; für die Verdrahtung zusätzlich IP-06
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] `ProjectManager` liegt in `lib/fx-model`, Paket `org.pcsoft.app.hocal.fx.model`, öffentlich und exportiert
* [ ] Schnittstelle festlegen: `projectProperty` als `ProjectProperty`, `reset()` und der Zustand der Projektdatei
* [ ] Projektdatei-Zustand als nur lesbare Eigenschaft, leer bis eine spätere Funktion speichert
* [ ] `ProjectManager` als Singleton (`object`) anlegen; ViewModels greifen direkt zu, kein Injector
* [ ] Festlegen: das `ProjectProperty` entsteht einmal und wird nie ersetzt; Neu und späteres Laden setzen nur ein `Project` hinein

## Aufgabe 3: ProjectManager

* [ ] `ProjectManager` anlegen; das einzige `ProjectProperty` einmal mit leerem `Project` anlegen, als `val`
* [ ] `reset()` setzt ein neues leeres `Project` per `set` in das bestehende `ProjectProperty`
* [ ] Neues Projekt: leerer Name, aktuelle Zeit als Erstellungs- und Änderungszeit
* [ ] Alle Aufrufe prüfen den FX-Thread mit `Platform.isFxApplicationThread()`; `threadCheck` bleibt `internal`
* [ ] Package in `module-info.java` von `lib/fx-model` exportieren
* [ ] Öffentliche Typen zeigen keine Mitglieder von `internal`-Typen

## Aufgabe 4: Verdrahtung in der Oberfläche

* [ ] `MainWindowViewModel` erhält den `ProjectManager`; das vorläufige `ProjectProperty` entfällt
* [ ] Aktion „Neu“ im ViewModel ruft `reset()` auf; Menü und Toolbar verwenden sie
* [ ] Nach dem Zurücksetzen wählt das ViewModel die Projektwurzel
* [ ] Titel aus dem Projektdatei-Zustand des `ProjectManager` bilden; ohne Datei nur `Hocal AI`
* [ ] Titel als beobachtbaren Wert halten, der Tests eine Datei vorgeben lässt

## Aufgabe 5: Tests

* [ ] Bibliothek: `reset()` ersetzt das Projekt, die Wurzel feuert, bestehende Bindungen bleiben erhalten
* [ ] Bibliothek: `projectProperty` bleibt nach `reset()` dasselbe Objekt (Identität)
* [ ] Bibliothek: Zurücksetzen eines geänderten Projekts liefert ein leeres Projekt mit neuen Zeiten
* [ ] Bibliothek: Aufruf außerhalb des FX-Threads wird abgewiesen; der Prüfmechanismus nur in Tests ersetzt
* [ ] Bibliothek: Moduldeskriptor exportiert das Paket
* [ ] Oberfläche: „Neu“ in Menü und Toolbar leert Baum, Galerie und Zahlen und wählt die Projektwurzel
* [ ] Oberfläche: Titel zeigt den Projektnamen nur bei vorhandener Datei
* [ ] Tests von IP-06 an den `ProjectManager` anpassen
* [ ] Oberflächentests setzen den Singleton über `reset()` auf das leere Projekt zurück
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `fx-model` um den `ProjectManager` in seinem tatsächlichen Stand ergänzen
* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit den voll qualifizierten Gradle-Zielen `:lib:hocal-fx-model:build` und `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-07 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-07 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-07 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
