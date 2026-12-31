/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026-2027.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.app.data

import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import tools.jackson.dataformat.yaml.YAMLMapper

/**
 * Validates YAML documents against the JSON Schemas of the application data.
 */
object SchemaSupport {
    private val mapper = YAMLMapper()

    /** The errors of the document [yaml] against the schema resource [schemaName]; empty if it is valid. */
    fun errors(schemaName: String, yaml: String): List<String> {
        val stream = SchemaSupport::class.java.getResourceAsStream("/org/pcsoft/app/hocal/app/data/$schemaName")
            ?: error("$schemaName not found on the classpath")
        val registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
        val schema = stream.use { registry.getSchema(mapper.readTree(it)) }
        return schema.validate(mapper.readTree(yaml)).map { it.toString() }
    }
}
