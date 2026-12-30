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
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.relocated.com.google.common.collect.Maps;
import org.apache.iceberg.rest.requests.ImmutableRemoteSignRequest;
import org.apache.iceberg.rest.requests.RemoteSignRequest;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.requests.RemoteSignRequestParser for Jackson 3.
final class RemoteSignRequestParser {

  private static final String REGION = "region";
  private static final String METHOD = "method";
  private static final String URI = "uri";
  private static final String HEADERS = "headers";
  private static final String PROPERTIES = "properties";
  private static final String BODY = "body";
  private static final String PROVIDER = "provider";

  private RemoteSignRequestParser() {}

  public static void toJson(RemoteSignRequest request, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != request, "Invalid remote sign request: null");

    gen.writeStartObject();

    gen.writeStringProperty(REGION, request.region());
    gen.writeStringProperty(METHOD, request.method());
    gen.writeStringProperty(URI, request.uri().toString());
    headersToJson(HEADERS, request.headers(), gen);

    if (!request.properties().isEmpty()) {
      IcebergJson.writeStringMap(PROPERTIES, request.properties(), gen);
    }

    if (request.body() != null && !request.body().isEmpty()) {
      gen.writeStringProperty(BODY, request.body());
    }

    if (request.provider() != null) {
      gen.writeStringProperty(PROVIDER, request.provider());
    }

    gen.writeEndObject();
  }

  public static RemoteSignRequest fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse remote sign request from null object");
    Preconditions.checkArgument(
        json.isObject(), "Cannot parse remote sign request from non-object: %s", json);

    String region = IcebergJson.getString(REGION, json);
    String method = IcebergJson.getString(METHOD, json);
    java.net.URI uri = java.net.URI.create(IcebergJson.getString(URI, json));
    Map<String, List<String>> headers = headersFromJson(HEADERS, json);

    ImmutableRemoteSignRequest.Builder builder =
        ImmutableRemoteSignRequest.builder()
            .region(region)
            .method(method)
            .uri(uri)
            .headers(headers);

    if (json.hasNonNull(PROPERTIES)) {
      builder.properties(IcebergJson.getStringMap(PROPERTIES, json));
    }

    if (json.hasNonNull(BODY)) {
      builder.body(IcebergJson.getString(BODY, json));
    }

    if (json.hasNonNull(PROVIDER)) {
      builder.provider(IcebergJson.getString(PROVIDER, json));
    }

    return builder.build();
  }

  public static void headersToJson(
      String property, Map<String, List<String>> headers, JsonGenerator gen) throws IOException {
    gen.writeObjectPropertyStart(property);
    for (Entry<String, List<String>> entry : headers.entrySet()) {
      gen.writeName(entry.getKey());

      gen.writeStartArray();
      for (String val : entry.getValue()) {
        gen.writeString(val);
      }
      gen.writeEndArray();
    }
    gen.writeEndObject();
  }

  public static Map<String, List<String>> headersFromJson(String property, JsonNode json) {
    Map<String, List<String>> headers = Maps.newHashMap();
    JsonNode headersNode = IcebergJson.get(property, json);
    headersNode
        .properties()
        .forEach(entry -> {
          String key = entry.getKey();
          List<String> values = Arrays.asList(IcebergJson.getStringArray(key, headersNode));
          headers.put(key, values);
        });
    return headers;
  }
}
