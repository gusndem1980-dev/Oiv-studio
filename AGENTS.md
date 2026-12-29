# Development Rules

- Work on `development/v2.1` unless the user explicitly authorizes another branch.
- Keep `main` and `development/v2.0` as stable baselines. Do not merge v2.1 automatically.
- Keep OIV Studio standalone during this phase. Do not modify GTA5 Tools from this repository task.
- Preserve v2.0 package generation, source naming, target path semantics, and OIV 2.0/2.1/2.2 compatibility.
- RPF Target Explorer is read-only. Never mutate the selected source archive.
- Do not bundle game keys or attempt to bypass AES/NG encryption.
- Keep large archive reads positional/streamed; do not load full RPF payloads into memory.
- Validate all archive entry counts, offsets, names, directory ranges, nested archive sizes, and path traversal before exposing paths.
- Run `./gradlew :app:testDebugUnitTest` and build debug/optimized APKs after source changes.
- Do not claim device or Fuzzy in-game compatibility until the user tests the APK.
- Never commit keystores, passwords, signing files, private environment files, or generated release credentials.
- Update `PROJECT_STATE.md`, `ROADMAP.md`, and `TEST_RESULTS.md` at meaningful milestones.
