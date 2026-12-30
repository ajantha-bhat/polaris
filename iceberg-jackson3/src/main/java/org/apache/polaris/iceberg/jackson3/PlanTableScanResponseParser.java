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
import org.apache.iceberg.rest.PlanStatus;
import org.apache.iceberg.rest.credentials.Credential;
import org.apache.iceberg.rest.responses.ErrorResponse;
import org.apache.iceberg.rest.responses.PlanTableScanResponse;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.responses.PlanTableScanResponseParser for Jackson 3.
final class PlanTableScanResponseParser {
  private static final String STATUS = "status";
  private static final String PLAN_ID = "plan-id";
  private static final String PLAN_TASKS = "plan-tasks";
  private static final String STORAGE_CREDENTIALS = "storage-credentials";
  private static final String ERROR = "error";

  private PlanTableScanResponseParser() {}

  public static void toJson(PlanTableScanResponse response, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != response, "Invalid response: planTableScanResponse null");
    Preconditions.checkArgument(
        response.planStatus() != null, "Invalid response: status can not be null");
    Preconditions.checkArgument(
        specsById(response) != null, "Cannot serialize planTableScanResponse without specsById");

    gen.writeStartObject();
    gen.writeStringProperty(STATUS, response.planStatus().status());

    if (response.errorResponse() != null) {
      ErrorResponseParser.writeError(response.errorResponse(), gen);
    }

    if (response.planId() != null) {
      gen.writeStringProperty(PLAN_ID, response.planId());
    }
    if (response.planTasks() != null) {
      IcebergJson.writeStringArray(PLAN_TASKS, response.planTasks(), gen);
    }

    if (!response.credentials().isEmpty()) {
      gen.writeArrayPropertyStart(STORAGE_CREDENTIALS);
      for (Credential credential : response.credentials()) {
        CredentialParser.toJson(credential, gen);
      }

      gen.writeEndArray();
    }

    TableScanResponseParser.serializeScanTasks(
        response.fileScanTasks(), response.deleteFiles(), specsById(response), gen);

    gen.writeEndObject();
  }

  public static PlanTableScanResponse fromJson(
      JsonNode json, Map<Integer, PartitionSpec> specsById, boolean caseSensitive) {
    Preconditions.checkArgument(
        json != null && !json.isEmpty(),
        "Cannot parse planTableScan response from empty or null object");

    PlanStatus planStatus = PlanStatus.fromName(IcebergJson.getString(STATUS, json));
    ErrorResponse errorResponse = null;
    if (json.has(ERROR) && json.get(ERROR).isObject()) {
      errorResponse = ErrorResponseParser.fromJson(json);
    }

    String planId = IcebergJson.getStringOrNull(PLAN_ID, json);
    List<String> planTasks = IcebergJson.getStringListOrNull(PLAN_TASKS, json);
    List<DeleteFile> deleteFiles = TableScanResponseParser.parseDeleteFiles(json, specsById);
    List<FileScanTask> fileScanTasks =
        TableScanResponseParser.parseFileScanTasks(json, deleteFiles, specsById, caseSensitive);

    PlanTableScanResponse.Builder builder =
        PlanTableScanResponse.builder(specsById)
            .withPlanId(planId)
            .withPlanStatus(planStatus)
            .withErrorResponse(errorResponse)
            .withPlanTasks(planTasks)
            .withFileScanTasks(fileScanTasks);

    if (json.hasNonNull(STORAGE_CREDENTIALS)) {
      builder.withCredentials(LoadCredentialsResponseParser.fromJson(json).credentials());
    }
    return builder.build();
  }
}
