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
import org.apache.iceberg.catalog.CatalogObjectIdentifier;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.catalog.CatalogObjectIdentifierParser for Jackson 3.
/**
 * Parses {@link CatalogObjectIdentifier} from its JSON representation used by the REST catalog.
 *
 * <p>{@code CatalogObjectIdentifier.of("accounting", "tax", "paid")} serializes to {@code
 * ["accounting", "tax", "paid"]}.
 */
final class CatalogObjectIdentifierParser {

  private CatalogObjectIdentifierParser() {}

  public static void toJson(CatalogObjectIdentifier identifier, JsonGenerator generator)
      throws IOException {
    Preconditions.checkArgument(null != identifier, "Invalid catalog object identifier: null");
    generator.writeArray(identifier.levels(), 0, identifier.length());
  }

  public static CatalogObjectIdentifier fromJson(JsonNode node) {
    return CatalogObjectIdentifier.of(IcebergJson.getStringArray(node));
  }
}
