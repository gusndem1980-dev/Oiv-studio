# OIV Studio Test Results

## Stable v2.0 baseline (user-reported)
- Single file import: passed.
- Multiple file import: passed.
- Folder import: passed.
- Automatic source folders (mods, mods2, ...): passed.
- Automatic target path behavior: passed.
- Nested RPF XML generation: passed.
- OIV export: passed.
- Fuzzy installer / GTA V in-game file visibility: passed for tested packages.
- Optimized APK (R8 + resource shrinking): ~3 MB and user-reported normal operation.
- Debug APK: ~20 MB.

## v2.1
- User device test (2026-12-30): RPF browsing passed; selecting a destination failed.
- Source fix: explicit target selection confirmation, editable suggested game archive path, exact destination for one imported file, folder destination for batch/folder imports, metadata-only selection of encrypted entries. No archive writes or decryption.
- Added unit tests for root suggestions and single/batch target mapping. CI and device retest pending.

## Required RPF Target Explorer tests
- Valid unencrypted RPF7 root archive.
- Empty archive / malformed header.
- Corrupt TOC and out-of-range entries.
- Large TOC and many entries.
- Folder navigation and search.
- Root file target selection.
- Nested uncompressed RPF.
- Nested compressed RPF.
- Missing or non-RPF nested child.
- AES/NG-encrypted TOC is rejected with a clear message.
- Per-entry encrypted files are visibly marked and not falsely advertised as readable.
- Cancel SAF picker and revoke/unavailable URI handling.
- No writes or mutations to the source archive.

## Regression tests
- Existing v2.0 OIV generation fixtures remain byte/structure compatible.
- Package version 2.0, 2.1, and 2.2 still generate.
- Duplicate source naming and duplicate target warnings remain correct.
- Fuzzy installer and GTA V in-game regression tests after device build.
