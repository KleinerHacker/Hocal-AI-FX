# Feature Status: Image Editor Window

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | Side Tab Bar Component | COMPLETED |
| IP-02 | Edit History Entries | NOT_STARTED |
| IP-03 | Tool Panel Component | NOT_STARTED |
| IP-04 | Filter Panel Component | NOT_STARTED |
| IP-05 | AI Panel Component | NOT_STARTED |
| IP-06 | History Panel Component | NOT_STARTED |
| IP-07 | Image View Component | NOT_STARTED |
| IP-08 | Editor Window Assembly | NOT_STARTED |
| IP-09 | Gallery Double Click And Opening | NOT_STARTED |
| IP-10 | Window Status Extension | NOT_STARTED |
| IP-11 | Project Commands For Tools And Filters | NOT_STARTED |

## Overall Progress

9%

## Notes

IP-01 is completed: `SideTabBar` with `SideTabButton`, demos, tests and the four tab icons. Verified by the pipeline;
the cloud session cannot build `app/ui` without a GitHub Packages token for PaneliumFX.

Feature Plan created. No implementation plan has been started yet. This feature depends on FP-003 (Project File
Operations, IN PROGRESS) for the content of history entries, the modified flag and the media store write path, and
on FP-006 (Project Thumbnails) for the history list.
