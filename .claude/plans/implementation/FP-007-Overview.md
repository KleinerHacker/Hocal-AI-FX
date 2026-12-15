# FP-007: Übersicht

Feature-Plan: `.claude/plans/features/FP-007-GenerationIntegration.md`

## Teilpläne

* IP-01 Workflow-Anbindung und Builder: `FP-007-IP-01-WorkflowBindingAndBuilder.md`
* IP-02 Generierungsdienst: `FP-007-IP-02-GenerationService.md`
* IP-03 Sende-Taste und Prompt-Absenden: `FP-007-IP-03-SendButtonAndPromptSubmission.md`
* IP-04 Fortschrittskachel: `FP-007-IP-04-ProgressTile.md`
* IP-05 Ergebnis im Projekt speichern: `FP-007-IP-05-ResultStorageInProject.md`

## Reihenfolge

* IP-01: Voraussetzung FP-005 IP-03, FP-003 IP-01, FP-003 IP-03
* IP-02: Voraussetzung IP-01, FP-005 IP-04, FP-006 IP-05
* IP-03: Voraussetzung IP-02, FP-003 IP-04, FP-010 IP-01; parallel zu IP-04 und IP-05 möglich
* IP-04: Voraussetzung IP-02, FP-003 IP-04; parallel zu IP-03 und IP-05 möglich
* IP-05: Voraussetzung IP-02, FP-001 IP-07, FP-003 IP-02, FP-003 IP-04; parallel zu IP-03 und IP-04 möglich
