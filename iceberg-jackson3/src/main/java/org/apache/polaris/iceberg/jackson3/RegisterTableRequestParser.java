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
import org.apache.iceberg.rest.requests.ImmutableRegisterTableRequest;
import org.apache.iceberg.rest.requests.RegisterTableRequest;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.requests.RegisterTableRequestParser for Jackson 3.
final class RegisterTableRequestParser {

  private static final String NAME = "name";
  private static final String METADATA_LOCATION = "metadata-location";
  private static final String OVERWRITE = "overwrite";

  private RegisterTableRequestParser() {}

  public static void toJson(RegisterTableRequest request, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != request, "Invalid register table request: null");

    gen.writeStartObject();

    gen.writeStringProperty(NAME, request.name());
    gen.writeStringProperty(METADATA_LOCATION, request.metadataLocation());

    if (request.overwrite()) {
      gen.writeBooleanProperty(OVERWRITE, request.overwrite());
    }

    gen.writeEndObject();
  }

  public static RegisterTableRequest fromJson(JsonNode json) {
    Preconditions.checkArgument(
        null != json, "Cannot parse register table request from null object");

    String name = IcebergJson.getString(NAME, json);
    String metadataLocation = IcebergJson.getString(METADATA_LOCATION, json);

    ImmutableRegisterTableRequest.Builder builder =
        ImmutableRegisterTableRequest.builder().name(name).metadataLocation(metadataLocation);

    Boolean overwrite = IcebergJson.getBoolOrNull(OVERWRITE, json);
    if (overwrite != null) {
      builder.overwrite(overwrite);
    }

    return builder.build();
  }
}
