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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.stream.Stream;
import org.apache.iceberg.rest.RESTSerializers;
import org.apache.iceberg.rest.requests.CreateTableRequest;
import org.apache.polaris.core.admin.model.AddGrantRequest;
import org.apache.polaris.core.admin.model.CreateCatalogRequest;
import org.apache.polaris.core.admin.model.CreateCatalogRoleRequest;
import org.apache.polaris.core.admin.model.CreatePrincipalRequest;
import org.apache.polaris.core.admin.model.CreatePrincipalRoleRequest;
import org.apache.polaris.core.admin.model.GrantCatalogRoleRequest;
import org.apache.polaris.core.admin.model.GrantPrincipalRoleRequest;
import org.apache.polaris.core.admin.model.RevokeGrantRequest;
import org.apache.polaris.service.types.CommitTableRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class ManagementJackson3ModuleTest {
  private static final ObjectMapper CURRENT = new ObjectMapper();
  private static final JsonMapper NEXT;

  static {
    JsonMapper.Builder builder = JsonMapper.builder();
    new PolarisIcebergObjectMapperCustomizer().customize(builder);
    NEXT = builder.build();

    CURRENT.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
    CURRENT.disable(
        com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    CURRENT.setPropertyNamingStrategy(
        com.fasterxml.jackson.databind.PropertyNamingStrategies.KEBAB_CASE);
    RESTSerializers.registerAll(CURRENT);
    Serializers.registerSerializers(CURRENT);
  }

  static Stream<Arguments> requests() {
    String role =
        """
        {"name":"analyst","properties":{"owner":"test"}}
        """;
    String grant =
        """
        {"type":"catalog","privilege":"TABLE_CREATE"}
        """;
    String catalog =
        """
        {"type":"INTERNAL","name":"warehouse",
         "storageConfigInfo":{"storageType":"FILE","allowedLocations":["file:///tmp/catalog/"]},
         "properties":{"default-base-location":"file:///tmp/catalog/"}}
        """;
    return Stream.of(
        Arguments.of(CreateCatalogRequest.class, "catalog", catalog),
        Arguments.of(CreatePrincipalRequest.class, "principal", role),
        Arguments.of(CreatePrincipalRoleRequest.class, "principalRole", role),
        Arguments.of(GrantPrincipalRoleRequest.class, "principalRole", role),
        Arguments.of(CreateCatalogRoleRequest.class, "catalogRole", role),
        Arguments.of(GrantCatalogRoleRequest.class, "catalogRole", role),
        Arguments.of(AddGrantRequest.class, "grant", grant),
        Arguments.of(RevokeGrantRequest.class, "grant", grant));
  }

  @ParameterizedTest
  @MethodSource("requests")
  void acceptsBothShapes(Class<?> type, String field, String payload) throws Exception {
    compare(type, payload);
    compare(type, "{\"" + field + "\":" + payload + ",\"future\":true}");
  }

  @ParameterizedTest
  @ValueSource(strings = {"true", "false", "null"})
  void preservesCredentialRotation(String value) throws Exception {
    compare(
        CreatePrincipalRequest.class,
        "{\"principal\":{\"name\":\"alice\"},\"credentialRotationRequired\":" + value + "}");
  }

  @Test
  void bindsNestedIcebergTypesInsideServerRequests() throws Exception {
    String create =
        """
        {"name":"t","schema":{"type":"struct","schema-id":0,"fields":[
          {"id":1,"name":"id","required":true,"type":"long"}]},
         "partition-spec":{"spec-id":0,"fields":[]},
         "write-order":{"order-id":0,"fields":[]},"stage-create":true}
        """;
    var table = NEXT.readValue(create, CreateTableRequest.class);
    table.validate();
    assertEquals(1, table.schema().findField("id").fieldId());
    assertTrue(table.stageCreate());
    compare(CreateTableRequest.class, create);

    String commit =
        """
        {"identifier":{"namespace":["db"],"name":"t"},
         "requirements":[{"type":"assert-create"}],
         "updates":[{"action":"set-properties","updates":{"a":"b"}}]}
        """;
    var request = NEXT.readValue(commit, CommitTableRequest.class);
    assertEquals(1, request.requirements().size());
    assertEquals(1, request.updates().size());
    compare(CommitTableRequest.class, commit);
  }

  @Test
  void rejectsUnknownGrantType() {
    assertThrows(
        JacksonException.class,
        () -> NEXT.readValue("{\"grant\":{\"type\":\"invalid\"}}", AddGrantRequest.class));
  }

  private static void compare(Class<?> type, String json) throws Exception {
    Object expected = CURRENT.readValue(json, type);
    Object actual = NEXT.readValue(json, type);
    // Compare through the same writer so a new writer cannot mask a bad read.
    assertEquals(CURRENT.valueToTree(expected), CURRENT.valueToTree(actual));
    assertEquals(
        CURRENT.readTree(CURRENT.writeValueAsBytes(expected)),
        CURRENT.readTree(NEXT.writeValueAsBytes(actual)));
  }
}
