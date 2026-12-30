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

* Kotlin MUST ALWAYS be used
* Gradle MUST ALWAYS be used
* All changes to a single file MUST be applied in ONE single tool call
    * ALL changes to that file are collected first, then the file is written EXACTLY ONCE - with `Write` (full
      content) or with a SINGLE `Edit` call
    * FORBIDDEN: several `Edit` calls on the same file, "edit -> read -> edit again" cycles; a follow-up change
      is written as complete new content in one operation
    * The rule applies per file, NOT per task: several DIFFERENT files MAY be edited in parallel

## Current Time

* Production code MUST NEVER read the current time directly - `Instant.now()`, `LocalDateTime.now()`,
  `System.currentTimeMillis()` and every other reading of the wall clock
    * In every module the time ALWAYS comes from `AppClock.now()` of `lib/resources` (package
      `org.pcsoft.app.hocal.resources`)
    * The setter `AppClock.clock` is used by tests, demos and the screenshot tour ONLY (see the `testing` skill)

## Demos

* A demo shows REAL windows and REAL dialogs of the application ONLY
    * FORBIDDEN: a demo of a single component
    * FORBIDDEN: a window, a dialog or a control in a demo that rebuilds or repeats one of the application
* Details are in the "Demo" section of the `window` skill, which MUST be loaded before a demo is created or changed

## Building

* A build MUST always be performed with the Gradle task `build` after every change

## Testing

* Details are in the `testing` skill, which MUST be loaded before a test class is created or changed
