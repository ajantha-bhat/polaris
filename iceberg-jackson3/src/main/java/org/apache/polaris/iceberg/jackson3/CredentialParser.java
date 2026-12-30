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
import java.util.Map;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.rest.credentials.Credential;
import org.apache.iceberg.rest.credentials.ImmutableCredential;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.credentials.CredentialParser for Jackson 3.
final class CredentialParser {
  private static final String PREFIX = "prefix";
  private static final String CONFIG = "config";

  private CredentialParser() {}

  public static void toJson(Credential credential, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != credential, "Invalid credential: null");

    gen.writeStartObject();

    gen.writeStringProperty(PREFIX, credential.prefix());
    IcebergJson.writeStringMap(CONFIG, credential.config(), gen);

    gen.writeEndObject();
  }

  public static Credential fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse credential from null object");
    String prefix = IcebergJson.getString(PREFIX, json);
    Map<String, String> config = IcebergJson.getStringMap(CONFIG, json);
    return ImmutableCredential.builder().prefix(prefix).config(config).build();
  }
}
