# Global Rules

* NEVER EVER save memories!!!
* ONLY the top-level session ("main", never a subagent) MAY start an agent, of any `subagent_type` including
  "fork" and remote/isolated ones; the chain is limited to a DEPTH of one. Resuming a running agent via
  SendMessage is not creation and stays allowed
* Run tasks ALWAYS with the FULL QUALIFIED Gradle task path (`:app:hocal-ui:build`)

## Skills

* The skills carry binding rules. EVERY skill whose description names the situation at hand MUST be loaded BEFORE the
  work starts, for a small change as well; several apply at the same time (`ui-architecture` and `window`)

## Concurrency

* Concurrent or long-running processes (e.g. `build`, `test`, `integrationTest`, `koverXmlReport`) MUST ALWAYS be
  executed through an agent, NOT through a background command of the shell; only the result is reported

## Language

* Console and CLI output, plans printed on the console included: ALWAYS GERMAN
* Files: ALWAYS ENGLISH
  * Exception: implementation plans in `.claude/plans/implementation` are GERMAN
