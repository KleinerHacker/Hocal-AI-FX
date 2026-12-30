# Splash-Status mit Fortschrittsbalken

## 1. Fortschritt melden (`startup`)

- [ ] `StartupStep` erhält den Textschlüssel `messageKey`
- [ ] `StartupContext.report(Anteil, Textschlüssel, Argumente)` für Zwischenstände langer Schritte
- [ ] `Startup` meldet Text und Gesamtfortschritt vor jedem Schritt und nach dem letzten
- [ ] Gesamtfortschritt: jeder Schritt gleich groß, Zwischenstände füllen seinen Anteil
- [ ] Meldungen über `onProgress` auf dem FX-Thread ausliefern (`runOnFxThread`)
- [ ] Die vier vorhandenen Schritte mit Textschlüssel versehen

## 2. Anzeige im Splash (Variante A)

- [ ] Dunkle halbtransparente Kapsel unter dem Icon, 320 px breit, im FXML
- [ ] Oben Statustext links und Prozentzahl rechts, darunter schmaler Fortschrittsbalken
- [ ] Balken und Kapsel in `SplashWindow.css` gestalten, Farbe Cyan
- [ ] `SplashWindow` erhält `messageProperty` und `progressProperty`
- [ ] Balken gleitet weich zum neuen Wert, Prozentzahl folgt dem Balken
- [ ] Prozentzahl im Zahlenformat der Sprache
- [ ] Fensterhöhe an die Kapsel anpassen
- [ ] `HocalApplication` reicht die Meldungen an den Splash weiter

## 3. Texte, Tests, Demo

- [ ] Vier Textschlüssel für die Schritte, Übersetzung durch den Agenten `translator`
- [ ] `StartupTest`: Reihenfolge, Anteile, Zwischenstände, FX-Thread
- [ ] `SplashWindowIT`: Text, Prozentzahl, Balken in beide Richtungen der Bindung
- [ ] Schrittliste-Test prüft vorhandene Textschlüssel im Bundle
- [ ] `SplashWindowDemo` zeigt einen durchlaufenden Fortschritt
- [ ] Screenshot-Tour zeigt den Splash mit Status und halbem Balken

## 4. Skills und Dokumentation

- [ ] Skill `startup` samt Vorlagen um Meldeweg und Textschlüssel ergänzen
- [ ] `CHANGELOG.md` und `docs/docs/main-window.md` ergänzen

## 5. Abschluss

- [ ] Plan unter `.claude/plans/implementation/SplashStatus.md` führen
- [ ] Commit und Push auf den Branch von PR #60
- [ ] GitHub-Pipeline prüfen, kein lokaler Build
- [ ] Screenshots aus dem Pipeline-Artefakt anzeigen
- [ ] `SplashStatus.md` und `SplashScreen.md` abhaken und mit `git rm` entfernen
