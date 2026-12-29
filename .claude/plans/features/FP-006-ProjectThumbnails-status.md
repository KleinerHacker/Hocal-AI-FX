# Feature Status: Project Thumbnails

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | Thumbnail Module | COMPLETED |
| IP-02 | Thumbnail Storage In Project File | COMPLETED |
| IP-03 | Project Manager Thumbnail Access | NOT_STARTED |
| IP-04 | Thumbnail Creation | NOT_STARTED |
| IP-05 | Thumbnails In Gallery And History | NOT_STARTED |

## Overall Progress

40%

## Notes

IP-01 is completed: `lib/thumbnail` with the image creator and the memory cache. Verified by the pipeline only.

IP-02 is completed: the optional thumbnail per version in media store, reader and writer, and the report of the missing
ones. Verified by the pipeline only. The description of the file format in FP-001 is corrected when the feature is
completed.

FP-003 (Project File Operations), which this feature builds on, is completed. The last plan also needs the history list of FP-005.
