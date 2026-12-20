# FP-002 IP-06: Main Window Assembly

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `window`, `component`, `icons`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-06 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-02, IP-04 und IP-05 abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Erkundung

* [ ] Agent `window-explore` starten; Hauptfenster aus IP-01 als Vorlage verwenden
* [ ] Aktionen festlegen: Text, Icon, Tastenkürzel und Aktivierungszustand je Aktion einmal im ViewModel definieren
* [ ] Festlegen: Menü und Toolbar verwenden dieselbe Aktionsdefinition

## Aufgabe 3: Icons

* [ ] Agent `icon-creator` starten: `new`, `open`, `save`, `save-as`, `exit`, `export`, `import` je als `@32.png`
* [ ] Dark-Varianten nur bei Kontrastbedarf anlegen lassen
* [ ] Icons über `git add` aufnehmen und in `HocalIcons` registrieren

## Aufgabe 4: Menü und Toolbar

* [ ] Menü „Datei“: Neu, Öffnen (Strg+O), Trenner, Speichern (Strg+S), Speichern unter (Strg+Umschalt+S), Trenner, Beenden (Alt+F4)
* [ ] Menü „Inhalt“: Exportieren… (Strg+E) und Importieren… (Strg+I)
* [ ] Neu erhält ein Icon und kein Tastenkürzel
* [ ] Toolbar unter der Menüleiste: Öffnen, Speichern, Trenner, Export, Import
* [ ] Öffnen, Speichern, Speichern unter, Export und Import sind deaktiviert
* [ ] Beenden schließt die Anwendung ohne Rückfrage
* [ ] Texte über I18N-Schlüssel; Agent `translator` für die neuen Schlüssel starten

## Aufgabe 5: Fensteraufbau und Verdrahtung

* [ ] FXML: Kopfbereich mit Menü und Toolbar, `SplitPane` mit Baum links und Galerie in der Mitte, Statusleiste unten
* [ ] Vorläufiges `ProjectProperty` mit leerem `Project` im ViewModel halten; IP-07 ersetzt es
* [ ] Baum erhält das `ProjectProperty` einmal im Konstruktor; das Fenster erzeugt ihn im Code, nicht per FXML
* [ ] Ausgewählten Ordner im ViewModel verwalten; Baum schreibt ihn, Galerie liest ihn
* [ ] Austausch des `Project` im `ProjectProperty` wählt die Projektwurzel
* [ ] Das `ProjectProperty`-Objekt selbst wird nie ersetzt; keine Komponente wird neu gebunden
* [ ] Gesamtzahl der Medien des Projekts als beobachtbaren Wert im ViewModel ableiten
* [ ] Zahl der Medien im ausgewählten Ordner, Unterordner nicht eingerechnet, ableiten
* [ ] Beide Zahlen an die Statusleiste binden; Titel aus ViewModel binden

## Aufgabe 6: Tests

* [ ] ViewModel: Zahlen, Auswahl und Titel ändern sich mit dem Modell
* [ ] Integrationstest `IT` des Fensters: Menüeinträge, Icons, Tastenkürzel und Aktivierungszustand
* [ ] Integrationstest: Toolbar-Einträge und Reihenfolge samt Trenner
* [ ] Integrationstest: Auswahl im Baum ändert Galerie und Ordnerzahl; Modelländerung erreicht Baum, Galerie und Zahlen
* [ ] Integrationstest: Beenden schließt das Fenster; deaktivierte Einträge tun nichts
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README-Funktionsliste und Abschnitt „Run“ anpassen
* [ ] MkDocs-Seite zum Hauptfenster mit Menüs und Tastenkürzeln anlegen und in die Navigation aufnehmen
* [ ] CHANGELOG-Eintrag unter `[Unreleased]` im vorgeschriebenen Format schreiben
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-06 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-06 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-06 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
