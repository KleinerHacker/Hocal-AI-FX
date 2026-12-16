# FP-002 IP-01: Main Window Foundation

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `window`, `icons`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-01 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-001 abgeschlossen ist und `ProjectProperty` samt Unterelementen vorliegt
* [ ] Branch `FP-002-MainWindowAndProjectManager` für den Feature Plan verwenden
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Erkundung und Festlegungen

* [ ] Agent `window-explore` starten; `app/ui` enthält noch keine Vorlage, das Muster kommt aus den Skills
* [ ] Fensterdaten festhalten: Titel `Hocal AI`, 1280 x 800, Minimum 900 x 600, mittig, nicht modal
* [ ] Festlegen, wie ViewModels ihre Abhängigkeiten erhalten, ohne neue Bibliothek
* [ ] Bei Bedarf einer neuen Bibliothek zuerst den Nutzer fragen

## Aufgabe 3: Anwendungsgerüst

* [ ] `Launcher.kt` im Paket `org.pcsoft.app.hocal.app` anlegen; Gradle verweist auf `LauncherKt`
* [ ] Java-FX-Application-Klasse anlegen, die das Hauptfenster zeigt
* [ ] `module-info.java` von `app/ui` um JavaFX, MVVM FX, ControlsFX, SLF4J und `java.desktop` erweitern
* [ ] Pakete für FXML-Lader und MVVM FX per `opens` freigeben
* [ ] `FxNodes.kt` mit `Node.showingBinding()` nach Skill `fx-component-lifecycle` anlegen
* [ ] Log4j-2-Konfiguration als Ressource anlegen
* [ ] Nachrichtenpaket `messages/bundle.properties` (Englisch) anlegen und beim Laden des Fensters übergeben

## Aufgabe 4: Anwendungs-Icon

* [ ] Agent `icon-creator` starten: Anwendungs-Icon `app@<Größe>.png` 1:1 aus `docs/docs/assets/images/icon.png` ableiten
* [ ] Kleine Größen, die beim Skalieren das Motiv verlieren, vereinfacht neu zeichnen lassen
* [ ] Dateien flach unter `app/ui/src/main/resources/icons` ablegen und mit `git add` aufnehmen
* [ ] Objektklasse `HocalIcons` im Paket `org.pcsoft.app.hocal.app` anlegen; Dateinamen nur dort bilden

## Aufgabe 5: Hauptfenster

* [ ] Agent `window-creator` starten; nichts davon inline schreiben
* [ ] `MainWindow`, `MainWindowView` und `MainWindowViewModel` im Paket `ui.window` anlegen, je Klasse eine Datei
* [ ] FXML mit leerem `BorderPane` für Kopf, links, Mitte und unten in dasselbe Ressourcenverzeichnis legen
* [ ] Titel `Hocal AI` über einen I18N-Schlüssel setzen
* [ ] Größe, Mindestgröße, Position, Icon und Größenänderung am `Stage` setzen
* [ ] Agent `translator` für die neuen Schlüssel starten; nichts inline übersetzen

## Aufgabe 6: Tests

* [ ] Testpakete spiegeln die Produktionspakete
* [ ] TestFX-Aufbau läuft ohne sichtbares Fenster (Monocle, Klassenpfad)
* [ ] Test: Fenster öffnet mit Titel `Hocal AI`, Größe, Mindestgröße und Icon
* [ ] Test: ViewModel liefert den Titel; beide Sprachpakete haben dieselben Schlüssel
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `window` an die entstandene Vorlage anpassen
* [ ] Skill `project-docs` anwenden; README (Abschnitt „Run“), MkDocs, KDoc und CHANGELOG prüfen
* [ ] Skill `ci-pipeline` laden und prüfen, dass die Pipeline unverändert passt
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] `:app:hocal-ui:jlink` über einen Agenten ausführen; der Lauf mit MVVM FX muss gelingen
* [ ] Fehler beheben und das Ergebnis von Build und `jlink` melden
* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
