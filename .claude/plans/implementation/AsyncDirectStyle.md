# AsyncDirectStyle: Tasks als durchgehender Ablauf

## 1. `lib/async`: Ablauf statt Step-Liste

- [x] `asyncTask` nimmt eine Funktion, die von oben nach unten auf dem Task-Thread läuft
- [x] `asyncStep`, `asyncUiStep` führen sofort aus und geben ihr Ergebnis zurück
- [x] `asyncForEach` nimmt direkt eine Liste, ein Checkpoint je Element
- [x] Jeder Step-Aufruf ist Checkpoint; die Business-Logik pausiert nie selbst
- [x] Verworfene Tasks verlassen den Ablauf am nächsten Checkpoint per interner Ausnahme; `try/finally` greift
- [x] Wird die Ausnahme geschluckt: nächster Step wirft erneut, Ergebnis wird nie angewendet
- [x] `pausable = false` und `onInterrupt` wiederholen den Step wie bisher
- [x] `asyncDone` hängt am Task und erhält `Result` mit dem Rückgabewert des Ablaufs
- [x] `onDiscard` bleibt für Ergebnisse, deren `asyncDone` nie läuft

## 2. `lib/async`: Abbrechbarkeit

- [x] `cancellable` ist bei Task und Step standardmäßig `true`
- [x] Der Wert des Tasks gilt wartend und als Vorgabe für seine Steps
- [x] Laufend oder pausiert entscheidet der aktuelle beziehungsweise anstehende Step
- [x] Zwischen zwei Steps wird kein Abbruch angenommen
- [x] `HIGH`-Tasks melden sich immer als nicht abbrechbar

## 3. Aufrufer umstellen

- [x] `ImageEditRequest`: Funktion vom Bild zur Bearbeitung statt Step-Sammler
- [x] `FilterRuntime` und `CropController`: ohne Zwischenvariablen und Merker
- [x] `ImageEditorWindowController`: durchgehender Ablauf; Speichern des Ergebnisses mit `cancellable = false`
- [x] `ProjectManager`: Laden, Speichern, Verschieben ohne gemerkte Zwischenergebnisse
- [x] Aufräum- und Thumbnail-Aufgabe: `cancellable = false`, Verhalten bleibt unverändert
- [x] `ScreenshotTour` anpassen, Bilder bleiben unverändert

## 4. Tests

- [x] `AsyncSchedulerTest` auf den neuen Stil umstellen
- [x] Neu: Ergebnis erreicht `asyncDone`, Fehler eines Steps ebenso
- [x] Neu: Abbruch läuft durch `finally`, geschluckte Ausnahme wendet nichts an
- [x] Neu: Standardwert abbrechbar, Vorgabe des Tasks, `HIGH` nie abbrechbar
- [ ] Testhelfer und Oberflächentests anpassen, ohne feste Wartezeiten
- [ ] Prüfung ausschließlich über die GitHub-Pipeline, kein lokaler Build

## 5. Regeln und Doku

- [x] Skill `ui-async`: neuer Stil und Standardwert `cancellable`
- [x] Skill `ui-async`: nur billiger Verbindungscode zwischen den Steps
- [x] `image-tool.md` auf `ImageEditRequest` im neuen Stil anpassen
- [x] KDoc anpassen; README, MkDocs und CHANGELOG bleiben unverändert

## 6. Ablage und Abschluss

- [x] Plan nach `.claude/plans/implementation/AsyncDirectStyle.md` übernehmen
- [ ] Commits auf `claude/relaxed-turing-qyz6ow`, Teil von PR #61
- [ ] Danach in `claude/copyright-years-2026-2027` mergen
- [ ] Fertigen Plan im selben Änderungssatz per `git rm` entfernen
