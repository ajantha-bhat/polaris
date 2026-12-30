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

// Adapted from org.apache.iceberg.LabelsParser for Jackson 3.
public class Jackson3LabelsParser {
  private static final String OBJECT_LABELS = "object-labels";
  private static final String FIELDS = "fields";

  private Jackson3LabelsParser() {}

  public static void toJson(Labels labels, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != labels, "Invalid labels: null");

    gen.writeStartObject();

    if (!labels.objectLabels().isEmpty()) {
      IcebergJson.writeStringMap(OBJECT_LABELS, labels.objectLabels(), gen);
    }

    if (!labels.fields().isEmpty()) {
      gen.writeArrayPropertyStart(FIELDS);
      for (FieldLabel fieldLabel : labels.fields()) {
        Jackson3FieldLabelParser.toJson(fieldLabel, gen);
      }

      gen.writeEndArray();
    }

    gen.writeEndObject();
  }

  public static Labels fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse labels from null object");

    ImmutableLabels.Builder builder = ImmutableLabels.builder();

    if (json.hasNonNull(OBJECT_LABELS)) {
      builder.objectLabels(IcebergJson.getStringMap(OBJECT_LABELS, json));
    }

    if (json.hasNonNull(FIELDS)) {
      builder.fields(IcebergJson.getObjectList(FIELDS, json, Jackson3FieldLabelParser::fromJson));
    }

    return builder.build();
  }
}
