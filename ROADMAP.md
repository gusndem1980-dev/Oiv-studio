# OIV Studio v2.1 Roadmap

## M11 — Baseline and architecture
- Preserve v2.0 as the known-good release.
- Add project state, architecture, roadmap, and test records.
- Keep standalone app independent from GTA5 Tools.

## M12 — RPF Target Explorer
1. Port a read-only RPF7 metadata parser from the user's GTA5 Tools codebase.
2. Use Android SAF to open a selected archive without copying large root archives into memory.
3. Browse directories/files with folder-first sorting and search.
4. Browse nested RPF children where supported.
5. Return the selected archive chain and target path to the OIV editor.
6. Clearly report unsupported encrypted TOCs, unsupported formats, corrupt archives, and inaccessible nested children.
7. Retest the M12 selection fix on device: exact single-file target, multi-file destination folder, nested archive navigation and confirmation. Do not advance to M13 until these pass.

## M13 — Package Validator
- Validate source files exist and are unique.
- Validate target paths and nested archive chains.
- Detect duplicate destinations and missing payloads.
- Check generated XML structure and package ZIP entries before export.
- Provide actionable errors without silently changing target paths.

## M14 — Project Templates and Reuse
- Save reusable package layouts.
- Duplicate projects without losing imported assets.
- Add recent/favorite archive targets only after target explorer is stable.

## M15 — Performance and reliability
- Profile import/export with large files and large folders.
- Stream all content; avoid loading full payloads into RAM.
- Avoid repeated file copies and duplicate hashing.
- Add cancellation and progress reporting for long operations.
- Measure APK size and memory before/after each change.

## M16 — Integration readiness for GTA5 Tools
- Keep the OIV core modular and independently testable.
- Prepare a documented integration boundary/API.
- Do not copy into GTA5 Tools until the standalone feature set passes device tests and Fuzzy in-game installation tests.

## Release policy
- v2.0 remains the stable release.
- v2.1 work stays on `development/v2.1`.
- No release signing or publishing from a development branch until explicitly approved.
