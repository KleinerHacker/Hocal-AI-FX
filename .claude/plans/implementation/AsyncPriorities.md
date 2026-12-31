# AsyncPriorities: Asynchrone Aktionen mit Prioritäten

## Verhalten: Prioritäten

- Es läuft immer nur eine asynchrone Aktion; der Splash-Screen bleibt unverändert
- High: Laden, Speichern, Import, Export, Verschieben, Einfügen von Medien; startet sofort, nie eingereiht
- Low: Filter, Zuschneiden, später KI; vom Benutzer gestartet, in Startreihenfolge eingereiht
- Very Low: Thumbnails, Aufräumen alter Ziehdateien; automatisch, hinter allen Low-Aktionen
- Höhere Priorität pausiert die laufende niedrigere am nächsten Schritt; danach Fortsetzung
- Die Business-Logik liefert nur Schritte; das System pausiert, ohne dass sie davon weiß
- Nicht pausierbare Schritte werden unterbrochen und danach neu gestartet
- Ergebnisse werden erst angewendet, wenn keine höhere Aktion läuft oder wartet
- Während High läuft, sind alle anderen High-Einträge gesperrt; Export läuft nicht mehr parallel
- Synchrone Aktionen (Neu, Löschen, Umbenennen, Ordner) behalten ihre heutigen Sperren

## Verhalten: Bearbeitungen

- Filter und Werkzeuge bleiben während High bedienbar; Bearbeitungen werden eingereiht
- Jede Bearbeitung rechnet auf der bei ihrem Start neuesten Version des Mediums
- Solange eine Bearbeitung offen ist, sind Bereichswerkzeuge dieses Mediums gesperrt
- Das Editorfenster zeigt über dem Bild einen Fortschrittsindikator, solange Bearbeitungen offen sind
- „Neu“, „Öffnen“, Schließen bei offenen Bearbeitungen: Dialog „Warten“, „Verwerfen“, „Abbrechen“
- Löschen eines Mediums oder ein neues Projekt verwirft dessen offene Aktionen
- Ein fehlgeschlagenes Laden verwirft nichts
- Ein geschlossenes Editorfenster bricht seine Bearbeitungen nicht ab
- Fehler einer Bearbeitung erscheinen im Editorfenster, sonst im Hauptfenster

## Verhalten: Blockieren

- Eine High-Aktion blockiert nur, wenn sie das Angezeigte umbaut
- Blockierend: Laden, Verschieben, Einfügen von Medien
- Nicht blockierend: Speichern, Import, Export
- Jede Aktion meldet selbst an, ob sie blockiert; das System zeigt das Pop-up
- Das Pop-up schließt, bevor Ergebnis oder Fehler behandelt werden

## Verhalten: Statusleiste und Queue

- Die Statusleiste nennt nur die nicht blockierende High-Aktion
- `+N` und das Pop-up aller laufenden Aktionen entfallen
- Neuer Queue-Knopf ganz rechts, sichtbar nur bei laufenden oder wartenden Low-/Very-Low-Aktionen
- Der Knopf zählt nur Low-Aktionen; bei ausschließlich Very Low zeigt er nur das Symbol
- Ein Klick öffnet die Liste der Queue
- Low: je Aktion eine Zeile mit Name, Medium, Zustand „läuft“, „wartet“ oder „pausiert“
- Very Low: je Art eine zusammengefasste Zeile mit Anzahl, ohne `✕`

## Verhalten: Abbrechen

- Low-Aktionen lassen sich mit `✕` abbrechen, wartende wie laufende
- Die Aktion legt je Schritt fest, ob sie dabei abbrechbar ist
- `✕` ist nur aktiv, solange der aktuelle oder nächste Schritt abbrechbar ist
- Ein angenommener Abbruch wirkt am nächsten Checkpoint; der Folgeschritt startet nicht
- Nicht pausierbare, abbrechbare Schritte werden sofort unterbrochen
- Filter und Zuschneiden: abbrechbar bis vor das Anwenden des Ergebnisses
- Verwerfen durch Löschen, Projektwechsel oder „Sofort beenden“ gilt unabhängig davon
- High-Aktionen haben kein `✕`

## 1. Neues Modul `lib/async` (`hocal-async`)

- [ ] Modul ohne Java FX, ohne andere Module und ohne neue Abhängigkeit anlegen
- [ ] Prioritäten `HIGH`, `LOW`, `VERY_LOW`; Aufgabe mit Art, Gegenstand, „blockierend“ und Schritten
- [ ] `AsyncTaskBuilder` mit `@DslMarker`: `asyncStep`, `asyncUiStep`, `asyncForEach`, `onDiscard`
- [ ] Jeder Schritt trägt `cancellable`, `pausable` und optional `onInterrupt`
- [ ] Planer: eine laufende Aktion, je Stufe eine Warteschlange, zweite High-Aktion ablehnen
- [ ] Pausieren, Abbruch und Neustart eines unterbrochenen Schritts vollständig im Planer
- [ ] Ergebnisübergabe über einen eingespeisten Dispatcher, zurückgestellt bei höherer Aktion
- [ ] Verwerfen einzelner oder aller Aufgaben, auch pausierter
- [ ] Meldung von laufender und wartenden Aufgaben samt Zustand und Abbrechbarkeit an Beobachter

