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

package org.pcsoft.app.hocal.app.ui.window

import org.pcsoft.app.hocal.app.ui.dialog.ExportCollision
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Writes the content of media of the project into files: the work behind "Export" of the main window, which asks the user
 * for the destination and calls this.
 *
 * Nothing here changes the project. Everything has to be called on the FX thread, because the content is read through
 * the [ProjectManager].
 */
internal object MediaExport {
    /**
     * The file name an export of [medium] proposes: its name as stored plus the extension of its current version, the
     * name only if it has no version.
     */
    fun fileName(medium: ProjectMediaModel): String {
        val name = medium.name ?: ""
        val extension = medium.historyModels.lastOrNull()?.extension
        return if (extension.isNullOrEmpty()) name else "$name.$extension"
    }

    /**
     * Writes the current content of [medium] into [target], replacing a file that exists; the system file chooser has
     * asked about that. Does not mark the project as modified, because the project does not change. Has to be called on
     * the FX thread.
     *
     * @return the failure, empty if the medium was written; a half written file is removed again
     */
    fun toFile(medium: ProjectMediaModel, target: Path): List<ExportFailure> = listOfNotNull(write(medium, target))

    /**
     * Writes the current content of every medium of [media] into [folder] under its stored name and extension, see
     * [fileName]. If files of these names exist in the folder already, [onCollision] is asked ONCE with the names
     * of all of them: [ExportCollision.RENAME] gives the exported file another name, [ExportCollision.OVERWRITE]
     * replaces the file, [ExportCollision.SKIP] does not write that medium, [ExportCollision.CANCEL] writes nothing.
     * A medium that cannot be written does not stop the others. Does not mark the project as modified. Has to be called on
     * the FX thread.
     *
     * @return the media that could not be written, empty if all were written or skipped
     */
    fun toFolder(media: List<ProjectMediaModel>, folder: Path, onCollision: (List<String>) -> ExportCollision): List<ExportFailure> {
        val existing = media.map(::fileName).filter { Files.exists(folder.resolve(it)) }
        val policy = if (existing.isEmpty()) ExportCollision.RENAME else onCollision(existing)
        if (policy == ExportCollision.CANCEL) return emptyList()
        val used = HashSet<String>()
        val failures = ArrayList<ExportFailure>()
        for (medium in media) {
            val file = fileName(medium)
            val taken = Files.exists(folder.resolve(file)) || file.lowercase() in used
            val target = when {
                !taken || (policy == ExportCollision.OVERWRITE && file.lowercase() !in used) -> folder.resolve(file)
                policy == ExportCollision.SKIP -> continue
                else -> folder.resolve(freeName(folder, medium, used))
            }
            used.add(target.fileName.toString().lowercase())
            write(medium, target)?.let(failures::add)
        }
        return failures
    }

    // The name with ` (2)`, ` (3)` and so on in front of the extension, the first that neither exists nor was used.
    private fun freeName(folder: Path, medium: ProjectMediaModel, used: Set<String>): String {
        val extension = medium.historyModels.lastOrNull()?.extension
        val suffix = if (extension.isNullOrEmpty()) "" else ".$extension"
        return generateSequence(2) { it + 1 }
            .map { "${medium.name ?: ""} ($it)$suffix" }
            .first { !Files.exists(folder.resolve(it)) && it.lowercase() !in used }
    }

    // Copies the content of the current version; a file that failed half way is deleted, so no broken file stays.
    private fun write(medium: ProjectMediaModel, target: Path): ExportFailure? =
        try {
            val entry = medium.historyModels.lastOrNull() ?: throw NoSuchElementException("The medium has no version")
            // Resolved before anything is written, so a medium without content leaves an existing file untouched.
            val content = ProjectManager.resolveContent(entry)
            try {
                content.use { Files.copy(it, target, StandardCopyOption.REPLACE_EXISTING) }
            } catch (e: Exception) {
                runCatching { Files.deleteIfExists(target) }
                throw e
            }
            null
        } catch (e: Exception) {
            ExportFailure(medium.name ?: "", e)
        }
}
