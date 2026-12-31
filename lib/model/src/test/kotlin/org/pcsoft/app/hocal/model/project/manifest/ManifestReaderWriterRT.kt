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

package org.pcsoft.app.hocal.model.project.manifest

import com.networknt.schema.Schema
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import tools.jackson.dataformat.yaml.YAMLMapper
import java.nio.file.Path

/**
 * Regression test spanning [ManifestReader], [ManifestWriter] and the JSON Schema of the manifest: every example of
 * `valid/` is read, written back and compared against the original as a YAML tree, so formatting
 * differences (indentation, list style) do not cause a false failure, and the schema accepts every
 * rewritten file.
 */
class ManifestReaderWriterRT {

    companion object {
        private const val RESOURCE_ROOT = "/org/pcsoft/app/hocal/model/project"

        private val treeMapper = YAMLMapper()
        private lateinit var schema: Schema

        @JvmStatic
        @BeforeAll
        fun loadSchema() {
            val schemaStream = ManifestReaderWriterRT::class.java.getResourceAsStream("$RESOURCE_ROOT/manifest.schema.json")
                ?: error("manifest.schema.json not found on the classpath")
            val schemaNode = treeMapper.readTree(schemaStream)
            val registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            schema = registry.getSchema(schemaNode)
        }

        private fun validExampleFiles(): List<Path> {
            val url = ManifestReaderWriterRT::class.java.getResource("$RESOURCE_ROOT/valid")
                ?: error("Resource directory 'valid' not found on the classpath")
            return Path.of(url.toURI()).toFile().listFiles()
                ?.filter { it.isFile }
                ?.sortedBy { it.name }
                ?.map { it.toPath() }
                ?: emptyList()
        }
    }

    /**
     * Use case: reading an example and writing it back produces the same document, compared as a tree
     * so that formatting is irrelevant, and the schema still accepts the rewritten document.
     */
    @TestFactory
    fun `every valid example round trips to an equal tree and still passes the schema`(): List<DynamicTest> =
        validExampleFiles().map { path ->
            DynamicTest.dynamicTest(path.fileName.toString()) {
                val original = treeMapper.readTree(path.toFile())
                val rewritten = ManifestWriter.writeString(ManifestReader.read(path.toFile().inputStream()))
                val rewrittenTree = treeMapper.readTree(rewritten)

                assertEquals(original, rewrittenTree) { "Round trip of ${path.fileName} changed the document" }

                val errors = schema.validate(rewrittenTree)
                assertTrue(errors.isEmpty()) { "Rewritten ${path.fileName} no longer passes the schema: $errors" }
            }
        }
}
