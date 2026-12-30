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
import org.apache.iceberg.Jackson3LabelsParser;
import org.apache.iceberg.Jackson3TableMetadataParser;
import org.apache.iceberg.TableMetadata;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.rest.credentials.Credential;
import org.apache.iceberg.rest.responses.LoadTableResponse;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.responses.LoadTableResponseParser for Jackson 3.
final class LoadTableResponseParser {

  private static final String METADATA_LOCATION = "metadata-location";
  private static final String METADATA = "metadata";
  private static final String CONFIG = "config";
  private static final String STORAGE_CREDENTIALS = "storage-credentials";
  private static final String REMOTE_SIGNING_CONFIG = "remote-signing-config";
  private static final String LABELS = "labels";

  private LoadTableResponseParser() {}

  public static void toJson(LoadTableResponse response, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != response, "Invalid load table response: null");

    gen.writeStartObject();

    if (null != response.metadataLocation()) {
      gen.writeStringProperty(METADATA_LOCATION, response.metadataLocation());
    }

    gen.writeName(METADATA);
    Jackson3TableMetadataParser.toJson(response.tableMetadata(), gen);

    if (!response.config().isEmpty()) {
      IcebergJson.writeStringMap(CONFIG, response.config(), gen);
    }

    if (!response.credentials().isEmpty()) {
      gen.writeArrayPropertyStart(STORAGE_CREDENTIALS);
      for (Credential credential : response.credentials()) {
        CredentialParser.toJson(credential, gen);
      }

      gen.writeEndArray();
    }

    if (null != response.remoteSigningConfig() && !response.remoteSigningConfig().isEmpty()) {
      gen.writeName(REMOTE_SIGNING_CONFIG);
      RemoteSigningConfigParser.toJson(response.remoteSigningConfig(), gen);
    }

    if (!response.labels().isEmpty()) {
      gen.writeName(LABELS);
      Jackson3LabelsParser.toJson(response.labels(), gen);
    }

    gen.writeEndObject();
  }

  public static LoadTableResponse fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse load table response from null object");

    String metadataLocation = null;
    if (json.hasNonNull(METADATA_LOCATION)) {
      metadataLocation = IcebergJson.getString(METADATA_LOCATION, json);
    }

    TableMetadata metadata = Jackson3TableMetadataParser.fromJson(IcebergJson.get(METADATA, json));

    if (null != metadataLocation) {
      metadata = TableMetadata.buildFrom(metadata).withMetadataLocation(metadataLocation).build();
    }

    LoadTableResponse.Builder builder = LoadTableResponse.builder().withTableMetadata(metadata);

    if (json.hasNonNull(CONFIG)) {
      builder.addAllConfig(IcebergJson.getStringMap(CONFIG, json));
    }

    if (json.hasNonNull(STORAGE_CREDENTIALS)) {
      builder.addAllCredentials(LoadCredentialsResponseParser.fromJson(json).credentials());
    }

    if (json.hasNonNull(REMOTE_SIGNING_CONFIG)) {
      builder.withRemoteSigningConfig(
          RemoteSigningConfigParser.fromJson(IcebergJson.get(REMOTE_SIGNING_CONFIG, json)));
    }

    if (json.hasNonNull(LABELS)) {
      builder.withLabels(Jackson3LabelsParser.fromJson(IcebergJson.get(LABELS, json)));
    }

    return builder.build();
  }
}
