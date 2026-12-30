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
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.rest.responses.ImmutableLoadViewResponse;
import org.apache.iceberg.rest.responses.LoadViewResponse;
import org.apache.iceberg.view.Jackson3ViewMetadataParser;
import org.apache.iceberg.view.ViewMetadata;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.responses.LoadViewResponseParser for Jackson 3.
final class LoadViewResponseParser {

  private static final String METADATA_LOCATION = "metadata-location";
  private static final String METADATA = "metadata";
  private static final String CONFIG = "config";
  private static final String LABELS = "labels";

  private LoadViewResponseParser() {}

  public static void toJson(LoadViewResponse response, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != response, "Invalid load view response: null");

    gen.writeStartObject();

    gen.writeStringProperty(METADATA_LOCATION, response.metadataLocation());

    gen.writeName(METADATA);
    Jackson3ViewMetadataParser.toJson(response.metadata(), gen);

    if (!response.config().isEmpty()) {
      IcebergJson.writeStringMap(CONFIG, response.config(), gen);
    }

    if (!response.labels().isEmpty()) {
      gen.writeName(LABELS);
      Jackson3LabelsParser.toJson(response.labels(), gen);
    }

    gen.writeEndObject();
  }

  public static LoadViewResponse fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse load view response from null object");

    String metadataLocation = IcebergJson.getString(METADATA_LOCATION, json);
    ViewMetadata metadata = Jackson3ViewMetadataParser.fromJson(IcebergJson.get(METADATA, json));

    if (null == metadata.metadataFileLocation()) {
      metadata = ViewMetadata.buildFrom(metadata).setMetadataLocation(metadataLocation).build();
    }

    ImmutableLoadViewResponse.Builder builder =
        ImmutableLoadViewResponse.builder().metadataLocation(metadataLocation).metadata(metadata);

    if (json.hasNonNull(CONFIG)) {
      builder.config(IcebergJson.getStringMap(CONFIG, json));
    }

    if (json.hasNonNull(LABELS)) {
      builder.labels(Jackson3LabelsParser.fromJson(IcebergJson.get(LABELS, json)));
    }

    return builder.build();
  }
}
