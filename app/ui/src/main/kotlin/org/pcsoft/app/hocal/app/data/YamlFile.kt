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

import org.slf4j.Logger
import tools.jackson.core.JsonToken
import tools.jackson.dataformat.yaml.YAMLMapper
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * One YAML file of the application data, read into the data class of its structure and written atomically in UTF-8.
 *
 * Nothing here ever throws to the caller. Log levels: `INFO` when the file was read as missing or was written, `DEBUG`
 * with the content, `WARN` whenever something went wrong.
 *
 * @property file the file
 * @param kind what the file holds, the start of every log message, for example "Status"
 * @param logger the logger to report to
 */
internal class YamlFile(val file: Path, private val kind: String, private val logger: Logger) {

    private val mapper = YAMLMapper()

    /**
     * Reads the file.
     *
     * @param type the data class of the structure of the file, whose fields are read tolerantly
     * @param problems takes one text per value that cannot be used
     * @return the content; `null` if the file is missing, cannot be read or holds no mapping, which is logged
     */
    fun <T : Any> read(type: Class<T>, problems: MutableList<String>): T? {
        if (!Files.exists(file)) {
            logger.info("$kind file {} is missing, the defaults are used", file)
            return null
        }
        return try {
            mapper.createParser(Files.readString(file, StandardCharsets.UTF_8)).use { parser ->
                if (parser.nextToken() == JsonToken.START_OBJECT) {
                    mapper.readerFor(type).withAttribute(YamlProblems.ATTRIBUTE, problems).readValue<T>(parser)
                } else {
                    logger.warn("$kind file {} holds no mapping, the defaults are used and the file is overwritten", file)
                    null
                }
            }
        } catch (e: Exception) {
            logger.warn("$kind file {} cannot be read, the defaults are used and the file is overwritten", file, e)
            null
        }
    }

    /**
     * Writes [document] into the file, which replaces its former content as a whole. The folder is created if needed.
     * A file that cannot be written is reported in the log.
     *
     * @param document the data object to write
     */
    fun write(document: Any) {
        try {
            val text = mapper.writeValueAsString(document)
            val directory = file.toAbsolutePath().parent
            Files.createDirectories(directory)
            val temporary = Files.createTempFile(directory, file.fileName.toString(), ".tmp")
            try {
                Files.writeString(temporary, text, StandardCharsets.UTF_8)
                try {
                    Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING)
                }
            } finally {
                Files.deleteIfExists(temporary)
            }
            logger.info("$kind file {} was written", file)
            logger.debug("$kind written to {}: {}", file, document)
        } catch (e: Exception) {
            logger.warn("$kind file {} cannot be written", file, e)
        }
    }
}
