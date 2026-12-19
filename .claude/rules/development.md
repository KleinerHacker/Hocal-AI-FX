---
name: development
---

# Development

## Planning

* EACH plan MUST be created for EVERY change, ALWAYS ask the user to create a plan or not
    * A switch to plan mode MUST happen
* EACH PLAN MUST ALWAYS be written in GERMAN - both the plan file and the console output
    * This applies to headings, bullet points and every other text of the plan
* EACH PLAN MUST NOT contain a summary or explanation of the changes
    * FORBIDDEN sections: "Context", "Background", "Summary", "Overview", "Rationale", "Trade-offs"
    * FORBIDDEN: prose paragraphs of any kind - the plan consists of bullet points ONLY
* EACH implementation tasks MUST be explained in short bullet points with no more than 20 words per bullet and a maximum of 10 bullets per task
    * A bullet describes WHAT is done, NOT WHY
* Before leaving plan mode the plan MUST be checked against ALL rules above
* EACH plan MUST be written into the local `.claude/plans/implementation` directory
    * Naming scheme:
        * Plan: `<Name>.md`
    * No separate status file is kept for an implementation plan - progress is tracked inside the
      plan file itself (e.g. by ticking off its bullet points)
* When restarting an existing plan after an interruption, plan mode MUST be entered
    * The remaining items are laid out again according to the prescribed scheme
* As soon as a plan is finished, its file MUST be removed from
  `.claude/plans/implementation` immediately, with `git rm`
    * Removed is EXACTLY `<Name>.md` of the finished plan
    * FORBIDDEN: emptying the directory - every other plan file stays untouched
    * FORBIDDEN: removing a plan that is not finished yet
    * The removal happens in the same change set as the last task of the plan
    * The feature status file records the plan as `COMPLETED` before the plan file is removed
    * The FEATURE PLAN itself MUST be ticked off in the SAME change set - the feature status file
      alone is NOT enough
        * EVERY place the feature plan names the finished plan gets its completion mark: the plan
          table, the heading of its own section, the dependency graph and the list of completed
          plans
        * The section of the finished plan MUST say what was really built where it differs from
          what was planned - a moved module boundary, a widened constant, a changed order
        * FORBIDDEN: removing the plan files while the feature plan still shows the plan as open
    * If the finished plan was the LAST implementation plan of its feature plan, the section
      "Feature Completion" of `.claude/commands/feature-plan.md` applies in the SAME change set: the
      feature plan is rewritten in compressed form, the feature status file and all remaining plan
      files of the feature are removed, the feature plan itself is moved to `.claude/rules/feature/`
      and referenced in `.claude/rules/features.md`

## References To Implementation Plans

* Implementation plans are temporary - their IDs (`IP-01`), names and file paths mean nothing once the
  plan file is gone
* A reference to an implementation plan is allowed ONLY inside the plan files of its own feature: the
  Feature Plan in progress, its status file, its overview file and its implementation plans
* FORBIDDEN in code: comments, KDoc, identifiers, test names, resources and build files - and likewise
  in README, MkDocs, CHANGELOG, rules and skills
* FORBIDDEN in other features: their Feature Plans, status files, overview files and implementation plans
* A reference from outside names the feature number (`FP-001`) or the thing itself (class, module,
  format)
* A completed Feature Plan names no implementation plan at all

## Implementation

* Kotlin MUST ALWAYS be used
* Gradle MUST ALWAYS be used

* All changes to a single file MUST be applied in ONE single tool call
    * Before editing, ALL required changes to that file MUST be collected and planned completely
    * Then the file is written EXACTLY ONCE - with the `Write` tool (full content) or with a
      SINGLE `Edit` call
    * FORBIDDEN: several `Edit` calls on the same file, one after another, for the same change
    * FORBIDDEN: incremental "edit -> read -> edit again" cycles on the same file
    * If a change to file A reveals a follow-up change in file A, the file MUST NOT be patched
      again - the complete new content MUST be written in one operation instead
    * This rule applies per file, NOT per task: several DIFFERENT files MAY be edited in
      parallel, each with exactly one call

## Current Time

* Production code MUST NEVER read the current time directly - `Instant.now()`, `LocalDateTime.now()`,
  `System.currentTimeMillis()` and every other reading of the wall clock
    * In `lib/model` the current time is ALWAYS taken from `AppClock.now()`
      (package `org.pcsoft.app.hocal.model.internal`)
    * `AppClock` stays `internal`; the setter of `AppClock.clock` is used by tests ONLY
    * Another module that needs the current time cannot reach `AppClock` - the user MUST be asked how it gets it
* Tests fix the time through the same `AppClock`, see the `testing` skill

## Building

* A build MUST always be performed with the Gradle target `build` after every change

## Testing

* Details are in the `testing` skill, which MUST be loaded before a test class is created or changed
