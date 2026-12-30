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
package org.apache.polaris.iceberg.jackson3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class IcebergReleaseTest {
  @Test
  void reviewedSourcesMatchPolarisRelease() throws Exception {
    var changes = ReleaseSources.changes(System.getProperty("polaris.iceberg.release", "unknown"));
    assertTrue(changes.isEmpty(), () -> "Review Iceberg parser changes before updating " + changes);
  }

  @Test
  void matchesReleasedRestRegistrations() throws IOException {
    String source = ReleaseSources.read("org/apache/iceberg/rest/RESTSerializers.java");
    var registered = new IcebergJackson3Module().registeredTypes();
    var mapped =
        registered.stream().map(Class::getName).collect(Collectors.toCollection(TreeSet::new));
    assertEquals(registered.size(), mapped.size(), "Duplicate binding");
    assertEquals(registrations(source, "addSerializer"), mapped, "Review Iceberg serializers");
    assertEquals(registrations(source, "addDeserializer"), mapped, "Review Iceberg deserializers");
  }

  private static Set<String> registrations(String source, String method) {
    var calls =
        Pattern.compile("\\." + method + "\\s*\\(\\s*([\\w.]+)\\.class\\s*,").matcher(source);
    Set<String> names = new TreeSet<>();
    while (calls.find()) {
      String name = calls.group(1);
      if (!name.contains(".")) {
        var imported = Pattern.compile("import ([\\w.]+\\." + name + ");").matcher(source);
        name = imported.find() ? imported.group(1) : "org.apache.iceberg.rest." + name;
      }
      names.add(name);
    }
    return names;
  }
}
