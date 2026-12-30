/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

plugins { id("polaris-client") }

checkstyle {
  configProperties =
    mapOf(
      "org.checkstyle.google.suppressionfilter.config" to
        project.file("checkstyle_suppressions.xml").absolutePath,
    )
}

// Use the same release for the implementation and its registration contract test.
val icebergRelease = libs.versions.iceberg.get()

require(Regex("""\d+\.\d+\.\d+""").matches(icebergRelease)) {
  "Iceberg REST compatibility must be checked against a released Iceberg version: $icebergRelease"
}

dependencies {
  implementation(platform(libs.iceberg.bom))
  implementation("org.apache.iceberg:iceberg-api") { version { strictly(icebergRelease) } }
  implementation("org.apache.iceberg:iceberg-core") { version { strictly(icebergRelease) } }

  implementation("org.apache.iceberg:iceberg-bundled-guava") {
    version { strictly(icebergRelease) }
  }
  implementation(libs.slf4j.api)

  api(platform(libs.jackson3.bom))
  api("tools.jackson.core:jackson-databind")
  implementation("tools.jackson.core:jackson-core")

  // The released Jackson 2 REST mapper is the interoperability reference in tests only.
  testImplementation(platform(libs.jackson.bom))
  testImplementation("com.fasterxml.jackson.core:jackson-core")
  testImplementation("com.fasterxml.jackson.core:jackson-databind")
  testImplementation(platform(libs.junit.bom))
  testImplementation("org.junit.jupiter:junit-jupiter")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")

  // Compare ported classes to the sources from the same release as the binary.
  testRuntimeOnly("org.apache.iceberg:iceberg-core:$icebergRelease:sources") {
    isTransitive = false
  }
}

tasks.test { systemProperty("polaris.iceberg.release", icebergRelease) }
