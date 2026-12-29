# Feature Status: Image Editor Window

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | Side Tab Bar Component | COMPLETED |
| IP-02 | Edit History Entries | COMPLETED |
| IP-03 | Tool Panel Component | COMPLETED |
| IP-04 | Filter Panel Component | COMPLETED |
| IP-05 | AI Panel Component | COMPLETED |
| IP-06 | History Panel Component | COMPLETED |
| IP-07 | Image View Component | COMPLETED |
| IP-08 | Editor Window Assembly | COMPLETED |
| IP-09 | Gallery Double Click And Opening | NOT_STARTED |
| IP-10 | Window Status Extension | COMPLETED |
| IP-11 | Project Commands For Tools And Filters | NOT_STARTED |

## Overall Progress

82%

## Notes

IP-01 is completed: `SideTabBar` with `SideTabButton`, demos, tests and the four tab icons. Verified by the pipeline;
the cloud session cannot build `app/ui` without a GitHub Packages token for PaneliumFX.

IP-02 is completed: the name of a history entry, the data kinds `filter` and `crop` and
`ProjectManager.addHistoryEntry`. `lib/model` and `lib/fx-model` are built and tested in the cloud session; the change
of one demo in `app/ui` is compiled by the pipeline only.

IP-03 is completed: the base of the image operations, the crop tool and `ImageToolPanel`, with demos and tests.
Verified by the pipeline only.

IP-04 is completed: the image filters with the negative filter on GPU and processor, `ImageFilterPanel` and the GPU
warning of the status bar. Verified by the pipeline only, the kernels on the software device PoCL.

IP-05 is completed: the empty `ImageAiPanel` with demo and test. Verified by the pipeline only.

IP-07 is completed: `ZoomImageView` with `ImageInteraction`, demo, tests and two screenshots. Verified by the
pipeline only.

IP-06 is completed: `ImageHistoryPanel` with type icon and name per version, newest first, demo, tests and a
screenshot. Each version is an `ImageHistoryItem` with its age; the clock lives in `lib/resources`. Verified by the
pipeline only. It does not wait for FP-006 (Project Thumbnails), which adds the
thumbnails afterwards.

IP-08 is completed: `ImageEditorWindow` with its view and view model, demo, tests and three screenshots. Verified by
the pipeline only.

IP-10 is completed, delivered with IP-08: the entry `imageEditorWindow` of the status file with bounds, maximized
state, three dividers, tab, zoom and open groups. Verified by the pipeline only.
