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
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.iceberg.BaseFileScanTask;
import org.apache.iceberg.DataFile;
import org.apache.iceberg.DeleteFile;
import org.apache.iceberg.FileScanTask;
import org.apache.iceberg.Jackson3ContentFileParser;
import org.apache.iceberg.Jackson3SchemaParser;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.Schema;
import org.apache.iceberg.expressions.Expression;
import org.apache.iceberg.expressions.Jackson3ExpressionParser;
import org.apache.iceberg.expressions.ResidualEvaluator;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// Adapted from org.apache.iceberg.rest.RESTFileScanTaskParser for Jackson 3.
class RESTFileScanTaskParser {
  private static final String DATA_FILE = "data-file";
  private static final String DELETE_FILE_REFERENCES = "delete-file-references";
  private static final String RESIDUAL_FILTER = "residual-filter";

  private RESTFileScanTaskParser() {}

  public static void toJson(
      FileScanTask fileScanTask,
      Set<Integer> deleteFileReferences,
      PartitionSpec partitionSpec,
      JsonGenerator generator)
      throws IOException {
    Preconditions.checkArgument(fileScanTask != null, "Invalid file scan task: null");
    Preconditions.checkArgument(generator != null, "Invalid JSON generator: null");

    generator.writeStartObject();
    generator.writeName(DATA_FILE);
    Jackson3ContentFileParser.toJson(fileScanTask.file(), partitionSpec, generator);
    if (deleteFileReferences != null && !deleteFileReferences.isEmpty()) {
      IcebergJson.writeIntegerArray(DELETE_FILE_REFERENCES, deleteFileReferences, generator);
    }

    if (fileScanTask.residual() != null) {
      generator.writeName(RESIDUAL_FILTER);
      Jackson3ExpressionParser.toJson(fileScanTask.residual(), generator);
    }

    generator.writeEndObject();
  }

  public static FileScanTask fromJson(
      JsonNode jsonNode,
      List<DeleteFile> allDeleteFiles,
      Map<Integer, PartitionSpec> specsById,
      boolean isCaseSensitive) {
    Preconditions.checkArgument(jsonNode != null, "Invalid JSON node for file scan task: null");
    Preconditions.checkArgument(
        jsonNode.isObject(), "Invalid JSON node for file scan task: non-object (%s)", jsonNode);

    DataFile dataFile =
        (DataFile)
            Jackson3ContentFileParser.fromJson(IcebergJson.get(DATA_FILE, jsonNode), specsById);
    int specId = dataFile.specId();

    DeleteFile[] deleteFiles = null;
    if (jsonNode.hasNonNull(DELETE_FILE_REFERENCES)) {
      List<Integer> indices = IcebergJson.getIntegerList(DELETE_FILE_REFERENCES, jsonNode);
      Preconditions.checkArgument(
          indices.isEmpty() || Collections.max(indices) < allDeleteFiles.size(),
          "Invalid delete file references: %s, expected indices < %s",
          indices,
          allDeleteFiles.size());
      deleteFiles = indices.stream().map(allDeleteFiles::get).toArray(DeleteFile[]::new);
    }

    Expression filter = null;
    // An explicit null residual-filter is intentionally rejected to stay aligned with the OpenAPI
    // spec, where residual-filter is a non-nullable expression: has() + fromJson throws rather than
    // dropping the residual.
    if (jsonNode.has(RESIDUAL_FILTER)) {
      filter = Jackson3ExpressionParser.fromJson(jsonNode.get(RESIDUAL_FILTER));
    }

    String schemaString = schemaJson(specsById.get(specId).schema());
    String specString = specJson(specsById.get(specId));
    ResidualEvaluator boundResidual =
        ResidualEvaluator.of(specsById.get(specId), filter, isCaseSensitive);

    return new BaseFileScanTask(dataFile, deleteFiles, schemaString, specString, boundResidual);
  }

  // BaseFileScanTask requires these two strings as constructor arguments.
  private static final JsonMapper MAPPER = JsonMapper.builder().build();

  private static String schemaJson(Schema schema) {
    StringWriter out = new StringWriter();
    try (JsonGenerator generator = MAPPER.createGenerator(out)) {
      Jackson3SchemaParser.toJson(schema, generator);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return out.toString();
  }

  private static String specJson(PartitionSpec spec) {
    StringWriter out = new StringWriter();
    try (JsonGenerator generator = MAPPER.createGenerator(out)) {
      PartitionSpecWriter.write(spec, generator);
    }
    return out.toString();
  }
}
