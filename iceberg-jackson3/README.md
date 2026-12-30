<!--
 Licensed to the Apache Software Foundation (ASF) under one or more contributor
 license agreements. See the NOTICE file distributed with this work for
 additional information regarding copyright ownership. The ASF licenses this file
 to you under the Apache License, Version 2.0 (the "License"). You may obtain a
 copy of the License at http://www.apache.org/licenses/LICENSE-2.0
 Unless required by applicable law or agreed to in writing, software distributed
 under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR
 CONDITIONS OF ANY KIND, either express or implied. See the License for the
 specific language governing permissions and limitations under the License.
-->

# Iceberg REST codecs for Jackson 3

This internal Polaris module implements the JSON bindings in Iceberg's
[released REST registry](https://github.com/apache/iceberg/blob/apache-iceberg-1.12.0/core/src/main/java/org/apache/iceberg/rest/RESTSerializers.java).
The initial port covers 36 model types in both directions, including concrete
immutable implementations. Iceberg supplies the models. Polaris maintains
the Jackson 3 parser code and its registration.

`IcebergJackson3Module` writes directly to the caller's Jackson 3 generator.
A deserializer reads the current JSON value into a Jackson 3 tree and passes
it to the corresponding parser. For scan results, set reader attributes
`specsById` and `caseSensitive` or supply injectable values under those names.
The scan task constructor requires two strings for the schema and spec, which
the port writes using Jackson 3.

The tests use Iceberg's released Jackson 2 mapper as a compatibility reference.
Iceberg continues to read and write metadata files with its own mapper.

## Server integration

The Quarkus 4 mapper customizer installs the Iceberg and management modules.
The factory customizer applies the HTTP request limit to the JSON reader.
Bound partition specs on responses use public partition fields directly.
Incoming unbound fields use the released Iceberg construction semantics.

The service test `IcebergRestMetadataTest` builds the mapper using the same
customizers. It applies a schema change, partition spec, sort order and snapshot
to table metadata, writes and reads local files using Iceberg, and checks the
REST response with an Iceberg client mapper. A full server run is needed to
verify CDI, HTTP error handling, and class loading.

Some models require package-private constructors or protected methods. For
example, the table metadata parser constructs TableMetadata directly, and
PolarisScanResponseAccess reads the protected scan specs. Those classes share
Iceberg packages and have distinct names. This is an intentional internal
bridge, not a public extension point. Verify that the classes and Iceberg load
together in Quarkus dev mode and packaged builds; different class loaders can
cause IllegalAccessError even when package names match. The module test also
asserts that the bridge and Iceberg classes use the same runtime class loader.

The runtime service declares the bridge, Iceberg production and test artifacts,
Jackson 2, Jackson 3 and Hadoop client artifacts as one parent-first Quarkus
class-loading group in its test-only resource. Keep that group together when
upgrading dependencies: making only the bridge or Iceberg parent-first changes
the original IllegalAccessError into a VerifyError/LinkageError because their
transitive types are then defined by different loaders. The `tests` classifiers
are required too; Iceberg's view test helpers otherwise split from the
production classes and fail with `IllegalAccessError`. The packaged runner does
not use this test override; it stays on its normal single application
classloader so legacy Jackson 2 types remain visible to existing runtime
integrations.

Quarkus 4.0.2.1 manages Jackson 3.1.x, while Polaris explicitly retains its
released Jackson 3.3.1 BOM. The resolved dependency graph and the packaged
Quarkus build must be checked whenever either version changes; do not silently
downgrade the Jackson BOM.

## Upgrading Iceberg

1. Change the Polaris version catalog only when Polaris adopts a new Iceberg
   release. This module uses that exact release for iceberg-api, iceberg-core,
   iceberg-bundled-guava and the test sources JAR. The build rejects snapshots.
2. Run the tests below. IcebergReleaseTest checks the release, the reviewed
   sources and both registration lists. A missing source may indicate a rename
   or removal. The registration check assumes direct calls to addSerializer and
   addDeserializer in RESTSerializers.
3. Compare changed files between the two released versions. Review wire format,
   validation, defaults, new parser dependencies and package-private model APIs.
   Port relevant changes and add compatibility fixtures. Include any newly
   required sources in the manifest. Formatting-only changes also trigger review.
4. Update the release and reviewed hashes in
   `src/test/resources/iceberg-codecs.properties`. Each key is the fully
   qualified upstream class name. The value is SHA-256 of the UTF-8 source
   with CRLF converted to LF. The failure message includes the new hashes.
   Run both test suites again. Only changed behavior requires a parser edit.

```sh
./gradlew :polaris-iceberg-jackson3:test
./gradlew :polaris-runtime-service:test --tests '*ManagementJackson3ModuleTest' --tests '*IcebergRestMetadataTest' --tests '*ExceptionMapperTest'
```
