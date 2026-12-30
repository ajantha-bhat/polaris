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
package org.apache.iceberg;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.Map;
import org.apache.iceberg.encryption.BaseEncryptedKey;
import org.apache.iceberg.encryption.EncryptedKey;
import org.apache.iceberg.relocated.com.google.common.collect.ImmutableMap;
import org.apache.iceberg.util.ByteBuffers;
import org.apache.polaris.iceberg.jackson3.IcebergJson;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.EncryptedKeyParser for Jackson 3.
public class Jackson3EncryptedKeyParser {
  private Jackson3EncryptedKeyParser() {}

  private static final String KEY_ID = "key-id";
  private static final String KEY_METADATA = "encrypted-key-metadata";
  private static final String ENCRYPTED_BY_ID = "encrypted-by-id";
  private static final String PROPERTIES = "properties";

  static void toJson(EncryptedKey key, JsonGenerator generator) throws IOException {
    generator.writeStartObject();

    generator.writeStringProperty(KEY_ID, key.keyId());
    generator.writeStringProperty(
        KEY_METADATA,
        Base64.getEncoder().encodeToString(ByteBuffers.toByteArray(key.encryptedKeyMetadata())));

    IcebergJson.writeStringFieldIfPresent(ENCRYPTED_BY_ID, key.encryptedById(), generator);

    if (key.properties() != null && !key.properties().isEmpty()) {
      IcebergJson.writeStringMap(PROPERTIES, key.properties(), generator);
    }

    generator.writeEndObject();
  }

  static EncryptedKey fromJson(JsonNode node) {
    String keyId = IcebergJson.getString(KEY_ID, node);
    ByteBuffer keyMetadata =
        ByteBuffer.wrap(Base64.getDecoder().decode(IcebergJson.getString(KEY_METADATA, node)));
    String encryptedById = IcebergJson.getStringOrNull(ENCRYPTED_BY_ID, node);

    Map<String, String> properties;
    if (node.has(PROPERTIES)) {
      properties = IcebergJson.getStringMap(PROPERTIES, node);
    } else {
      properties = ImmutableMap.of();
    }

    return new BaseEncryptedKey(keyId, keyMetadata, encryptedById, properties);
  }
}