## 2. High-Prio (`lib/fx-model`)

- [ ] Neue Fassade über dem Planer mit beobachtbarer laufender und wartenden Aktionen
- [ ] `ProjectManager.background` startet Laden, Speichern, Import, Export, Verschieben als High
- [ ] Sperrprüfungen: jede asynchrone High-Aktion lehnt jede weitere ab
- [ ] `exportDisabled`, `saveDisabled`, `changingRunning` und verwandte Bindungen anpassen
- [ ] `abort` bricht alle drei Stufen ab
- [ ] Neues oder geladenes Projekt verwirft Low- und Very-Low-Aufgaben des alten

## 3. Very Low

- [ ] `ProjectThumbnails` gibt `ThumbnailGenerator` einen Executor, der Very-Low-Aufgaben einreiht
- [ ] `lib/thumbnail` bleibt unabhängig; eigener Thread-Pool entfällt, falls ungenutzt
- [ ] `hocal-drag-cleanup` in `MainWindow` läuft als Very-Low-Aufgabe

## 4. Low-Prio: Bearbeitungen (`app/ui`)

- [ ] `FilterRuntime` baut die Aufgabe: Lesen, Rechnen, Kodieren, Anwenden
- [ ] Prozessor-Rechnung als `asyncForEach` über Streifenpakete; GPU-Aufruf bleibt ein Schritt
- [ ] `ImageFilter` und Filter-Implementierungen bleiben unverändert
- [ ] Zuschneiden als Low-Aufgabe ausführen
- [ ] Filtereinstellungen beim Einreihen festhalten, Eingabebild erst beim Start lesen
- [ ] `ImageEditorWindowViewModel.store` wendet das Ergebnis an, Versionsgrenze dabei erneut prüfen
- [ ] `editingLocked` nur noch während des Ladens; Bereichswerkzeuge zusätzlich bei offener Bearbeitung
- [ ] Löschen eines Mediums verwirft seine Aufgaben

## 5. Statusleiste und Queue (`app/ui`)

- [ ] `ProjectStatusBar`: `popJobs`, Zähler und `+N` zurückbauen, eine High-Anzeige behalten
- [ ] Neue Komponente für Queue-Knopf und Liste, in die Statusleiste eingebunden
- [ ] Zeilen dynamisch aus der Fassade, `✕` an deren Abbrechbarkeit gebunden
- [ ] Neues Symbol für den Queue-Knopf
- [ ] `ImageEditorWindow`: Fortschrittsindikator über dem Bild
- [ ] Demos der neuen und geänderten Komponenten

## 6. Pop-up und Rückfrage (`app/ui`)

- [ ] Zentraler Beobachter öffnet `showBusy` bei blockierenden Aktionen, Text nach Art
- [ ] `MainWindowView`: eigene `showBusy`-Aufrufe für Laden, Verschieben, Einfügen und `blocked` entfernen
- [ ] Neuer Dialog für offene Bearbeitungen bei „Neu“ und „Öffnen“, vor der Speicherfrage
- [ ] Schließen: `confirmCloseWhileBusy` berücksichtigt auch offene Bearbeitungen
- [ ] „Warten“ nutzt das modale Pop-up `showBusy`

## 7. Tests

- [ ] `lib/async`: Reihenfolge, Überholen, Pausieren, Neustart, Ablehnung, Zurückstellen
- [ ] `lib/async`: Abbruch je Zustand, nicht abbrechbare Schritte, Verwerfen
- [ ] `ProjectManagerAsyncTest` und weitere Manager-Tests auf neue Sperren umstellen
- [ ] Thumbnail-Tests: Bearbeitung überholt wartende Thumbnails
- [ ] `ImageEditorWindowIT`, `ImageFilterPanelIT`: Einreihen, Verkettung, Sperre der Bereichswerkzeuge
- [ ] `ProjectStatusBarIT` und neue Queue-Tests: Zeilen, Zustände, `✕`, Sichtbarkeit
- [ ] `MainWindowBusyIT`: Sperren, Rückfragen, Pop-up erscheint oder bleibt aus
- [ ] Ohne feste Wartezeiten, nur auf Zustände oder Ergebnisse warten
- [ ] `build` des Gesamtprojekts über einen Agenten

## 8. Texte, Regeln, Dokumentation

- [ ] Englische Schlüssel ergänzen, entfallene entfernen, Übersetzung ausschließlich per `translator`-Agent
- [ ] Skill `ui-async` auf Prioritäten, Abbrechen und neue Sperrmatrix umschreiben
- [ ] `.claude/rules/architecture.md` um `lib/async` ergänzen
- [ ] CI-Pipeline und Kover-Einbindung für das neue Modul prüfen
- [ ] `README.md`, `main-window.md`, `image-editor.md` und `CHANGELOG.md` anpassen

## 9. Ablage und Abschluss

- [ ] Diesen Plan nach `.claude/plans/implementation/AsyncPriorities.md` übernehmen
- [ ] Commit und Push auf `claude/relaxed-turing-qyz6ow`, kein Pull Request
- [ ] Fertigen Plan im selben Änderungssatz per `git rm` entfernen
