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
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.apache.iceberg.Jackson3MetadataUpdateParser;
import org.apache.iceberg.Jackson3PartitionSpecParser;
import org.apache.iceberg.Jackson3SchemaParser;
import org.apache.iceberg.Jackson3SortOrderParser;
import org.apache.iceberg.Jackson3TableMetadataParser;
import org.apache.iceberg.Jackson3UpdateRequirementParser;
import org.apache.iceberg.MetadataUpdate;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.TableMetadata;
import org.apache.iceberg.UnboundPartitionSpec;
import org.apache.iceberg.UnboundSortOrder;
import org.apache.iceberg.UpdateRequirement;
import org.apache.iceberg.catalog.CatalogObjectIdentifier;
import org.apache.iceberg.catalog.Namespace;
import org.apache.iceberg.catalog.TableIdentifier;
import org.apache.iceberg.rest.requests.CommitTransactionRequest;
import org.apache.iceberg.rest.requests.CreateViewRequest;
import org.apache.iceberg.rest.requests.FetchScanTasksRequest;
import org.apache.iceberg.rest.requests.ImmutableCreateViewRequest;
import org.apache.iceberg.rest.requests.ImmutableRegisterTableRequest;
import org.apache.iceberg.rest.requests.ImmutableRegisterViewRequest;
import org.apache.iceberg.rest.requests.ImmutableRemoteSignRequest;
import org.apache.iceberg.rest.requests.ImmutableReportMetricsRequest;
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
import org.apache.iceberg.rest.responses.ImmutableLoadCredentialsResponse;
import org.apache.iceberg.rest.responses.ImmutableLoadViewResponse;
import org.apache.iceberg.rest.responses.ImmutableRemoteSignResponse;
import org.apache.iceberg.rest.responses.LoadCredentialsResponse;
import org.apache.iceberg.rest.responses.LoadTableResponse;
import org.apache.iceberg.rest.responses.LoadViewResponse;
import org.apache.iceberg.rest.responses.OAuthTokenResponse;
import org.apache.iceberg.rest.responses.PlanTableScanResponse;
import org.apache.iceberg.rest.responses.RemoteSignResponse;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * Native Jackson 3 bindings adapted from Iceberg RESTSerializers. Keep the registrations aligned
 * with the released iceberg-core sources selected by the Polaris version catalog.
 */
public final class IcebergJackson3Module extends SimpleModule {
  private final Set<Class<?>> types = new LinkedHashSet<>();

  public IcebergJackson3Module() {
    super("polaris-iceberg-jackson3");
    bind(ErrorResponse.class, ErrorResponseParser::toJson, ErrorResponseParser::fromJson);
    bind(TableIdentifier.class, TableIdentifierParser::toJson, TableIdentifierParser::fromJson);
    bind(
        Namespace.class,
        (ns, gen) -> gen.writeArray(ns.levels(), 0, ns.length()),
        node -> Namespace.of(IcebergJson.getStringArray(node)));
    bind(
        CatalogObjectIdentifier.class,
        CatalogObjectIdentifierParser::toJson,
        CatalogObjectIdentifierParser::fromJson);
    bind(Schema.class, Jackson3SchemaParser::toJson, Jackson3SchemaParser::fromJson);
    bind(
        UnboundPartitionSpec.class,
        Jackson3PartitionSpecParser::toJson,
        Jackson3PartitionSpecParser::fromJson);
    bind(
        UnboundSortOrder.class, Jackson3SortOrderParser::toJson, Jackson3SortOrderParser::fromJson);
    bind(
        MetadataUpdate.class,
        Jackson3MetadataUpdateParser::toJson,
        Jackson3MetadataUpdateParser::fromJson);
    bind(
        TableMetadata.class,
        Jackson3TableMetadataParser::toJson,
        Jackson3TableMetadataParser::fromJson);
    bind(
        UpdateRequirement.class,
        Jackson3UpdateRequirementParser::toJson,
        Jackson3UpdateRequirementParser::fromJson);
    bind(
        OAuthTokenResponse.class,
        OAuthTokenResponseParser::toJson,
        OAuthTokenResponseParser::fromJson);
    bind(
        ReportMetricsRequest.class,
        ReportMetricsRequestParser::toJson,
        ReportMetricsRequestParser::fromJson);
    bind(
        ImmutableReportMetricsRequest.class,
        ReportMetricsRequestParser::toJson,
        ReportMetricsRequestParser::fromJson);
    bind(
        CommitTransactionRequest.class,
        CommitTransactionRequestParser::toJson,
        CommitTransactionRequestParser::fromJson);
    bind(
        UpdateTableRequest.class,
        UpdateTableRequestParser::toJson,
        UpdateTableRequestParser::fromJson);
    bind(
        RegisterTableRequest.class,
        RegisterTableRequestParser::toJson,
        RegisterTableRequestParser::fromJson);
    bind(
        ImmutableRegisterTableRequest.class,
        RegisterTableRequestParser::toJson,
        RegisterTableRequestParser::fromJson);
    bind(
        CreateViewRequest.class,
        CreateViewRequestParser::toJson,
        CreateViewRequestParser::fromJson);
    bind(
        ImmutableCreateViewRequest.class,
        CreateViewRequestParser::toJson,
        CreateViewRequestParser::fromJson);
    bind(LoadViewResponse.class, LoadViewResponseParser::toJson, LoadViewResponseParser::fromJson);
    bind(
        ImmutableLoadViewResponse.class,
        LoadViewResponseParser::toJson,
        LoadViewResponseParser::fromJson);
    bind(
        RegisterViewRequest.class,
        RegisterViewRequestParser::toJson,
        RegisterViewRequestParser::fromJson);
    bind(
        ImmutableRegisterViewRequest.class,
        RegisterViewRequestParser::toJson,
        RegisterViewRequestParser::fromJson);
    bind(ConfigResponse.class, ConfigResponseParser::toJson, ConfigResponseParser::fromJson);
    bind(
        LoadTableResponse.class,
        LoadTableResponseParser::toJson,
        LoadTableResponseParser::fromJson);
    bind(
        PlanTableScanRequest.class,
        PlanTableScanRequestParser::toJson,
        PlanTableScanRequestParser::fromJson);
    bind(
        FetchScanTasksRequest.class,
        FetchScanTasksRequestParser::toJson,
        FetchScanTasksRequestParser::fromJson);
    scan(
        PlanTableScanResponse.class,
        PlanTableScanResponseParser::toJson,
        PlanTableScanResponseParser::fromJson);
    scan(
        FetchPlanningResultResponse.class,
        FetchPlanningResultResponseParser::toJson,
        FetchPlanningResultResponseParser::fromJson);
    scan(
        FetchScanTasksResponse.class,
        FetchScanTasksResponseParser::toJson,
        FetchScanTasksResponseParser::fromJson);
    bind(
        LoadCredentialsResponse.class,
        LoadCredentialsResponseParser::toJson,
        LoadCredentialsResponseParser::fromJson);
    bind(
        ImmutableLoadCredentialsResponse.class,
        LoadCredentialsResponseParser::toJson,
        LoadCredentialsResponseParser::fromJson);
    bind(
        RemoteSignRequest.class,
        RemoteSignRequestParser::toJson,
        RemoteSignRequestParser::fromJson);
    bind(
        ImmutableRemoteSignRequest.class,
        RemoteSignRequestParser::toJson,
        RemoteSignRequestParser::fromJson);
    bind(
        RemoteSignResponse.class,
        RemoteSignResponseParser::toJson,
        RemoteSignResponseParser::fromJson);
    bind(
        ImmutableRemoteSignResponse.class,
        RemoteSignResponseParser::toJson,
        RemoteSignResponseParser::fromJson);
  }

