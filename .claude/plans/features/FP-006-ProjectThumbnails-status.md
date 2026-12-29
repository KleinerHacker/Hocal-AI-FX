# Feature Status: Project Thumbnails

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | Thumbnail Module | COMPLETED |
| IP-02 | Thumbnail Storage In Project File | COMPLETED |
| IP-03 | Project Manager Thumbnail Access | COMPLETED |
| IP-04 | Thumbnail Creation | COMPLETED |
| IP-06 | Thumbnail Types | COMPLETED |
| IP-05 | Thumbnails In Gallery And History | IN_PROGRESS |

## Overall Progress

83%

## Notes

IP-01 is completed: `lib/thumbnail` with the image creator and the memory cache. Verified by the pipeline only.

IP-02 is completed: the optional thumbnail per version in media store, reader and writer, and the report of the missing
ones. Verified by the pipeline only. The description of the file format in FP-001 is corrected when the feature is
completed.

IP-03 is completed: thumbnails are read through the `ProjectManager`, which lists the missing ones. Verified by the
pipeline only.

IP-04 is completed: every missing thumbnail is created on a background thread, which `lib/thumbnail` owns. Verified by
the pipeline only.

IP-06 is completed: every thumbnail has a kind, which `lib/model` stores with it; a new kind needs a creator and a
renderer only. Verified by the pipeline only.

FP-003 (Project File Operations), which this feature builds on, is completed. The last plan also needs the history list of FP-005.
