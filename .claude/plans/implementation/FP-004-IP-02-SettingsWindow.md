# FP-004 IP-02: Settings Window

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `window`, `component`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-02 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus
* [ ] Agent `window-explore` starten; `MainWindow` und die Fenster-Vorlagen untersuchen

## Aufgabe 2: Festlegungen

* [ ] Titel „Einstellungen“ aus dem Bundle; Stil `StageStyle.UTILITY`; nur Schließen-Knopf
* [ ] Modal zum Hauptfenster, mittig darüber, feste Größe 640 x 420, Anwendungs-Icon
* [ ] Fenster arbeitet auf einer Kopie der Werte; `AppSettings` ändert sich erst mit OK
* [ ] Abbrechen, Schließen-Knopf und Escape verwerfen alles; Enter löst OK aus
* [ ] Löschen der letzten Dateien wird vorgemerkt und erst mit OK ausgeführt; es leert beide Listen
* [ ] Neue Kategorie braucht nur einen Listeneintrag und einen Inhalt

## Aufgabe 3: Fenster

* [ ] Agent `window-creator` starten; `SettingsWindow` mit View, ViewModel und FXML in `ui.window` anlegen
* [ ] Links `ListView` der Kategorien, rechts der Inhalt der gewählten Kategorie; „Allgemein“ ist vorausgewählt
* [ ] Unten rechts die Knöpfe OK und Abbrechen
* [ ] OK übergibt die Kopie mit einem Aufruf an `AppSettings.apply`

## Aufgabe 4: Kategorie Allgemein

* [ ] Textfeld für die maximale Anzahl; nimmt nur Ziffern an, ab 0, ohne fachliche Obergrenze
* [ ] OK ist gesperrt, solange das Feld leer ist oder keinen gültigen `Int` enthält
* [ ] Knopf „Zuletzt verwendete Dateien löschen“; nach dem Klick gesperrt, ebenso bei leeren Listen
* [ ] Hinweis neben dem Knopf nach dem Klick: Löschen erfolgt mit OK
* [ ] Die Listen selbst werden nicht angezeigt

## Aufgabe 5: Kategorie Erscheinungsbild

* [ ] Schieberegler Kachelgröße: 75 % bis 125 %, Schritte von 5 %, Wert daneben
* [ ] Schieberegler Zoom-Faktor: 100 % bis 150 %, Schritte von 5 %, Wert daneben
* [ ] Regler beidseitig an die Kopie im ViewModel binden

## Aufgabe 6: Texte und Demo

* [ ] Englische Texte in `bundle.properties` ergänzen; Agent `translator` für Deutsch starten
* [ ] `SettingsWindowDemo` und `SettingsWindowDemoApplication` in einem Demo-Paket `ui.window` anlegen
* [ ] `demoPackages` in `app/ui/build.gradle.kts` um dieses Paket erweitern; Ziel `runDemoSettingsWindow` prüfen
* [ ] Demo nutzt eine eigene temporäre Settings-Datei und zeigt die übernommenen Werte

## Aufgabe 7: Tests

* [ ] Fenster zeigt die gespeicherten Werte; Auswahl der Kategorie wechselt den Inhalt
* [ ] OK übernimmt und schreibt alle Werte; Galerie-Properties ändern sich sofort
* [ ] Abbrechen, Schließen und Escape lassen Einstellungen und Datei unverändert, auch nach Klick auf Löschen
* [ ] Textfeld: Buchstaben, Minus, leer, 0 und zu große Zahl
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 8: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-02 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-02 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
