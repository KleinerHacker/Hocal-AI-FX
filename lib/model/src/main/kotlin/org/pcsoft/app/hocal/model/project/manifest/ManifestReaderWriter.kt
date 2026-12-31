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

import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.snakeyaml.engine.v2.api.LoadSettings
import tools.jackson.core.JacksonException
import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.core.StreamReadFeature
import tools.jackson.core.StreamWriteFeature
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.ValueDeserializer
import tools.jackson.databind.module.SimpleModule
import tools.jackson.dataformat.yaml.YAMLFactory
import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.dataformat.yaml.YAMLWriteFeature
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.format.DateTimeParseException

/**
 * Reads `manifest.yaml`, the manifest of a Hocal AI project file, into plain [Project] data.
 *
 * Reading is strict: an unknown or missing field, a wrong type and a malformed UUID or timestamp are
 * structural faults. Names, limits and uniqueness are not checked here.
 */
object ManifestReader {

    /**
     * Reads a [Project] from [input]. The stream is left open.
     *
     * @throws ManifestException if the content is no well-formed manifest.
     */
    fun read(input: InputStream): Project =
        try {
            mapper.readValue(input, Project::class.java)
        } catch (e: JacksonException) {
            throw wrapped(e)
        }

    /**
     * Reads a [Project] from [yaml], for tests and error messages.
     *
     * @throws ManifestException if the content is no well-formed manifest.
     */
    fun readString(yaml: String): Project = read(ByteArrayInputStream(yaml.toByteArray(StandardCharsets.UTF_8)))
}

/**
 * Writes plain [Project] data as `manifest.yaml`, the manifest of a Hocal AI project file.
 */
object ManifestWriter {

    /**
     * Writes [project] to [output]. The stream is left open.
     *
     * @throws ManifestException if the project cannot be expressed as a manifest.
     */
    fun write(project: Project, output: OutputStream) {
        try {
            mapper.writeValue(output, project)
        } catch (e: JacksonException) {
            throw wrapped(e)
        }
    }

    /**
     * Writes [project] to a YAML string, for tests and error messages.
     *
     * @throws ManifestException if the project cannot be expressed as a manifest.
     */
    fun writeString(project: Project): String {
        val output = ByteArrayOutputStream()
        write(project, output)
        return output.toString(StandardCharsets.UTF_8)
    }
}

// Handing over own settings would also switch on duplicate key detection; reading stays as it was.
// The parser stops at 3 MiB by default, which a large project exceeds, so its limit is raised.
private val factory: YAMLFactory = YAMLFactory.builder()
    .loadSettings(
        LoadSettings.builder()
            .setCodePointLimit(ProjectFileFormat.MANIFEST_MAX_SIZE)
            .setAllowDuplicateKeys(true)
            .build(),
    )
    .build()

/**
 * The mapper of [ManifestReader] and [ManifestWriter]. It binds through the plain `@JsonCreator` constructor
 * of the model classes, every parameter named by its own explicit `@JsonProperty` - no Kotlin-specific
 * Jackson module is used, and no reflective constructor-parameter-name discovery is needed either; this is
 * also what makes `required = true` enforced, which it is not for a setter alone. `Instant` is already
 * written as an ISO-8601 UTC string and `UUID` already lower case by Jackson's own defaults.
 * [YAMLWriteFeature.USE_NATIVE_TYPE_ID] is disabled, because it is enabled by default and would otherwise
 * write `HistoryEntryData`'s `type` discriminator as a YAML tag (`!<original>`) instead of as the plain `type`
 * property the schema defines.
 */
private val mapper: YAMLMapper = YAMLMapper.builder(factory)
    .addModule(SimpleModule().apply { addDeserializer(Instant::class.java, StrictInstantDeserializer()) })
    .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
    .disable(StreamReadFeature.AUTO_CLOSE_SOURCE)
    .disable(StreamWriteFeature.AUTO_CLOSE_TARGET)
    .disable(YAMLWriteFeature.USE_NATIVE_TYPE_ID)
    .build()

private fun wrapped(e: JacksonException): ManifestException {
    val position = e.location?.let { "line ${it.lineNr}, column ${it.columnNr}" }
    return ManifestException(e.message ?: "Malformed manifest.yaml", position = position, cause = e)
}

/**
 * Reads an [Instant] from an ISO-8601 string only. Jackson's own default `Instant` handling also
 * accepts a plain number as an epoch value regardless of configuration, which would silently turn a
 * structural fault - a number where `manifest.yaml` requires a timestamp string - into a valid instant
 * instead of failing on it.
 */
private class StrictInstantDeserializer : ValueDeserializer<Instant>() {

    override fun deserialize(p: JsonParser, ctxt: DeserializationContext): Instant {
        if (p.currentToken() != JsonToken.VALUE_STRING) {
            return ctxt.reportInputMismatch(Instant::class.java, "Expected an ISO-8601 timestamp string, got ${p.currentToken()}")
        }
        return try {
            Instant.parse(p.string)
        } catch (e: DateTimeParseException) {
            ctxt.reportInputMismatch(Instant::class.java, "Malformed timestamp '${p.string}': ${e.message}")
        }
    }
}
