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

import static org.apache.iceberg.rest.responses.PolarisScanResponseAccess.specsById;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.apache.iceberg.DeleteFile;
import org.apache.iceberg.FileScanTask;
import org.apache.iceberg.PartitionSpec;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.rest.responses.FetchScanTasksResponse;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.responses.FetchScanTasksResponseParser for Jackson 3.
final class FetchScanTasksResponseParser {
  private static final String PLAN_TASKS = "plan-tasks";

  private FetchScanTasksResponseParser() {}

  public static void toJson(FetchScanTasksResponse response, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(response != null, "Invalid response: fetchScanTasksResponse null");
    Preconditions.checkArgument(
        specsById(response) != null
            || (response.fileScanTasks() == null || response.fileScanTasks().isEmpty()),
        "Cannot serialize fileScanTasks in fetchScanTasksResponse without specsById");
    gen.writeStartObject();
    if (response.planTasks() != null) {
      IcebergJson.writeStringArray(PLAN_TASKS, response.planTasks(), gen);
    }

    TableScanResponseParser.serializeScanTasks(
        response.fileScanTasks(), response.deleteFiles(), specsById(response), gen);
    gen.writeEndObject();
  }

  public static FetchScanTasksResponse fromJson(
      JsonNode json, Map<Integer, PartitionSpec> specsById, boolean caseSensitive) {
    Preconditions.checkArgument(
        json != null && !json.isEmpty(), "Invalid response: fetchScanTasksResponse null");
    List<String> planTasks = IcebergJson.getStringListOrNull(PLAN_TASKS, json);
    List<DeleteFile> deleteFiles = TableScanResponseParser.parseDeleteFiles(json, specsById);
    List<FileScanTask> fileScanTasks =
        TableScanResponseParser.parseFileScanTasks(json, deleteFiles, specsById, caseSensitive);
    return FetchScanTasksResponse.builder(specsById)
        .withPlanTasks(planTasks)
        .withFileScanTasks(fileScanTasks)
        .build();
  }
}
