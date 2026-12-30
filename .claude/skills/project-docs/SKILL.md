---
name: project-docs
description: Rules for KDoc, README, MkDocs under docs and CHANGELOG.md. Load after EVERY change to check and adjust the documentation, and before writing or editing README, MkDocs pages or the changelog.
---

# Documentation

* After EVERY change README, MkDocs, KDoc and CHANGELOG.md MUST be checked and adjusted if required

## KDoc

* EVERY public member in EVERY source file (except automatically generated source files) is to be documented with KDoc
* Test methods are documented as described in the `testing` skill

## README

* It MUST contain
    * a short outline of the "WHAT" of the project
    * instructions on how to check out, build and run the project, and on how to consume the artifacts
    * a list of the implemented and planned features with their state, EVERY feature as a bullet point
    * a reference to the MkDocs documentation (gh-pages), the API documentation and the licence report

## MkDocs

* MkDocs MUST be integrated under `docs` and contains only user information to interact with the public interface
  of the application
* Structure:
    * `docs/mkdocs.yml` - Root file
    * `docs/docs` - *.MD files
    * `docs/docs/assets` - Further asset files (MUST reside inside `docs_dir` so that MkDocs ships them)
    * `docs/docs/stylesheets` - Additional CSS files

## CHANGELOG.md

* It MUST be updated after a change with what an END USER of the application can see or notice, and ONLY that
    * FORBIDDEN entries: tests of any kind and their coverage, refactorings, renamings, moved code,
      build and CI changes, changes to the rules under `.claude`, changes to the documentation itself
    * If a change produces no such entry, the changelog MUST stay untouched - an entry MUST NOT be invented
* The prescribed format MUST be kept; new entries go under `[Unreleased]`
