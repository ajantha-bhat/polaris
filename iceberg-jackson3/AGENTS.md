<!--
 Licensed to the Apache Software Foundation (ASF) under one or more contributor
 license agreements. See the NOTICE file distributed with this work for
 additional information regarding copyright ownership. The ASF licenses this
 file to you under the Apache License, Version 2.0 (the "License"); you may not
 use this file except in compliance with the License. You may obtain a copy of
 the License at

   http://www.apache.org/licenses/LICENSE-2.0

 Unless required by applicable law or agreed to in writing, software distributed
 under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR
 CONDITIONS OF ANY KIND, either express or implied. See the License for the
 specific language governing permissions and limitations under the License.
-->

# Iceberg Jackson 3 maintenance instructions

These instructions supplement the repository-level `AGENTS.md` for changes in
this module.

## Baseline

- Iceberg release: `1.12.0`
- Polaris baseline commit: `2808f09b12e2be0226567db641a73cd4233001f9`

The baseline commit contains the complete Jackson 3 codec port, its release
source fingerprints, and the REST registration checks. Treat it as the last
reviewed synchronization point between this module and Iceberg.

This module intentionally contains a small split-package bridge under
`org.apache.iceberg.*`. Iceberg 1.12.0 exposes some metadata constructors and
REST response accessors as package-private or protected. The bridge is required
to preserve the released behavior while writing Jackson 3 bindings. Do not
replace it with reflection or duplicate validation at call sites. Prefer a
future upstream Iceberg public API when one becomes available.

## Before changing the port

1. Inspect commits after the baseline for Iceberg-related changes:

   ```sh
   git log --oneline 2808f09b12e2be0226567db641a73cd4233001f9..HEAD \
     -- iceberg-jackson3 gradle/libs.versions.toml
   git diff 2808f09b12e2be0226567db641a73cd4233001f9..HEAD \
     -- gradle/libs.versions.toml iceberg-jackson3
   ```

2. Check whether `libs.versions.iceberg` changed. If it did not change, still
   inspect the Iceberg REST registrations and the module diff. A new REST model,
   parser, metadata field, table-format feature, or v4 behavior may require a
   port even when the version catalog was changed in a separate commit.
3. Compare the old and new released Iceberg sources, especially:
   `RESTSerializers`, `TableMetadataParser`, metadata updates, snapshot refs,
   statistics and partition statistics, REST requests/responses, views, and
   metrics. Look for newly added `*Parser.java` sources and new
   `format-version` branches; do not assume a parser is complete because the
   class name already exists in this module.
4. Port relevant parser and registration changes, preserve Iceberg's wire
   format and validation semantics, add fixtures for new behavior, and update
   `src/test/resources/iceberg-codecs.properties` for every reviewed upstream
   source. The registration test must continue to fail when a new REST binding
   is missing.
5. Run the module checks and the runtime packaging check below. The packaging
   check is important because the bridge relies on Iceberg classes and Polaris
   classes being loaded by the same runtime class loader.

`IcebergReleaseTest` verifies the exact Iceberg release, reviewed source
fingerprints, and serializer/deserializer registration coverage. After a
completed resynchronization, update the baseline commit above to the commit
that contains the reviewed parser port.

If the baseline commit is unavailable after a squash merge, derive the
replacement with:

```sh
git log -1 --format=%H -- iceberg-jackson3/src/test/resources/iceberg-codecs.properties
```

Use that commit as the new synchronization point instead of failing because an
old branch-only SHA no longer exists.

## Validation commands

```sh
./gradlew :polaris-iceberg-jackson3:check
./gradlew :polaris-runtime-service:test \
  --tests '*ManagementJackson3ModuleTest' \
  --tests '*IcebergRestMetadataTest' \
  --tests '*ExceptionMapperTest'
./gradlew :polaris-runtime-service:quarkusBuild
```

When the checkout path contains spaces, run the Gradle commands from a
path-safe checkout or worktree because the repository's OpenAPI generator may
reject those paths as URIs.

## Prompt template

Use this prompt when assigning a future Iceberg Jackson 3 update:

```text
Read iceberg-jackson3/AGENTS.md before changing anything.

Inspect the last synchronization commit and compare every commit after it that
touches iceberg-jackson3 or gradle/libs.versions.toml. Check the Iceberg release
version, RESTSerializers registrations, all relevant upstream *Parser.java
sources, metadata format-version changes, and new REST/view/metrics models.

Update the Jackson 3 parsers, registrations, fixtures, and
iceberg-codecs.properties only where the released Iceberg behavior requires it.
Run :polaris-iceberg-jackson3:check, the focused runtime Jackson tests, and
:polaris-runtime-service:quarkusBuild. Update the synchronization commit in
iceberg-jackson3/AGENTS.md after the reviewed parser port is committed.
```
