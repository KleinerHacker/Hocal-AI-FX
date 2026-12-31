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

package org.pcsoft.app.hocal.app.ui.window

import org.pcsoft.app.hocal.app.util.FileNames
import org.pcsoft.app.hocal.app.ui.dialog.ExportCollision
import org.pcsoft.app.hocal.fx.model.ExportItem
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.nio.file.Files
import java.nio.file.Path

/**
 * Plans an export of media of the project: which medium is written to which file. The work behind "Export" of the main
 * window asks the user for the destination, lets this decide the file names and hands the plan to the
 * [org.pcsoft.app.hocal.fx.model.ProjectManager], which writes the files in the background.
 *
 * Nothing here changes the project or writes a file. Everything has to be called on the FX thread, because it reads the
 * models.
 */
internal object MediaExport {
    /**
     * The file name an export of [medium] proposes: its name, made usable for a file system (see [FileNames]), plus the
     * extension of its current version, the name only if it has no version.
     */
    fun fileName(medium: ProjectMediaModel): String {
        val name = FileNames.sanitize(medium.name ?: "")
        val extension = medium.historyModels.lastOrNull()?.extension
        return if (extension.isNullOrEmpty()) name else "$name.$extension"
    }

    /** The plan for [medium] into [target], which replaces a file that exists; the system file chooser has asked about that. */
    fun toFile(medium: ProjectMediaModel, target: Path): List<ExportItem> = listOf(ExportItem(medium, target))

    /**
     * The plan for every medium of [media] into [folder] under its stored name and extension, see [fileName]. If files of
     * these names exist in the folder already, [onCollision] is asked ONCE with the names of all of them:
     * [ExportCollision.RENAME] gives the exported file another name, [ExportCollision.OVERWRITE] replaces the file,
     * [ExportCollision.SKIP] leaves that medium out.
     *
     * @return the plan, `null` if the user chose [ExportCollision.CANCEL] and nothing is exported
     */
    fun toFolder(media: List<ProjectMediaModel>, folder: Path, onCollision: (List<String>) -> ExportCollision): List<ExportItem>? {
        val existing = media.map(::fileName).filter { Files.exists(folder.resolve(it)) }
        val policy = if (existing.isEmpty()) ExportCollision.RENAME else onCollision(existing)
        if (policy == ExportCollision.CANCEL) return null
        val used = HashSet<String>()
        val items = ArrayList<ExportItem>()
        for (medium in media) {
            val file = fileName(medium)
            val taken = Files.exists(folder.resolve(file)) || file.lowercase() in used
            val target = when {
                !taken || (policy == ExportCollision.OVERWRITE && file.lowercase() !in used) -> folder.resolve(file)
                policy == ExportCollision.SKIP -> continue
                else -> folder.resolve(freeName(folder, medium, used))
            }
            used.add(target.fileName.toString().lowercase())
            items += ExportItem(medium, target)
        }
        return items
    }

    // The name with ` (2)`, ` (3)` and so on in front of the extension, the first that neither exists nor was used.
    private fun freeName(folder: Path, medium: ProjectMediaModel, used: Set<String>): String {
        val extension = medium.historyModels.lastOrNull()?.extension
        val suffix = if (extension.isNullOrEmpty()) "" else ".$extension"
        return generateSequence(2) { it + 1 }
            .map { "${FileNames.sanitize(medium.name ?: "")} ($it)$suffix" }
            .first { !Files.exists(folder.resolve(it)) && it.lowercase() !in used }
    }
}
