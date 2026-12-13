# AGENTS.md

Guidance for coding agents working in the RuneShare RuneLite plugin. `CLAUDE.md` imports
this file.

## Tests

Never run the plugin's tests: no `./gradlew test`, `./gradlew build` or
`./gradlew check`, and no `--tests` filter. Check that the code compiles with
`mise exec -- ./gradlew compileJava compileTestJava` instead, and leave running the
tests to the human.
