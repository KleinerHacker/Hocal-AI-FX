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
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path

/**
 * Reads and writes the status file, a YAML file in UTF-8 described by `status.schema.json`.
 *
 * Nothing here ever throws to the caller: a file that is missing or cannot be read gives the default values and is
 * written anew; a single unusable value gives its default; a file that cannot be written is reported in the log and the
 * application goes on. Log levels: `INFO` when the file was read or written, `DEBUG` with the values, `WARN` whenever
 * something went wrong.
 *
 * @property file the status file, normally [AppHome.statusFile]
 * @param logger the logger to report to
 */
class StatusStore(
    val file: Path,
    private val logger: Logger = LoggerFactory.getLogger(StatusStore::class.java),
) {
    private val yaml = YamlFile(file, "Status", logger)

    /**
     * Reads the status of the main window. If the file is missing or cannot be read, the default status is returned and
     * written into the file, which is created or overwritten.
     *
     * @return the status of the main window
     */
    fun load(): MainWindowStatus {
        val problems = mutableListOf<String>()
        val document = yaml.read(StatusDocument::class.java, problems)
            ?: return MainWindowStatus.DEFAULT.also { yaml.write(ApplicationStatus(it)) }
        val status = MainWindowStatus.of(document.mainWindow, problems)
        report(problems, status)
        return status
    }

    /**
     * Reads the status of the image editor window. A file that is missing or cannot be read gives the default status
     * and stays as it is.
     *
     * @return the status of the image editor window
     */
    fun loadImageEditorWindow(): ImageEditorWindowStatus {
        val problems = mutableListOf<String>()
        val document = yaml.read(StatusDocument::class.java, problems) ?: return ImageEditorWindowStatus.DEFAULT
        val status = ImageEditorWindowStatus.of(document.imageEditorWindow, problems)
        report(problems, status)
        return status
    }

    /**
     * Reads the status of the video window. A file that is missing or cannot be read gives the default status and stays
     * as it is.
     *
     * @return the status of the video window
     */
    fun loadVideoEditorWindow(): VideoEditorWindowStatus {
        val problems = mutableListOf<String>()
        val document = yaml.read(StatusDocument::class.java, problems) ?: return VideoEditorWindowStatus.DEFAULT
        val status = VideoEditorWindowStatus.of(document.videoEditorWindow, problems)
        report(problems, status)
        return status
    }

    /**
     * Writes the status of the main window; the file is written as a whole, the entries of other windows are kept.
     *
     * @param status the status to write
     */
    fun save(status: MainWindowStatus) {
        yaml.write(stored().copy(mainWindow = status))
    }

    /**
     * Writes the status of the image editor window; the file is written as a whole, the entries of other windows are
     * kept.
     *
     * @param status the status to write
     */
    fun save(status: ImageEditorWindowStatus) {
        yaml.write(stored().copy(imageEditorWindow = status))
    }

    /**
     * Writes the status of the video window; the file is written as a whole, the entries of other windows are kept.
     *
     * @param status the status to write
     */
    fun save(status: VideoEditorWindowStatus) {
        yaml.write(stored().copy(videoEditorWindow = status))
    }

    // What the file holds at the moment; what is unusable in it was reported when it was loaded.
    private fun stored(): ApplicationStatus {
        if (!Files.exists(file)) return ApplicationStatus()
        val problems = mutableListOf<String>()
        val document = yaml.read(StatusDocument::class.java, problems) ?: return ApplicationStatus()
        return ApplicationStatus(
            mainWindow = MainWindowStatus.of(document.mainWindow, problems),
            imageEditorWindow = document.imageEditorWindow?.let { ImageEditorWindowStatus.of(it, problems) },
            videoEditorWindow = document.videoEditorWindow?.let { VideoEditorWindowStatus.of(it, problems) },
        )
    }

    private fun report(problems: List<String>, status: Any) {
        problems.forEach { logger.warn("Status file {}: {}", file, it) }
        logger.info("Status file {} was read", file)
        logger.debug("Status read from {}: {}", file, status)
    }
}
