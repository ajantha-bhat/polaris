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
import java.util.List;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.relocated.com.google.common.collect.Lists;
import org.apache.iceberg.rest.requests.CommitTransactionRequest;
import org.apache.iceberg.rest.requests.UpdateTableRequest;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.requests.CommitTransactionRequestParser for Jackson 3.
final class CommitTransactionRequestParser {
  private static final String TABLE_CHANGES = "table-changes";

  private CommitTransactionRequestParser() {}

  public static void toJson(CommitTransactionRequest request, JsonGenerator gen)
      throws IOException {
    Preconditions.checkArgument(null != request, "Invalid commit transaction request: null");

    gen.writeStartObject();
    gen.writeName(TABLE_CHANGES);
    gen.writeStartArray();

    for (UpdateTableRequest tableChange : request.tableChanges()) {
      UpdateTableRequestParser.toJson(tableChange, gen);
    }

    gen.writeEndArray();
    gen.writeEndObject();
  }

  public static CommitTransactionRequest fromJson(JsonNode json) {
    Preconditions.checkArgument(
        null != json, "Cannot parse commit transaction request from null object");

    List<UpdateTableRequest> tableChanges = Lists.newArrayList();
    JsonNode changes = IcebergJson.get(TABLE_CHANGES, json);

    Preconditions.checkArgument(
        changes.isArray(), "Cannot parse commit transaction request from non-array: %s", changes);

    for (JsonNode node : changes) {
      tableChanges.add(UpdateTableRequestParser.fromJson(node));
    }

    return new CommitTransactionRequest(tableChanges);
  }
}
