# Third-party notices: validator/htmlparser runtime source set

Upstream repository: https://github.com/validator/htmlparser
Pinned upstream commit: 67d4c9b2e1e149a24d7fdd561a9072cb418c6377
Runtime source subset: tools/native/htmlparser/source-files.txt (52 Java files total)

## Per-file license classification

- 48 Java files carry the upstream MIT license notice. Preserve each source file's complete copyright and MIT header and include the unmodified upstream `LICENSE.txt`.
- `src/nu/validator/htmlparser/impl/NamedCharacters.java` and `src/nu/validator/htmlparser/impl/NamedCharactersAccel.java` carry the WHATWG entity-table permission notice: "You are granted a license to use, reproduce and create derivative works of this document." Preserve both notices verbatim. Do not relabel these two files as MIT.
- `src/nu/validator/htmlparser/rewindable/Rewindable.java` and `src/nu/validator/htmlparser/rewindable/RewindableInputStream.java` carry the Thai Open Source Software Center Ltd BSD 3-Clause notice. Preserve both complete headers and disclaimers.

The reviewed inventory contains 52 files total: 48 MIT, 2 WHATWG-notice, and 2 BSD-3-Clause files. The source subset is test/feasibility-only. No upstream file is imported into the production application by this manifest. License classification is based on the individual file headers; it is not legal advice or a substitute for the complete source/dependency audit.
