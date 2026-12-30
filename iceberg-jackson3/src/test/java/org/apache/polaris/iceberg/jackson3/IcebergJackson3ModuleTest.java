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
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.InjectableValues;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.stream.Stream;
import org.apache.iceberg.MetadataUpdate;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.SortOrder;
import org.apache.iceberg.TableMetadata;
import org.apache.iceberg.UnboundPartitionSpec;
import org.apache.iceberg.UnboundSortOrder;
import org.apache.iceberg.UpdateRequirement;
import org.apache.iceberg.catalog.CatalogObjectIdentifier;
import org.apache.iceberg.catalog.Namespace;
import org.apache.iceberg.catalog.TableIdentifier;
import org.apache.iceberg.rest.RESTSerializers;
import org.apache.iceberg.rest.requests.CommitTransactionRequest;
import org.apache.iceberg.rest.requests.CreateViewRequest;
import org.apache.iceberg.rest.requests.FetchScanTasksRequest;
import org.apache.iceberg.rest.requests.PlanTableScanRequest;
import org.apache.iceberg.rest.requests.RegisterTableRequest;
import org.apache.iceberg.rest.requests.RegisterViewRequest;
import org.apache.iceberg.rest.requests.RemoteSignRequest;
import org.apache.iceberg.rest.requests.ReportMetricsRequest;
import org.apache.iceberg.rest.requests.UpdateTableRequest;
import org.apache.iceberg.rest.responses.ConfigResponse;
import org.apache.iceberg.rest.responses.ErrorResponse;
import org.apache.iceberg.rest.responses.FetchPlanningResultResponse;
import org.apache.iceberg.rest.responses.FetchScanTasksResponse;
import org.apache.iceberg.rest.responses.LoadCredentialsResponse;
import org.apache.iceberg.rest.responses.LoadTableResponse;
import org.apache.iceberg.rest.responses.LoadViewResponse;
import org.apache.iceberg.rest.responses.OAuthTokenResponse;
import org.apache.iceberg.rest.responses.PlanTableScanResponse;
import org.apache.iceberg.rest.responses.RemoteSignResponse;
import org.apache.iceberg.types.Types;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class IcebergJackson3ModuleTest {
  private static final ObjectMapper ICEBERG = new ObjectMapper();
  private static final IcebergJackson3Module MODULE = new IcebergJackson3Module();
  private static final JsonMapper POLARIS = JsonMapper.builder().addModule(MODULE).build();

  static {
    RESTSerializers.registerAll(ICEBERG);
  }

  static Stream<Arguments> fixtures() {
    return Stream.of(
        Arguments.of(
            UnboundSortOrder.class,
            """
            {"order-id":3,"fields":[{"source-id":1,"transform":"identity",
              "direction":"desc","null-order":"nulls-last"}]}
            """),
        Arguments.of(
            UnboundPartitionSpec.class,
            """
            {"spec-id":1,"fields":[{"source-id":1,"field-id":1000,"name":"bucket",
              "transform":"bucket[16]"}]}
            """),
        Arguments.of(
            MetadataUpdate.class,
            """
            {"action":"remove-properties","removals":["unused"]}
            """),
        Arguments.of(
            UpdateRequirement.class,
            """
            {"type":"assert-table-uuid","uuid":"f4dd22dc-bcef-47cb-893b-66d2f1b05606"}
            """),
        Arguments.of(
            ReportMetricsRequest.class,
            """
            {"report-type":"future-report","future":true}
            """),
        Arguments.of(CatalogObjectIdentifier.class, "[\"db\",\"table\"]"),
        Arguments.of(FetchScanTasksRequest.class, "{\"plan-task\":\"sample-task\"}"),
        Arguments.of(
            OAuthTokenResponse.class,
            """
            {"access_token":"sample","token_type":"Bearer","expires_in":3600}
            """),
        Arguments.of(
            LoadViewResponse.class,
            """
            {"metadata-location":"file:///warehouse/v/v1.json","metadata":{
              "view-uuid":"f4dd22dc-bcef-47cb-893b-66d2f1b05606","format-version":1,
              "location":"file:///warehouse/v","schemas":[
                {"type":"struct","schema-id":0,"fields":[
                  {"id":1,"name":"id","required":true,"type":"int"}]}],
              "current-version-id":1,"versions":[
                {"version-id":1,"timestamp-ms":123,"schema-id":0,"summary":{},
                 "default-namespace":["db"],"representations":[
                   {"type":"sql","sql":"select 1 as id","dialect":"spark"}]}],
              "version-log":[{"timestamp-ms":123,"version-id":1}],"properties":{}}}
            """),
        Arguments.of(
            CommitTransactionRequest.class,
            """
            {"table-changes":[{"identifier":{"namespace":["db"],"name":"t"},
              "requirements":[{"type":"assert-create"}],
              "updates":[{"action":"set-properties","updates":{"a":"b"}}]}]}
            """),
        Arguments.of(
            RegisterTableRequest.class,
            """
            {"name":"t","metadata-location":"file:///warehouse/t/v1.json","overwrite":true}
            """),
        Arguments.of(
            RegisterViewRequest.class,
            """
            {"name":"v","metadata-location":"file:///warehouse/v/v1.json"}
            """),
        Arguments.of(
            CreateViewRequest.class,
            """
            {"name":"v","location":"file:///warehouse/v","view-version":{
              "version-id":1,"timestamp-ms":123,"schema-id":0,"summary":{},
              "default-namespace":["db"],"representations":[
                {"type":"sql","sql":"select 1 as id","dialect":"spark"}]},
             "schema":{"type":"struct","schema-id":0,"fields":[
               {"id":1,"name":"id","required":true,"type":"int"}]},"properties":{}}
            """),
        Arguments.of(
            PlanTableScanRequest.class,
            """
            {"snapshot-id":123,"select":["id"],"case-sensitive":false,"use-snapshot-schema":true}
            """),
        Arguments.of(
            RemoteSignRequest.class,
            """
            {"region":"us-east-1","method":"GET","uri":"https://example.org/file",
             "headers":{"Accept":["application/json"]}}
            """),
        Arguments.of(
            RemoteSignResponse.class,
            """
            {"uri":"https://example.org/file","headers":{"Accept":["application/json"]}}
            """),
        Arguments.of(Namespace.class, "[]"),
        Arguments.of(Namespace.class, "[\"sales\",\"東京\"]"),
        Arguments.of(TableIdentifier.class, "{\"namespace\":[\"a\",\"b\"],\"name\":\"t\"}"),
        Arguments.of(
            Schema.class,
            """
            {"type":"struct","schema-id":2,"fields":[
              {"id":1,"name":"id","required":true,"type":"long"},
              {"id":2,"name":"value","required":false,"type":"decimal(18, 4)"}]}
            """),
        Arguments.of(UnboundPartitionSpec.class, "{\"spec-id\":0,\"fields\":[]}"),
        Arguments.of(UnboundSortOrder.class, "{\"order-id\":0,\"fields\":[]}"),
        Arguments.of(
            ConfigResponse.class,
            """
            {"defaults":{"a":"x"},"overrides":{"b":"y"},"future-field":true}
            """),
        Arguments.of(
            ErrorResponse.class,
            """
            {"error":{"code":404,"type":"NoSuchTableException","message":"missing"}}
            """),
        Arguments.of(UpdateRequirement.class, "{\"type\":\"assert-create\"}"),
        Arguments.of(
            MetadataUpdate.class, "{\"action\":\"set-properties\",\"updates\":{\"a\":\"b\"}}"),
        Arguments.of(
            UpdateTableRequest.class,
            """
            {"identifier":{"namespace":["sales"],"name":"t"},
             "requirements":[{"type":"assert-create"}],
             "updates":[{"action":"set-properties","updates":{"a":"b"}}]}
            """),
        Arguments.of(
            ReportMetricsRequest.class,
            """
            {"report-type":"scan-report","table-name":"db.t","snapshot-id":9007199254740993,
             "filter":true,"schema-id":0,"projected-field-ids":[1],
             "projected-field-names":["id"],"metrics":{}}
            """),
        Arguments.of(
            LoadCredentialsResponse.class,
            """
            {"storage-credentials":[{"prefix":"s3://bucket/","config":{"key":"sample"}}]}
            """));
  }

  @ParameterizedTest
  @MethodSource("fixtures")
  void compatibleInBothDirections(Class<?> type, String json) throws Exception {
    Object expected = ICEBERG.readValue(json, type);
    assertEquals(ICEBERG.valueToTree(expected), ICEBERG.valueToTree(POLARIS.readValue(json, type)));
    crossRead(type, expected);
    // Iceberg also binds generated immutable implementations under their concrete classes.
    if (type != expected.getClass() && MODULE.registeredTypes().contains(expected.getClass())) {
      crossRead(expected.getClass(), expected);
    }
  }

  private static void crossRead(Class<?> type, Object value) throws Exception {
    byte[] oldJson = ICEBERG.writerFor(type).writeValueAsBytes(value);
    byte[] newJson = POLARIS.writerFor(type).writeValueAsBytes(value);
    var expected = ICEBERG.readTree(oldJson);
    assertEquals(expected, ICEBERG.readTree(newJson));
    for (byte[] bytes : new byte[][] {oldJson, newJson}) {
      Object oldValue = ICEBERG.readValue(bytes, type);
      Object newValue = POLARIS.readValue(bytes, type);
      assertEquals(expected, ICEBERG.readTree(ICEBERG.writeValueAsBytes(oldValue)));
      assertEquals(expected, ICEBERG.readTree(ICEBERG.writeValueAsBytes(newValue)));
    }
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2, 3})
  void metadataAndLoadResponse(int version) throws Exception {
    TableMetadata metadata =
        TableMetadata.buildFromEmpty(version)
            .assignUUID("a7c09215-7f50-4f3d-b6b6-2c45a68d1eb4")
            .setLocation("file:///warehouse/t")
            .setCurrentSchema(
                new Schema(Types.NestedField.required(1, "id", Types.LongType.get())), 1)
            .addPartitionSpec(PartitionSpec.unpartitioned())
            .addSortOrder(SortOrder.unsorted())
            .discardChanges()
            .withMetadataLocation("file:///warehouse/t/metadata/v1.json")
            .build();
    crossRead(TableMetadata.class, metadata);
    crossRead(
        LoadTableResponse.class, LoadTableResponse.builder().withTableMetadata(metadata).build());
  }

  @Test
  void preservesLargeEscapedConfigurationValues() throws Exception {
    String value = "a\\b\"c\n".repeat(200_000);
    String input =
        ICEBERG.writeValueAsString(
            Map.of("defaults", Map.of("large", value), "overrides", Map.of()));
    ConfigResponse response = POLARIS.readValue(input, ConfigResponse.class);
    assertEquals(value, ICEBERG.valueToTree(response).path("defaults").path("large").asText());
    crossRead(ConfigResponse.class, response);
  }

  @Test
  void nestedValuesStopAtTheRightBoundary() throws Exception {
    String json = "[[\"a\"],null,[\"b\",\"c\"]]";
    Namespace[] values = POLARIS.readValue(json, Namespace[].class);
    assertEquals(Namespace.of("b", "c"), values[2]);
    assertEquals(json, POLARIS.writeValueAsString(values));
  }

  @Test
  void invalidUpdatesAreMappingErrors() {
    assertThrows(JacksonException.class, () -> POLARIS.readValue("{}", MetadataUpdate.class));
    assertThrows(
        JacksonException.class,
        () ->
            POLARIS.readValue("{\"requirements\":[{}],\"updates\":[]}", UpdateTableRequest.class));
  }

  @Test
  void rejectsTrailingValuesWithoutConsumingNestedSiblings() {
    assertThrows(JacksonException.class, () -> POLARIS.readValue("[] []", Namespace.class));
    assertThrows(
        JacksonException.class,
        () -> POLARIS.readValue("{\"defaults\":{},\"overrides\":{}} {}", ConfigResponse.class));
  }

  @Test
  void rejectsMismatchedScanAttributes() {
    var reader =
        POLARIS
            .readerFor(FetchScanTasksResponse.class)
            .withAttribute("specsById", Map.of("zero", "invalid"))
            .withAttribute("caseSensitive", false);
    assertThrows(JacksonException.class, () -> reader.readValue("{\"plan-tasks\":[\"one\"]}"));
  }

  static Stream<Arguments> scans() {
    return Stream.of(
        Arguments.of(PlanTableScanResponse.class, "{\"status\":\"submitted\",\"plan-id\":\"abc\"}"),
        Arguments.of(FetchPlanningResultResponse.class, "{\"status\":\"completed\"}"),
        Arguments.of(
            FetchScanTasksResponse.class,
            """
            {"file-scan-tasks":[{"data-file":{"spec-id":0,"content":"data",
              "file-path":"file:///warehouse/t/part-1.parquet","file-format":"parquet",
              "file-size-in-bytes":128,"record-count":7},"residual-filter":true}]}
            """),
        Arguments.of(FetchScanTasksResponse.class, "{\"plan-tasks\":[\"task1\"]}"));
  }

  @ParameterizedTest
  @MethodSource("scans")
  void scanContextIsPerRead(Class<?> type, String json) throws Exception {
    var specs = Map.of(0, PartitionSpec.unpartitioned());
    var injectable =
        new InjectableValues.Std().addValue("specsById", specs).addValue("caseSensitive", false);
    var legacy = ICEBERG.readerFor(type).with(injectable);
    Object expected = legacy.readValue(json);
    var reader = POLARIS.readerFor(type);
    var configured = reader.withAttribute("specsById", specs).withAttribute("caseSensitive", false);
    Object actual = configured.readValue(ICEBERG.writeValueAsBytes(expected));
    byte[] output = POLARIS.writerFor(type).writeValueAsBytes(actual);
    assertEquals(ICEBERG.readTree(ICEBERG.writeValueAsBytes(expected)), ICEBERG.readTree(output));
    Object roundTrip = legacy.readValue(output);
    assertEquals(ICEBERG.valueToTree(expected), ICEBERG.valueToTree(roundTrip));
    assertThrows(JacksonException.class, () -> reader.readValue(json));
  }
}
