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
package org.apache.polaris.service.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import org.apache.iceberg.Files;
import org.apache.iceberg.NullOrder;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.SortDirection;
import org.apache.iceberg.SortOrder;
import org.apache.iceberg.TableMetadata;
import org.apache.iceberg.TableMetadataParser;
import org.apache.iceberg.rest.RESTSerializers;
import org.apache.iceberg.rest.responses.LoadTableResponse;
import org.apache.iceberg.types.Types;
import org.apache.polaris.service.types.CommitTableRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.json.JsonMapper;

class IcebergRestMetadataTest {
  private static final String COMMIT =
      """
      {"requirements":[],"updates":[
        {"action":"add-schema","last-column-id":7,"schema":{
          "type":"struct","schema-id":1,"fields":[
            {"id":1,"name":"id","type":"long","required":true},
            {"id":7,"name":"dept","type":"int","required":false}]}},
        {"action":"set-current-schema","schema-id":-1},
        {"action":"add-spec","spec":{"spec-id":1,"fields":[
          {"source-id":7,"field-id":1017,"name":"dept_bucket","transform":"bucket[16]"}]}},
        {"action":"set-default-spec","spec-id":-1},
        {"action":"add-sort-order","sort-order":{"order-id":1,"fields":[
          {"source-id":7,"transform":"identity","direction":"desc","null-order":"nulls-last"}]}},
        {"action":"set-default-sort-order","sort-order-id":-1},
        {"action":"add-snapshot","snapshot":{"snapshot-id":9007199254740993,
          "sequence-number":1,"timestamp-ms":1750000000123,"schema-id":1,
          "summary":{"operation":"append"},"manifest-list":"file:///warehouse/ml.avro"}},
        {"action":"set-snapshot-ref","ref-name":"main","type":"branch",
          "snapshot-id":9007199254740993}
      ]}
      """;

  private static JsonMapper serverMapper() {
    var factory = JsonFactory.builder();
    new PolarisJsonFactoryCustomizer("8M").customize(factory);
    var builder = JsonMapper.builder(factory.build());
    new PolarisIcebergObjectMapperCustomizer().customize(builder);
    return builder.build();
  }

  @ParameterizedTest
  @ValueSource(strings = {"v2.metadata.json", "v2.gz.metadata.json"})
  void commitThroughFileAndLoadResponse(String filename, @TempDir Path dir) throws Exception {
    JsonMapper server = serverMapper();
    ObjectMapper client = new ObjectMapper();
    RESTSerializers.registerAll(client);
    TableMetadata initial =
        TableMetadata.buildFromEmpty(2)
            .assignUUID("a7c09215-7f50-4f3d-b6b6-2c45a68d1eb4")
            .setLocation(dir.toUri().toString())
            .setCurrentSchema(
                new Schema(Types.NestedField.required(1, "id", Types.LongType.get())), 1)
            .addPartitionSpec(PartitionSpec.unpartitioned())
            .addSortOrder(SortOrder.unsorted())
            .discardChanges()
            .build();

    // Column 7 becomes available only after the first two actions are applied.
    CommitTableRequest request = server.readValue(COMMIT, CommitTableRequest.class);
    assertEquals(8, request.updates().size());
    TableMetadata.Builder builder = TableMetadata.buildFrom(initial);
    request.updates().forEach(update -> update.applyTo(builder));
    TableMetadata committed = builder.build();
    assertCommit(committed);

    // Leave both file operations to the released Iceberg implementation.
    var file = dir.resolve(filename).toFile();
    TableMetadataParser.write(committed, Files.localOutput(file));
    TableMetadata stored = TableMetadataParser.read(Files.localInput(file));
    assertCommit(stored);

    LoadTableResponse response = LoadTableResponse.builder().withTableMetadata(stored).build();
    byte[] bytes = server.writeValueAsBytes(response);
    assertEquals(client.readTree(client.writeValueAsBytes(response)), client.readTree(bytes));
    assertCommit(client.readValue(bytes, LoadTableResponse.class).tableMetadata());
  }

  private static void assertCommit(TableMetadata metadata) {
    var field = metadata.spec().fields().get(0);
    assertEquals(1017, field.fieldId());
    assertEquals(7, field.sourceId());
    assertEquals("bucket[16]", field.transform().toString());
    var sort = metadata.sortOrder().fields().get(0);
    assertEquals(7, sort.sourceId());
    assertEquals(SortDirection.DESC, sort.direction());
    assertEquals(NullOrder.NULLS_LAST, sort.nullOrder());
    assertEquals(9007199254740993L, metadata.currentSnapshot().snapshotId());
    assertEquals("file:///warehouse/ml.avro", metadata.currentSnapshot().manifestListLocation());
  }

  @Test
  void respectsConfiguredDocumentLimit() {
    var factory = JsonFactory.builder();
    new PolarisJsonFactoryCustomizer("8M").customize(factory);
    assertEquals(8L * 1024 * 1024, factory.build().streamReadConstraints().getMaxDocumentLength());
  }

  @Test
  void rejectsInvalidSnapshotLineageAtTheRequestBoundary() {
    String invalid =
        COMMIT.replace(
            "\"sequence-number\":1", "\"sequence-number\":1,\"first-row-id\":0,\"added-rows\":-1");
    JsonMapper server = serverMapper();
    assertThrows(JacksonException.class, () -> server.readValue(invalid, CommitTableRequest.class));
  }
}
