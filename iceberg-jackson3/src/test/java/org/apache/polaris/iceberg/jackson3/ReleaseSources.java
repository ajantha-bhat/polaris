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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/** Compare the reviewed parser inputs with the exact release on the test classpath. */
final class ReleaseSources {
  private ReleaseSources() {}

  static String read(String path) throws IOException {
    try (var input = ReleaseSources.class.getResourceAsStream("/" + path)) {
      if (input == null) {
        throw new IOException("Missing Iceberg source or manifest: " + path);
      }
      return new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
  }

  static Map<String, String> changes(String release) throws IOException, NoSuchAlgorithmException {
    Properties pins = new Properties();
    pins.load(new java.io.StringReader(read("iceberg-codecs.properties")));
    Map<String, String> changes = new TreeMap<>();
    if (!release.equals(pins.remove("release"))) {
      changes.put("release", release);
    }
    if (pins.isEmpty()) {
      throw new IOException("Missing Iceberg source fingerprints");
    }
    var sha256 = MessageDigest.getInstance("SHA-256");
    for (String type : pins.stringPropertyNames()) {
      String source = read(type.replace('.', '/') + ".java");
      String actual =
          HexFormat.of().formatHex(sha256.digest(source.getBytes(StandardCharsets.UTF_8)));
      if (!actual.equals(pins.getProperty(type))) {
        changes.put(type, actual);
      }
    }
    return changes;
  }
}
