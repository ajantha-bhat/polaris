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
package org.apache.iceberg.view;

import java.io.IOException;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.polaris.iceberg.jackson3.IcebergJson;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.view.ViewHistoryEntryParser for Jackson 3.
class Jackson3ViewHistoryEntryParser {

  private Jackson3ViewHistoryEntryParser() {}

  static final String VERSION_ID = "version-id";
  static final String TIMESTAMP_MS = "timestamp-ms";

  static void toJson(ViewHistoryEntry entry, JsonGenerator generator) throws IOException {
    Preconditions.checkArgument(entry != null, "Invalid view history entry: null");
    generator.writeStartObject();
    generator.writeNumberProperty(TIMESTAMP_MS, entry.timestampMillis());
    generator.writeNumberProperty(VERSION_ID, entry.versionId());
    generator.writeEndObject();
  }

  static ViewHistoryEntry fromJson(JsonNode node) {
    Preconditions.checkArgument(node != null, "Cannot parse view history entry from null object");
    Preconditions.checkArgument(
        node.isObject(), "Cannot parse view history entry from non-object: %s", node);
    return ImmutableViewHistoryEntry.builder()
        .versionId(IcebergJson.getInt(VERSION_ID, node))
        .timestampMillis(IcebergJson.getLong(TIMESTAMP_MS, node))
        .build();
  }
}
