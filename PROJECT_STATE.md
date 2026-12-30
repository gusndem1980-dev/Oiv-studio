# OIV Studio — Project State

## Current baseline
- Stable release: v2.0
- Application ID: `com.gusndem.oivstudio`
- Package version formats: 2.0, 2.1, 2.2
- Stable branch: `main`
- Development baseline: `development/v2.0`
- Current development branch: `development/v2.1`
- APK baseline reported by device testing: optimized ~3 MB, debug ~20 MB.

## v2.1 objective
Improve OIV Studio as an independent Android OIV package creator before any code is moved into GTA5 Tools.

## First feature
Read-only RPF Target Explorer:
- Open a user-selected GTA V RPF archive through Android Storage Access Framework.
- Browse directories and files.
- Support nested RPF navigation where the archive format and payload are readable.
- Return an archive chain and internal target path to the OIV action editor.
- Never write to or modify the selected RPF.

## Compatibility and safety boundaries
- Keep v2.0 behavior and OIV XML generation intact.
- Do not modify the GTA5 Tools repository during standalone OIV development.
- Do not bundle game encryption keys or attempt to bypass NG encryption.
- RPF7 TOC parsing from the current GTA5 Tools engine accepts NONE/OPEN tables; AES/NG-encrypted TOCs are reported unsupported.
- Encrypted individual entries remain marked/blocked according to parser capabilities.
- Keep release signing secrets out of source and commit history.

## Current status
- RPF parser, SAF browse engine, Compose dialog, and action-editor callback are implemented on v2.1.
- User device test: RPF browsing works, but selecting a destination failed. M12 fix removes the silent blank-root selection gate, suggests an editable root path, confirms the selected target, and routes single-file versus folder/batch targets correctly. Retest pending.
- CI unit tests passed and Debug APK assembled successfully on commit `06e3471`; optimized APK build was still running at last check.
- [x] Created isolated branch `development/v2.1` from `development/v2.0`.
- [x] Audited OIV package builder and XML generator.
- [x] Located existing read-only RPF7 parsing and nested-target scanning code in GTA5 Tools.
- [x] Port and isolate RPF7 read-only parser for OIV Studio.
- [x] Implement SAF-backed RPF browser UI.
- [x] Connect selected archive chain and target to OIV action editor.
- [x] Add path unit tests and CI unit-test step; RPF fixture/instrumentation tests remain pending.
- [ ] Optimize import/export memory and IO after profiling.
- [ ] Device and Fuzzy installer regression tests.

## Branch protection
Do not commit v2.1 work to `main` or `development/v2.0`.
