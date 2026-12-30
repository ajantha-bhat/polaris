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
import java.util.stream.Collectors;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.rest.Endpoint;
import org.apache.iceberg.rest.responses.ConfigResponse;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.responses.ConfigResponseParser for Jackson 3.
final class ConfigResponseParser {

  private static final String DEFAULTS = "defaults";
  private static final String OVERRIDES = "overrides";
  private static final String ENDPOINTS = "endpoints";
  private static final String IDEMPOTENCY_KEY_LIFETIME = "idempotency-key-lifetime";

  private ConfigResponseParser() {}

  public static void toJson(ConfigResponse response, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != response, "Invalid config response: null");

    gen.writeStartObject();

    IcebergJson.writeStringMap(DEFAULTS, response.defaults(), gen);
    IcebergJson.writeStringMap(OVERRIDES, response.overrides(), gen);
    if (!response.endpoints().isEmpty()) {
      IcebergJson.writeStringArray(
          ENDPOINTS,
          response.endpoints().stream().map(Endpoint::toString).collect(Collectors.toList()),
          gen);
    }

    if (response.idempotencyKeyLifetime() != null) {
      gen.writeStringProperty(IDEMPOTENCY_KEY_LIFETIME, response.idempotencyKeyLifetime());
    }

    gen.writeEndObject();
  }

  public static ConfigResponse fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse config response from null object");

    ConfigResponse.Builder builder = ConfigResponse.builder();

    if (json.hasNonNull(DEFAULTS)) {
      builder.withDefaults(IcebergJson.getStringMapNullableValues(DEFAULTS, json));
    }

    if (json.hasNonNull(OVERRIDES)) {
      builder.withOverrides(IcebergJson.getStringMapNullableValues(OVERRIDES, json));
    }

    if (json.hasNonNull(ENDPOINTS)) {
      builder.withEndpoints(
          IcebergJson.getStringList(ENDPOINTS, json).stream()
              .map(Endpoint::fromString)
              .collect(Collectors.toList()));
    }

    if (json.hasNonNull(IDEMPOTENCY_KEY_LIFETIME)) {
      builder.withIdempotencyKeyLifetime(
          IcebergJson.getDurationStringOrNull(IDEMPOTENCY_KEY_LIFETIME, json));
    }

    return builder.build();
  }
}
