# FP-003: Übersicht

Feature-Plan: `.claude/plans/features/FP-003-FlowBasedGeneration.md`

## Teilpläne

* IP-01 YAML- und JSON-Dateien mit Datenklassen: `FP-003-IP-01-YamlAndJsonFilesWithDataClasses.md`
* IP-02 Projektdatei-Formate: `FP-003-IP-02-ProjectFileFormats.md`
* IP-03 Laden der Ressourcen: `FP-003-IP-03-ResourceLoading.md`
* IP-04 Benutzeroberfläche: `FP-003-IP-04-UserInterface.md`

## Reihenfolge

* IP-01: keine Voraussetzung; Freigabe der Abhängigkeiten wird bei der Ausführung eingeholt; parallel zu IP-02 möglich
* IP-02: keine Voraussetzung (FP-001 und FP-002 sind abgeschlossen); parallel zu IP-01 möglich
* IP-03: Voraussetzung IP-01
* IP-04: Voraussetzung IP-02, IP-03; letzter Teilplan, schließt das Feature ab
