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
package org.apache.iceberg;

import java.io.IOException;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.polaris.iceberg.jackson3.IcebergJson;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.FieldLabelParser for Jackson 3.
public class Jackson3FieldLabelParser {
  private static final String FIELD_ID = "field-id";
  private static final String LABELS = "labels";

  private Jackson3FieldLabelParser() {}

  public static void toJson(FieldLabel fieldLabel, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != fieldLabel, "Invalid field labels: null");

    gen.writeStartObject();

    gen.writeNumberProperty(FIELD_ID, fieldLabel.fieldId());
    IcebergJson.writeStringMap(LABELS, fieldLabel.labels(), gen);

    gen.writeEndObject();
  }

  public static FieldLabel fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse field labels from null object");

    return ImmutableFieldLabel.builder()
        .fieldId(IcebergJson.getInt(FIELD_ID, json))
        .labels(IcebergJson.getStringMap(LABELS, json))
        .build();
  }
}
