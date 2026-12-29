# RPF Target Explorer — v2.1 Design

## User flow
1. In the OIV action editor, choose the game-side root archive path (for example `update\\update.rpf` or `androidf.rpf`).
2. Tap Browse RPF and select the corresponding local RPF file through Android SAF.
3. Browse folders in the selected archive.
4. Tap a nested `.rpf` entry to enter that archive.
5. Select a file to use its internal path as the OIV target.
6. The editor stores the root archive plus nested archive chain in `archivePath`, separated by `|`, and stores only the path inside the deepest archive in `targetPath`.

## Example
Selected root archive target:
`androidf.rpf`

Nested archive entry:
`levels/gta5/props/vegetation/v_bush.rpf`

Selected file:
`creator_bushes.ytd`

OIV fields:
- archivePath: `androidf.rpf|levels\\gta5\\props\\vegetation\\v_bush.rpf`
- targetPath: `creator_bushes.ytd`

The XML generator remains responsible for the leading backslash in the final `<add>` destination.

## Scope boundaries
- Browser is read-only.
- It does not extract regular mod assets or rebuild/write the source archive.
- The user still imports the replacement asset through the existing file/folder import workflow.
- The root game-side archive target must be explicitly selected/confirmed; a local SAF filename alone is not enough to infer a path such as `update\\update.rpf`.
- Nested child archives are only opened when their RPF7 payload can be safely read.

## Error handling
- Invalid/corrupt RPF: show parser error and keep current OIV fields unchanged.
- AES/NG encrypted TOC: explain that table encryption is unsupported.
- Encrypted nested RPF entry: do not attempt bypass; report unsupported.
- Encrypted regular file: mark it as encrypted; selection may still be allowed as a replace destination only if target semantics are confirmed, but never claim its content can be previewed.
- Unsupported RPF version: show the detected format and stop.
- SAF access denied or descriptor size unavailable: ask the user to reselect a locally accessible file.

## Implementation status
- [x] Read-only RPF7 parser ported into `com.example.rpf`.
- [x] SAF-backed browse engine foundation.
- [x] Canonical path helper and unit tests.
- [ ] Compose browser UI and navigation.
- [ ] Wire browser selection into `ActionEditorSheet`.
- [ ] Add test fixtures for root and nested RPF archives.
- [ ] Run CI and verify on Android device.
