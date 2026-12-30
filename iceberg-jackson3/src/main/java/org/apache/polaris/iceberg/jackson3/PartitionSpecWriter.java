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

import org.apache.iceberg.PartitionField;
import org.apache.iceberg.PartitionSpec;
import tools.jackson.core.JsonGenerator;

/** Write bound specs directly, including historical fields from earlier schemas. */
public final class PartitionSpecWriter {
  private PartitionSpecWriter() {}

  public static void write(PartitionSpec spec, JsonGenerator generator) {
    generator.writeStartObject();
    generator.writeNumberProperty("spec-id", spec.specId());
    generator.writeName("fields");
    writeFields(spec, generator);
    generator.writeEndObject();
  }

  /** Format v1 metadata also includes the default spec as a bare array. */
  public static void writeFields(PartitionSpec spec, JsonGenerator generator) {
    generator.writeStartArray();
    for (PartitionField field : spec.fields()) {
      generator.writeStartObject();
      generator.writeStringProperty("name", field.name());
      generator.writeStringProperty("transform", field.transform().toString());
      generator.writeNumberProperty("source-id", field.sourceId());
      generator.writeNumberProperty("field-id", field.fieldId());
      generator.writeEndObject();
    }
    generator.writeEndArray();
  }
}
