---
name: development
---

# Development

## Planning

* BEFORE every change the user is asked whether a plan is created; if so, a switch to plan mode MUST happen
    * Exception: the release preparation (`/release`) runs outside of any plan
* A plan is written in GERMAN - file and console, every heading and bullet
* A plan consists of bullet points ONLY
    * FORBIDDEN: prose and the sections "Context", "Background", "Summary", "Overview", "Rationale", "Trade-offs"
* Each implementation task has at most 10 bullets of at most 20 words; a bullet says WHAT is done, NOT WHY
* Before leaving plan mode the plan MUST be checked against ALL rules above
* A plan is written to `.claude/plans/implementation/<Name>.md`
    * No status file per implementation plan - progress is ticked off inside the plan file
* Restarting a plan after an interruption: plan mode MUST be entered, the remaining items are laid out again

### Finishing a plan

* In the same change set as its last task, EXACTLY `<Name>.md` of the finished plan is removed with `git rm`
    * FORBIDDEN: emptying the directory, removing a plan that is not finished yet
* Before the removal
    * The feature status file records the plan as `COMPLETED`
    * The Feature Plan is ticked off in EVERY place that names the plan: plan table, heading of its section,
      dependency graph, list of completed plans - the status file alone is NOT enough
    * Its section says what was really built where it differs from the plan
* If it was the LAST plan of its feature, "Feature Completion" of `.claude/commands/feature-plan.md` applies in the
  same change set
* References to implementation plans: see "References To Implementation Plans" in `.claude/commands/feature-plan.md`

## Implementation

* Kotlin and Gradle MUST ALWAYS be used
* After every change the Gradle task `build` MUST be performed
    * Exception: a change of files under `.claude` ONLY needs no build
* All changes to a single file MUST be collected first and applied in ONE single tool call (`Write` or one `Edit`)
    * FORBIDDEN: several `Edit` calls on the same file, "edit -> read -> edit again" cycles
    * The rule applies per file: several DIFFERENT files MAY be edited in parallel
* The design and architecture of the templates a skill bundles under `templates/` MUST be adopted; names and content are
  replaced
    * The templates omit the license header; EVERY real source file carries it

## Dependencies

* Before a new dependency is added, you MUST ask the user first
* If a Gradle task reports a missing licence in the allowed part, you MUST ask the user to add it

## Current Time

* Production code MUST NEVER read the current time directly - `Instant.now()`, `LocalDateTime.now()`,
  `System.currentTimeMillis()` and every other reading of the wall clock
    * In every module the time ALWAYS comes from `AppClock.now()` of `lib/resources` (package
      `org.pcsoft.app.hocal.resources`)
    * The setter `AppClock.clock` is used by tests, demos and the screenshot tour ONLY (see the `testing` skill)
