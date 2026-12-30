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
import org.apache.iceberg.relocated.com.google.common.base.Splitter;
import org.apache.iceberg.rest.responses.OAuthTokenResponse;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.auth.OAuth2Util for Jackson 3.
final class OAuthTokenResponseParser {
  private OAuthTokenResponseParser() {}

  private static final String SCOPE = "scope";
  private static final String ACCESS_TOKEN = "access_token";
  private static final String TOKEN_TYPE = "token_type";
  private static final String EXPIRES_IN = "expires_in";
  private static final String ISSUED_TOKEN_TYPE = "issued_token_type";

  public static void toJson(OAuthTokenResponse response, JsonGenerator gen) throws IOException {
    response.validate();

    gen.writeStartObject();

    gen.writeStringProperty(ACCESS_TOKEN, response.token());
    gen.writeStringProperty(TOKEN_TYPE, response.tokenType());

    if (response.issuedTokenType() != null) {
      gen.writeStringProperty(ISSUED_TOKEN_TYPE, response.issuedTokenType());
    }

    if (response.expiresInSeconds() != null) {
      gen.writeNumberProperty(EXPIRES_IN, response.expiresInSeconds());
    }

    if (response.scopes() != null && !response.scopes().isEmpty()) {
      gen.writeStringProperty(SCOPE, String.join(" ", response.scopes()));
    }

    gen.writeEndObject();
  }

  public static OAuthTokenResponse fromJson(JsonNode json) {
    Preconditions.checkArgument(
        json.isObject(), "Cannot parse token response from non-object: %s", json);

    OAuthTokenResponse.Builder builder =
        OAuthTokenResponse.builder()
            .withToken(IcebergJson.getString(ACCESS_TOKEN, json))
            .withTokenType(IcebergJson.getString(TOKEN_TYPE, json))
            .withIssuedTokenType(IcebergJson.getStringOrNull(ISSUED_TOKEN_TYPE, json));

    if (json.hasNonNull(EXPIRES_IN)) {
      builder.setExpirationInSeconds(IcebergJson.getInt(EXPIRES_IN, json));
    }

    if (json.hasNonNull(SCOPE)) {
      builder.addScopes(Splitter.on(" ").splitToList(IcebergJson.getString(SCOPE, json)));
    }

    return builder.build();
  }
}
