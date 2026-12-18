/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.model.project

import com.networknt.schema.Schema
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import tools.jackson.databind.JsonNode
import tools.jackson.dataformat.yaml.YAMLMapper
import java.nio.file.Path

/**
 * Checks `project.schema.json`, the normative JSON Schema of `project.yaml`, against the example files of this
 * package: every example under `valid/` must pass, every example under `invalid/` must be rejected, and every
 * example under `semantic/` must still pass the schema, because its fault is one the schema cannot express
 * (uniqueness across the tree, the first history entry's change) and is left to later model validation.
 */
class ProjectSchemaTest {

    companion object {
        private const val RESOURCE_ROOT = "/org/pcsoft/app/hocal/model/project"

        private val yamlMapper = YAMLMapper()
        private lateinit var schema: Schema

        /**
         * Loads `project.schema.json` once for every test of this class.
         */
        @JvmStatic
        @BeforeAll
        fun loadSchema() {
            val schemaStream = ProjectSchemaTest::class.java.getResourceAsStream("$RESOURCE_ROOT/project.schema.json")
                ?: error("project.schema.json not found on the classpath")
            val schemaNode = yamlMapper.readTree(schemaStream)
            val registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            schema = registry.getSchema(schemaNode)
        }

        private fun exampleFilesOf(directory: String): List<Path> {
            val url = ProjectSchemaTest::class.java.getResource("$RESOURCE_ROOT/$directory")
                ?: error("Resource directory '$directory' not found on the classpath")
            return Path.of(url.toURI()).toFile().listFiles()
                ?.filter { it.isFile }
                ?.sortedBy { it.name }
                ?.map { it.toPath() }
                ?: emptyList()
        }

        private fun readYaml(path: Path): JsonNode = yamlMapper.readTree(path.toFile())
    }

    /**
     * Use case: `project.schema.json` must be a syntactically well-formed JSON Schema of dialect 2020-12; a
     * malformed schema would already have failed while it was loaded in [loadSchema], and the simplest possible
     * project must pass it.
     */
    @Test
    fun `schema file is a well formed JSON Schema`() {
        assertNotNull(schema)
        val errors = schema.validate(readYaml(exampleFilesOf("valid").first { it.fileName.toString() == "empty-project.yaml" }))
        assertTrue(errors.isEmpty()) { "Expected the empty project to be valid, but got: $errors" }
    }

    /**
     * Use case: every example that represents a structurally correct `project.yaml` - an empty project, nested
     * folders, a media file with several history entries, an unknown change type - must pass the schema without
     * any reported error.
     */
    @TestFactory
    fun `every valid example passes the schema`(): List<DynamicTest> =
        exampleFilesOf("valid").map { path ->
            DynamicTest.dynamicTest(path.fileName.toString()) {
                val errors = schema.validate(readYaml(path))
                assertTrue(errors.isEmpty()) { "Expected ${path.fileName} to be valid, but got: $errors" }
            }
        }

    /**
     * Use case: every example with a structural fault - a missing field, a wrong type, a bad UUID, a forbidden
     * character in a name, a missing change type, an unknown property, an empty history, an invalid extension -
     * must be rejected by the schema with at least one reported error.
     */
    @TestFactory
    fun `every invalid example fails the schema`(): List<DynamicTest> =
        exampleFilesOf("invalid").map { path ->
            DynamicTest.dynamicTest(path.fileName.toString()) {
                val errors = schema.validate(readYaml(path))
                assertTrue(errors.isNotEmpty()) { "Expected ${path.fileName} to be rejected by the schema, but it passed" }
            }
        }

    /**
     * Use case: every example whose fault is purely semantic - a duplicate UUID, a duplicate name under one
     * folder, a first history entry whose change is not `original` - is structurally correct and must still pass
     * the schema; rejecting such a file is the task of the model validation added in a later implementation plan.
     */
    @TestFactory
    fun `every semantic example still passes the schema`(): List<DynamicTest> =
        exampleFilesOf("semantic").map { path ->
            DynamicTest.dynamicTest(path.fileName.toString()) {
                val errors = schema.validate(readYaml(path))
                assertTrue(errors.isEmpty()) { "Expected ${path.fileName} to pass the schema, but got: $errors" }
            }
        }
}
