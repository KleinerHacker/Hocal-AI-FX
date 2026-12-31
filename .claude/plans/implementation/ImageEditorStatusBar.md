# Status Bar im Image Editor

## Anzeige

* Links: `1920 × 1080` | `≈ 1,2 MB` (aktuelle Version) | `100 %`
* Rechts: GPU-Warnung | `History: 3` | `Gesamt: ≈ 3,4 MB` | Liste der Aufgaben dieses Bildes
* `|` ist ein senkrechter Trenner; ausgeblendete Elemente blenden ihren Trenner mit aus
* Nicht lesbares Bild: Auflösung wird als `–` angezeigt

## Aufgabe 1: Größe einer Version

* Plan nach `.claude/plans/implementation/ImageEditorStatusBar.md` übernehmen und Punkte dort abhaken
* `ProjectManager.contentSize(entry)` in `lib/fx-model` ergänzen, ohne den Inhalt zu lesen
* Unbekannter Inhalt ergibt `0`, wie bei `folderStatistics`
* Entwicklertests in `ProjectManagerHistoryTest` ergänzen

## Aufgabe 2: Komponente `ImageStatusBar`

* `ImageStatusBar`, View, ViewModel und FXML nach Vorbild `ProjectStatusBar` in `ui.component` anlegen
* Eigenschaften: `mediaProperty`, `imageProperty`, `zoomProperty`, `gpuAvailableProperty`, `tasks`, `onCancelTask`
* Anzahl und Größen per Binding aus `historyModels` und `ProjectManager.contentSize` ableiten
* Größen mit `toFileSize` aus `app/util/FileSize.kt` formatieren, Zoom auf ganze Prozent runden
* Aufgaben nach `tag == media.id` filtern und mit vorhandenem `TaskQueueButton` anzeigen

## Aufgabe 3: Einbau ins Fenster

* `ImageStatusBar` in `ImageEditorWindowView.fxml` unten im `BorderPane` deklarieren
* `ImageEditorWindowView` bindet Medium, Bild, Zoom, GPU-Status und Aufgaben
* `ImageEditorWindowViewModel` liefert `gpuAvailable`, `tasks` und `cancelTask(id)`
* `ImageEditorWindowController.cancelTask(id)` ruft `AsyncTasks.cancel` auf

## Aufgabe 4: Texte

* Englische Schlüssel `component.imageStatusBar.*` in `bundle.properties` anlegen
* Deutsche Übersetzung durch den `translator`-Agenten erstellen lassen

## Aufgabe 5: Tests

* `ImageStatusBarIT`: Anzeigen, Ausblenden, Aktualisierung nach neuer Version, Filterung und Abbrechen der Aufgaben
* `ImageEditorWindowIT`: Status Bar folgt Zoom, Bearbeitung und Medium
* `ImageEditorWindowControllerTest`: Abbrechen einer wartenden Aufgabe

## Aufgabe 6: Doku und Abschluss

* KDoc, `docs/docs/image-editor.md` und `CHANGELOG.md` ergänzen
* Keine lokalen Builds; Prüfung samt Screenshot nur über die GitHub-Pipeline
* Plandatei mit `git rm` entfernen
* Auf `claude/eager-cori-eqp8h5` committen und pushen, ohne Pull Request