  Set<Class<?>> registeredTypes() {
    return Set.copyOf(types);
  }

  @FunctionalInterface
  private interface Writer<T> {
    void write(T value, JsonGenerator generator) throws IOException;
  }

  @FunctionalInterface
  private interface Reader<T> {
    T read(JsonNode node) throws IOException;
  }

  @FunctionalInterface
  private interface ContextReader<T> {
    T read(JsonNode node, DeserializationContext context) throws IOException;
  }

  @FunctionalInterface
  private interface ScanReader<T> {
    T read(JsonNode node, Map<Integer, PartitionSpec> specs, boolean caseSensitive)
        throws IOException;
  }

  private <T, S extends T> void bind(Class<S> type, Writer<T> writer, Reader<T> reader) {
    register(type, writer, (node, context) -> reader.read(node));
  }

  private <T> void scan(Class<T> type, Writer<T> writer, ScanReader<T> reader) {
    register(
        type,
        writer,
        (node, context) -> {
          Object specs = scanValue(context, "specsById");
          Object sensitive = scanValue(context, "caseSensitive");
          if (!(specs instanceof Map<?, ?> map) || !(sensitive instanceof Boolean flag)) {
            throw DatabindException.from(
                context, "Expected specsById map and caseSensitive boolean");
          }
          for (var entry : map.entrySet()) {
            if (!(entry.getKey() instanceof Integer)
                || !(entry.getValue() instanceof PartitionSpec)) {
              throw DatabindException.from(context, "Invalid specsById entry");
            }
          }
          @SuppressWarnings("unchecked")
          Map<Integer, PartitionSpec> byId = (Map<Integer, PartitionSpec>) map;
          return reader.read(node, byId, flag);
        });
  }

  private static Object scanValue(DeserializationContext context, String key) {
    Object value = context.getAttribute(key);
    return value != null ? value : context.findInjectableValue(key, null, null, true, false);
  }

  private <T, S extends T> void register(Class<S> type, Writer<T> writer, ContextReader<T> reader) {
    if (!types.add(type)) {
      throw new IllegalStateException("Duplicate Iceberg binding for " + type.getName());
    }
    addSerializer(
        type,
        new ValueSerializer<S>() {
          @Override
          public void serialize(S value, JsonGenerator output, SerializationContext context) {
            try {
              writer.write(value, output);
            } catch (IOException | IllegalArgumentException e) {
              throw DatabindException.from(output, "Cannot write " + type.getSimpleName(), e);
            }
          }
        });
    addDeserializer(
        type,
        new ValueDeserializer<S>() {
          @Override
          public S deserialize(JsonParser input, DeserializationContext context) {
            JsonNode node = context.readTree(input);
            try {
              return type.cast(reader.read(node, context));
            } catch (IOException | IllegalArgumentException | ClassCastException e) {
              throw DatabindException.from(input, "Cannot read " + type.getSimpleName(), e);
            }
          }
        });
  }
}
