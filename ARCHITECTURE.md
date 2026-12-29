# OIV Studio Architecture

## Existing v2.0 layers
- UI: Jetpack Compose screens and action editor.
- State: `OivViewModel`.
- Persistence: Room entities/DAO/database/repository.
- Package generation: `OivXmlGenerator` creates assembly.xml.
- Packaging: `OivPackager` streams assembly.xml and content files into an OIV ZIP.
- File access: Android Storage Access Framework (SAF), with imported content stored in app-private project directories.

## v2.1 RPF Target Explorer boundary
The explorer is a read-only subsystem:
- SAF document selection obtains a user-granted file descriptor.
- RPF parser reads header, TOC, and name table using positional reads.
- UI consumes immutable archive-entry models.
- Selecting an entry produces:
  - root archive path selected by the user (e.g. `androidf.rpf`);
  - nested archive chain (zero or more child RPF paths);
  - internal file/folder path in the deepest archive.
- The editor converts this result into its existing `archivePath` and `targetPath` fields.
- The OIV XML generator and packager remain separate from the reader.

## Parser constraints
- Initial parser target is GTA V RPF7.
- Existing GTA5 Tools parser supports NONE/OPEN TOC metadata and reports AES/NG encrypted TOCs unsupported.
- Encrypted entries must remain explicitly marked; no key is bundled.
- Nested compressed RPF children may require bounded temporary extraction; uncompressed children should use positional slices where safe.
- Parsing must validate counts, name-table limits, offsets, entry ranges, and directory cycles before exposing paths.

## Performance rules
- Do not load an entire RPF archive into a byte array.
- Read metadata with bounded positional reads.
- Extract nested compressed RPF only to a temporary cache file, with size limits and cleanup.
- Keep parsing off the main thread.
- UI list operations must be cancellable and avoid rescanning the archive on every recomposition.

## Integration boundary
The standalone OIV Target Explorer should expose a small result model rather than depend on GTA5 Tools activities, UI, or application state. Later integration can adapt the same core to GTA5 Tools' RPF browser.
