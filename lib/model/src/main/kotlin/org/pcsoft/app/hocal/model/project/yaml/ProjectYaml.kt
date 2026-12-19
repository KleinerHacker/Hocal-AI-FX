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

package org.pcsoft.app.hocal.model.project.yaml

import org.pcsoft.app.hocal.model.project.Project
import tools.jackson.core.JacksonException
import tools.jackson.core.StreamReadFeature
import tools.jackson.core.StreamWriteFeature
import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.module.SimpleModule
import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.dataformat.yaml.YAMLWriteFeature
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.time.Instant

/**
 * Reads and writes `project.yaml`, the root file of a Hocal AI project, from and to plain [Project]
 * data. The underlying mapper binds through the plain `@JsonCreator` constructor of the model classes,
 * every parameter named by its own explicit `@JsonProperty` - no Kotlin-specific Jackson module is
 * used, and no reflective constructor-parameter-name discovery is needed either, since every name is
 * given explicitly; this is also what makes `required = true` enforced, which it is not for a setter
 * alone. `Instant` is already written as an ISO-8601 UTC string and `UUID` already lower case by
 * Jackson's own defaults, so neither needs extra configuration for writing; [StrictInstantDeserializer]
 * only replaces the read side, since Jackson's own `Instant` handling accepts a plain number as an
 * epoch value regardless of any `CoercionConfig`. [YAMLWriteFeature.USE_NATIVE_TYPE_ID] is disabled,
 * because it is enabled by default and would otherwise write `HistoryChange`'s `type` discriminator as a
 * YAML tag (`!<original>`) instead of as the plain `type` property the schema of IP-01 defines.
 */
object ProjectYaml {

    private val mapper: YAMLMapper = YAMLMapper.builder()
        .addModule(customModule())
        .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .disable(StreamReadFeature.AUTO_CLOSE_SOURCE)
        .disable(StreamWriteFeature.AUTO_CLOSE_TARGET)
        .disable(YAMLWriteFeature.USE_NATIVE_TYPE_ID)
        .build()

    /**
     * Reads a [Project] from [input]. The stream is left open.
     */
    fun read(input: InputStream): Project =
        try {
            mapper.readValue(input, Project::class.java)
        } catch (e: JacksonException) {
            throw wrapped(e)
        }

    /**
     * Writes [project] to [output]. The stream is left open.
     */
    fun write(project: Project, output: OutputStream) {
        try {
            mapper.writeValue(output, project)
        } catch (e: JacksonException) {
            throw wrapped(e)
        }
    }

    /**
     * Reads a [Project] from [yaml], for tests and error messages.
     */
    fun readString(yaml: String): Project = read(ByteArrayInputStream(yaml.toByteArray(StandardCharsets.UTF_8)))

    /**
     * Writes [project] to a YAML string, for tests and error messages.
     */
    fun writeString(project: Project): String {
        val output = ByteArrayOutputStream()
        write(project, output)
        return output.toString(StandardCharsets.UTF_8)
    }

    private fun wrapped(e: JacksonException): ProjectYamlException {
        val position = e.location?.let { "line ${it.lineNr}, column ${it.columnNr}" }
        return ProjectYamlException(e.message ?: "Malformed project.yaml", position = position, cause = e)
    }

    private fun customModule(): SimpleModule =
        SimpleModule().apply {
            addDeserializer(Instant::class.java, StrictInstantDeserializer())
        }
}
