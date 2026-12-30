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
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.rest.credentials.Credential;
import org.apache.iceberg.rest.responses.ImmutableLoadCredentialsResponse;
import org.apache.iceberg.rest.responses.LoadCredentialsResponse;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.responses.LoadCredentialsResponseParser for Jackson 3.
final class LoadCredentialsResponseParser {
  private static final String STORAGE_CREDENTIALS = "storage-credentials";

  private LoadCredentialsResponseParser() {}

  public static void toJson(LoadCredentialsResponse response, JsonGenerator gen)
      throws IOException {
    Preconditions.checkArgument(null != response, "Invalid load credentials response: null");

    gen.writeStartObject();

    gen.writeArrayPropertyStart(STORAGE_CREDENTIALS);
    for (Credential credential : response.credentials()) {
      CredentialParser.toJson(credential, gen);
    }

    gen.writeEndArray();

    gen.writeEndObject();
  }

  public static LoadCredentialsResponse fromJson(JsonNode json) {
    Preconditions.checkArgument(
        null != json, "Cannot parse load credentials response from null object");

    JsonNode credentials = IcebergJson.get(STORAGE_CREDENTIALS, json);
    Preconditions.checkArgument(
        credentials.isArray(), "Cannot parse credentials from non-array: %s", credentials);

    ImmutableLoadCredentialsResponse.Builder builder = ImmutableLoadCredentialsResponse.builder();
    for (JsonNode credential : credentials) {
      builder.addCredentials(CredentialParser.fromJson(credential));
    }

    return builder.build();
  }
}
