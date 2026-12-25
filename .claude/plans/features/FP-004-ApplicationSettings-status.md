# Feature Status: Application Settings

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | Settings Storage And Usage | COMPLETED |
| IP-02 | Settings Window | COMPLETED |
| IP-03 | File Menu | NOT_STARTED |

## Overall Progress

67%

## Notes

IP-01 is completed: `settings.yaml` and `status.yaml` with their JSON Schemas, `AppSettings` as the observable state,
recent files recorded after "Open" and "Save", gallery bound to tile size and hover zoom. Verified by the pipeline on
Linux and Windows.

IP-02 is completed: `SettingsWindow` with the categories "General" and "Appearance" and its demo. The session had no
login for GitHub Packages (PaneliumFX), so the build of `app/ui` ran on a copy without the main window; the full
build still has to be verified by the pipeline. IP-03 may start next.
