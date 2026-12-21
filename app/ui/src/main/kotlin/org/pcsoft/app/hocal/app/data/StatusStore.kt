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

package org.pcsoft.app.hocal.app.data

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Properties

/**
 * Reads and writes the status file, a properties file in UTF-8.
 *
 * Nothing here ever throws to the caller: a file that is missing or cannot be read gives the default values and is
 * written anew; a file that cannot be written is reported in the log and the application goes on. Log levels: `INFO`
 * when the file was read or written, `DEBUG` with the values, `WARN` whenever something went wrong.
 *
 * @property file the status file, normally [AppHome.statusFile]
 * @param logger the logger to report to
 */
class StatusStore(
    val file: Path,
    private val logger: Logger = LoggerFactory.getLogger(StatusStore::class.java),
) {

    /**
     * Reads the status of the main window. If the file is missing or cannot be read, the default status is returned and
     * written into the file, which is created or overwritten.
     *
     * @return the status of the main window
     */
    fun load(): MainWindowStatus {
        if (!Files.exists(file)) {
            logger.info("Status file {} is missing, the defaults are used", file)
            write(Properties(), MainWindowStatus.DEFAULT)
            return MainWindowStatus.DEFAULT
        }
        val properties = try {
            readProperties()
        } catch (e: Exception) {
            logger.warn("Status file {} cannot be read, the defaults are used and the file is overwritten", file, e)
            write(Properties(), MainWindowStatus.DEFAULT)
            return MainWindowStatus.DEFAULT
        }
        val result = MainWindowStatus.readFrom(properties)
        result.problems.forEach { logger.warn("Status file {}: {}, the default is used", file, it) }
        logger.info("Status file {} was read", file)
        logger.debug("Status read from {}: {}", file, result.status)
        return result.status
    }

    /**
     * Writes the status of the main window. Entries of the file that do not belong to it stay as they are; a file
     * that cannot be read is overwritten.
     *
     * @param status the status to write
     */
    fun save(status: MainWindowStatus) {
        val properties = try {
            if (Files.exists(file)) readProperties() else Properties()
        } catch (e: Exception) {
            logger.warn("Status file {} cannot be read and is overwritten", file, e)
            Properties()
        }
        write(properties, status)
    }

    private fun readProperties(): Properties =
        Files.newBufferedReader(file, StandardCharsets.UTF_8).use { reader -> Properties().apply { load(reader) } }

    private fun write(properties: Properties, status: MainWindowStatus) {
        MainWindowStatus.writeTo(properties, status)
        try {
            val directory = file.toAbsolutePath().parent
            Files.createDirectories(directory)
            val temporary = Files.createTempFile(directory, file.fileName.toString(), ".tmp")
            try {
                Files.newBufferedWriter(temporary, StandardCharsets.UTF_8).use { it.write(render(properties)) }
                try {
                    Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING)
                }
            } finally {
                Files.deleteIfExists(temporary)
            }
            logger.info("Status file {} was written", file)
            logger.debug("Status written to {}: {}", file, status)
        } catch (e: Exception) {
            logger.warn("Status file {} cannot be written", file, e)
        }
    }

    /** Renders the properties with sorted keys, so the file stays stable and readable. */
    private fun render(properties: Properties): String {
        val buffer = java.io.StringWriter()
        properties.store(buffer, "Hocal AI status")
        // The first two lines are the comment and a time stamp the JDK adds; the entries follow in a random order.
        val entries = buffer.toString().lineSequence().filterNot { it.startsWith("#") || it.isBlank() }.sorted()
        return "# Hocal AI status\n" + entries.joinToString("\n", postfix = "\n")
    }
}
