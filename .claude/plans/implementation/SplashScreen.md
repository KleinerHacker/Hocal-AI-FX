# Splash Screen

## 1. Startablauf (`app/ui`, Paket `startup`)

- [x] `StartupStep`, `StartupContext` (Dateien, Ergebnisse) und `Startup` anlegen
- [x] Schritte als feste Liste in `Startup`, Reihenfolge gleich Ausführungsreihenfolge, ohne ClassGraph
- [x] Schritt: Einstellungen mit `SettingsStore` lesen
- [x] Schritt: Fensterstatus mit `StatusStore` lesen
- [x] Schritt: Vorlagenordner anlegen und Vorlagen mit `ProjectTemplateStore` lesen
- [x] Schritt: GPU vorbereiten (`FilterRuntime.shared`)
- [x] Alle Schritte im Hintergrund-Thread ausführen, Splash mindestens eine Sekunde zeigen
- [x] Erfolg und Fehler auf dem FX-Thread zurückmelden

## 2. Splash-Fenster (`ui.window`)

- [x] `SplashWindow`, View, ViewModel und FXML anlegen: `TRANSPARENT`, immer im Vordergrund, zentriert
- [x] Verkleinerte Kopie von `docs/docs/assets/images/icon.png` als Ressource ablegen
- [x] Icon 360 px breit darstellen (statt der gewählten 640 px)
- [x] `DropShadow` im FXML auf das Bild legen
- [x] Gepunktete, geneigte Ellipse im rechten Ohr; Punkte laufen endlos im Kreis
- [x] Ausblenden mit kurzer Fade-Animation, danach schließen und Animation stoppen
- [x] Titel `Hocal AI` und App-Icon für die Taskleiste setzen

## 3. Anbindung

- [x] `HocalApplication`: Splash zeigen, `Startup` starten, Hauptfenster zeigen, Splash ausblenden
- [x] `MainWindow.restore(...)` übernimmt vorgeladene Einstellungen, Status und Vorlagen
- [x] Ohne `restore` lädt `MainWindow` beim Anzeigen selbst wie bisher
- [x] `AppSettings` und `MainWindowViewModel` um Übernahme bereits gelesener Daten erweitern
- [x] Bei Fehler: Fehlerdialog zeigen und Anwendung beenden
- [x] Neue Textschlüssel anlegen, Übersetzung durch den Agenten `translator`

## 4. Tests und Demo

- [x] Entwicklertests für `Startup`, Schrittliste, jeden Schritt und den Fehlerfall
- [x] `SplashWindowIT`: Fensterstil, Bild, Schatten, laufende Animation, Ausblenden
- [x] Tests für `MainWindow.restore` und `AppSettings` ergänzen
- [x] `SplashWindowDemo` und `SplashWindowDemoApplication` anlegen

## 5. Skills und Dokumentation

- [x] Skill `startup` auf feste Liste ohne ClassGraph und ohne `@StartupOrder` umstellen
- [x] Vorlagen unter `startup/templates` anpassen, `StartupOrder.kt` entfernen
- [x] Screenshot-Tour um zwei Bilder des Splash ergänzen
- [x] Skill `window`: Ausnahme für den rahmenlosen Splash ohne `ChromePane` eintragen
- [x] `CHANGELOG.md`, `README.md` und `docs/docs/main-window.md` ergänzen

## 6. Abschluss

- [ ] GitHub-Pipeline über den Pull Request des Benutzers prüfen, kein lokaler Build
- [ ] Screenshots aus dem Pipeline-Artefakt anzeigen, Position des Punktkreises prüfen
- [ ] Plan abhaken und mit `git rm` entfernen
- [x] Commit und Push auf `claude/charming-cannon-3lacz9`
