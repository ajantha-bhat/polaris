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
import java.util.List;
import java.util.Map;
import org.apache.iceberg.Jackson3SchemaParser;
import org.apache.iceberg.Schema;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.relocated.com.google.common.collect.ImmutableList;
import org.apache.iceberg.relocated.com.google.common.collect.ImmutableMap;
import org.apache.iceberg.relocated.com.google.common.collect.Lists;
import org.apache.polaris.iceberg.jackson3.IcebergJson;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.view.ViewMetadataParser for Jackson 3.
public class Jackson3ViewMetadataParser {

  static final String VIEW_UUID = "view-uuid";
  static final String FORMAT_VERSION = "format-version";
  static final String LOCATION = "location";
  static final String CURRENT_VERSION_ID = "current-version-id";
  static final String VERSIONS = "versions";
  static final String VERSION_LOG = "version-log";
  static final String PROPERTIES = "properties";
  static final String SCHEMAS = "schemas";

  private Jackson3ViewMetadataParser() {}

  public static void toJson(ViewMetadata metadata, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != metadata, "Invalid view metadata: null");

    gen.writeStartObject();

    gen.writeStringProperty(VIEW_UUID, metadata.uuid());
    gen.writeNumberProperty(FORMAT_VERSION, metadata.formatVersion());
    gen.writeStringProperty(LOCATION, metadata.location());
    if (!metadata.properties().isEmpty()) {
      IcebergJson.writeStringMap(PROPERTIES, metadata.properties(), gen);
    }

    gen.writeArrayPropertyStart(SCHEMAS);
    for (Schema schema : metadata.schemas()) {
      Jackson3SchemaParser.toJson(schema, gen);
    }
    gen.writeEndArray();

    gen.writeNumberProperty(CURRENT_VERSION_ID, metadata.currentVersionId());
    gen.writeArrayPropertyStart(VERSIONS);
    for (ViewVersion version : metadata.versions()) {
      Jackson3ViewVersionParser.toJson(version, gen);
    }
    gen.writeEndArray();

    gen.writeArrayPropertyStart(VERSION_LOG);
    for (ViewHistoryEntry viewHistoryEntry : metadata.history()) {
      Jackson3ViewHistoryEntryParser.toJson(viewHistoryEntry, gen);
    }
    gen.writeEndArray();

    gen.writeEndObject();
  }

  public static ViewMetadata fromJson(JsonNode json) {
    return fromJson(null, json);
  }

  public static ViewMetadata fromJson(String metadataLocation, JsonNode json) {
    Preconditions.checkArgument(json != null, "Cannot parse view metadata from null object");
    Preconditions.checkArgument(
        json.isObject(), "Cannot parse view metadata from non-object: %s", json);

    String uuid = IcebergJson.getString(VIEW_UUID, json);
    int formatVersion = IcebergJson.getInt(FORMAT_VERSION, json);
    String location = IcebergJson.getString(LOCATION, json);
    Map<String, String> properties =
        json.has(PROPERTIES) ? IcebergJson.getStringMap(PROPERTIES, json) : ImmutableMap.of();

    JsonNode schemasNode = IcebergJson.get(SCHEMAS, json);

    Preconditions.checkArgument(
        schemasNode.isArray(), "Cannot parse schemas from non-array: %s", schemasNode);
    List<Schema> schemas = Lists.newArrayListWithExpectedSize(schemasNode.size());

    for (JsonNode schemaNode : schemasNode) {
      schemas.add(Jackson3SchemaParser.fromJson(schemaNode));
    }

    int currentVersionId = IcebergJson.getInt(CURRENT_VERSION_ID, json);
    JsonNode versionsNode = IcebergJson.get(VERSIONS, json);
    Preconditions.checkArgument(
        versionsNode.isArray(), "Cannot parse versions from non-array: %s", versionsNode);
    List<ViewVersion> versions = Lists.newArrayListWithExpectedSize(versionsNode.size());
    for (JsonNode versionNode : versionsNode) {
      versions.add(Jackson3ViewVersionParser.fromJson(versionNode));
    }

    JsonNode versionLogNode = IcebergJson.get(VERSION_LOG, json);
    Preconditions.checkArgument(
        versionLogNode.isArray(), "Cannot parse version-log from non-array: %s", versionLogNode);
    List<ViewHistoryEntry> historyEntries =
        Lists.newArrayListWithExpectedSize(versionLogNode.size());
    for (JsonNode vLog : versionLogNode) {
      historyEntries.add(Jackson3ViewHistoryEntryParser.fromJson(vLog));
    }

    return ImmutableViewMetadata.of(
        uuid,
        formatVersion,
        location,
        schemas,
        currentVersionId,
        versions,
        historyEntries,
        properties,
        ImmutableList.of(),
        metadataLocation);
  }
}
