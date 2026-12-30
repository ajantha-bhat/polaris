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
import java.util.List;
import java.util.Map;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.relocated.com.google.common.collect.ImmutableList;
import org.apache.iceberg.relocated.com.google.common.collect.ImmutableMap;
import org.apache.polaris.iceberg.jackson3.IcebergJson;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.StatisticsFileParser for Jackson 3.
public class Jackson3StatisticsFileParser {

  private static final String SNAPSHOT_ID = "snapshot-id";
  private static final String STATISTICS_PATH = "statistics-path";
  private static final String FILE_SIZE_IN_BYTES = "file-size-in-bytes";
  private static final String FILE_FOOTER_SIZE_IN_BYTES = "file-footer-size-in-bytes";
  private static final String BLOB_METADATA = "blob-metadata";
  private static final String TYPE = "type";
  private static final String SEQUENCE_NUMBER = "sequence-number";
  private static final String FIELDS = "fields";
  private static final String PROPERTIES = "properties";

  private Jackson3StatisticsFileParser() {}

  public static void toJson(StatisticsFile statisticsFile, JsonGenerator generator)
      throws IOException {
    generator.writeStartObject();
    generator.writeNumberProperty(SNAPSHOT_ID, statisticsFile.snapshotId());
    generator.writeStringProperty(STATISTICS_PATH, statisticsFile.path());
    generator.writeNumberProperty(FILE_SIZE_IN_BYTES, statisticsFile.fileSizeInBytes());
    generator.writeNumberProperty(
        FILE_FOOTER_SIZE_IN_BYTES, statisticsFile.fileFooterSizeInBytes());
    generator.writeArrayPropertyStart(BLOB_METADATA);
    for (BlobMetadata blobMetadata : statisticsFile.blobMetadata()) {
      toJson(blobMetadata, generator);
    }
    generator.writeEndArray();
    generator.writeEndObject();
  }

  static StatisticsFile fromJson(JsonNode node) {
    long snapshotId = IcebergJson.getLong(SNAPSHOT_ID, node);
    String path = IcebergJson.getString(STATISTICS_PATH, node);
    long fileSizeInBytes = IcebergJson.getLong(FILE_SIZE_IN_BYTES, node);
    long fileFooterSizeInBytes = IcebergJson.getLong(FILE_FOOTER_SIZE_IN_BYTES, node);
    ImmutableList.Builder<BlobMetadata> blobMetadata = ImmutableList.builder();
    JsonNode blobsJson = node.get(BLOB_METADATA);
    Preconditions.checkArgument(
        blobsJson != null && blobsJson.isArray(),
        "Cannot parse blob metadata from non-array: %s",
        blobsJson);
    for (JsonNode blobJson : blobsJson) {
      blobMetadata.add(blobMetadataFromJson(blobJson));
    }
    return new GenericStatisticsFile(
        snapshotId, path, fileSizeInBytes, fileFooterSizeInBytes, blobMetadata.build());
  }

  private static void toJson(BlobMetadata blobMetadata, JsonGenerator generator)
      throws IOException {
    generator.writeStartObject();
    generator.writeStringProperty(TYPE, blobMetadata.type());
    generator.writeNumberProperty(SNAPSHOT_ID, blobMetadata.sourceSnapshotId());
    generator.writeNumberProperty(SEQUENCE_NUMBER, blobMetadata.sourceSnapshotSequenceNumber());
    generator.writeArrayPropertyStart(FIELDS);
    for (int field : blobMetadata.fields()) {
      generator.writeNumber(field);
    }
    generator.writeEndArray();

    if (!blobMetadata.properties().isEmpty()) {
      IcebergJson.writeStringMap(PROPERTIES, blobMetadata.properties(), generator);
    }
    generator.writeEndObject();
  }

  private static BlobMetadata blobMetadataFromJson(JsonNode node) {
    String type = IcebergJson.getString(TYPE, node);
    long sourceSnapshotId = IcebergJson.getLong(SNAPSHOT_ID, node);
    long sourceSnapshotSequenceNumber = IcebergJson.getLong(SEQUENCE_NUMBER, node);
    List<Integer> fields = IcebergJson.getIntegerList(FIELDS, node);
    Map<String, String> properties;
    if (node.has(PROPERTIES)) {
      properties = IcebergJson.getStringMap(PROPERTIES, node);
    } else {
      properties = ImmutableMap.of();
    }
    return new GenericBlobMetadata(
        type, sourceSnapshotId, sourceSnapshotSequenceNumber, fields, properties);
  }
}
