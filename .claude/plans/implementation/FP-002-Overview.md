# FP-002 Umsetzungspläne: Main Window And Project Manager

## Feature Plan

* Name: Main Window And Project Manager
* Pfad: `.claude/plans/features/FP-002-MainWindowAndProjectManager.md`
* Status: `.claude/plans/features/FP-002-MainWindowAndProjectManager-status.md`

## Pläne

* IP-01 - Main Window Foundation - `FP-002-IP-01-MainWindowFoundation.md`
* IP-02 - Project Tree Component - `FP-002-IP-02-ProjectTreeComponent.md`
* IP-03 - Media Preview Component - `FP-002-IP-03-MediaPreviewComponent.md`
* IP-04 - Gallery Component - `FP-002-IP-04-GalleryComponent.md`
* IP-05 - Status Bar Component - `FP-002-IP-05-StatusBarComponent.md`
* IP-06 - Main Window Assembly - `FP-002-IP-06-MainWindowAssembly.md`
* IP-07 - Project Manager - `FP-002-IP-07-ProjectManager.md`

## Reihenfolge

* 0. FP-001 vollständig abgeschlossen - Voraussetzung für den ganzen Feature Plan
* 1. IP-01 - Voraussetzung: FP-001
* 2. IP-02 - Voraussetzung: IP-01; läuft parallel zu IP-03 und IP-05
* 2. IP-03 - Voraussetzung: IP-01; läuft parallel zu IP-02 und IP-05
* 2. IP-05 - Voraussetzung: IP-01; läuft parallel zu IP-02 und IP-03
* 3. IP-04 - Voraussetzung: IP-03
* 4. IP-06 - Voraussetzung: IP-02, IP-04, IP-05
* 5. IP-07 - Voraussetzung: IP-06; der Teil `lib/fx-model` hat nur FP-001 als Voraussetzung und kann früher beginnen
* Der Plan, der als letzter fertig wird, führt die Feature Completion aus
