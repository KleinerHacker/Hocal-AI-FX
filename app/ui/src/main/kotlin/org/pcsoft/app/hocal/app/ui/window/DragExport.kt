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

import org.pcsoft.app.hocal.app.ui.dialog.ExportCollision
import org.pcsoft.app.hocal.app.util.FileNames
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.slf4j.LoggerFactory
import java.io.InputStream
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption

/**
 * The files of what leaves the application, dragged out or copied to the clipboard of the system. A drag needs its files
 * when it starts, their content only when it leaves the window: so empty files are made first, see [prepare], and filled
 * later, see [Drag.fill]; a copy fills them at once. The content is not encrypted, whatever the project is.
 *
 * All files live in one directory of this run below [root], which a lock file marks as in use. [close] deletes it;
 * [deleteLeftovers] deletes those of runs that ended without that.
 *
 * Everything but [deleteLeftovers] has to be called on the FX thread, because it reads the models.
 *
 * @param root the directory the directory of this run is made in; the temporary directory of the system
 */
internal class DragExport(private val root: Path = Path.of(System.getProperty("java.io.tmpdir"))) : AutoCloseable {

    /**
     * The files of one drag.
     *
     * @property files what goes onto the dragboard: the files of the media or the directory of the folder
     */
    class Drag(
        private val directory: Path,
        val files: List<Path>,
        private val contents: List<Pair<Path, HistoryEntryModel>>,
    ) {
        /** Whether [fill] was called, so the files hold the content. */
        var filled = false
            private set

        /**
         * Writes the content into the empty files, once. A file whose content cannot be had is removed again.
         *
         * @param content opens the content of an entry
         */
        fun fill(content: (HistoryEntryModel) -> InputStream) {
            if (filled) return
            filled = true
            for ((file, entry) in contents) {
                try {
                    content(entry).use { Files.copy(it, file, StandardCopyOption.REPLACE_EXISTING) }
                } catch (e: Exception) {
                    logger.warn("A dragged file could not be written", e)
                    runCatching { Files.deleteIfExists(file) }
                }
            }
        }

        /** Removes the files again, for a drag that took nothing out of the application. */
        fun discard() = deleteRecursively(directory)
    }

    @Volatile
    private var session: Path? = null
    private var lock: FileChannel? = null
    private var count = 0

    /**
     * Empty files for the current version of each medium of [media], which is the last entry of its history, named after
     * the medium, see [MediaExport.fileName]; names taken by another one get a number. A medium without a version is
     * left out.
     */
    fun prepare(media: List<ProjectMediaModel>): Drag {
        val directory = newDirectory()
        val contents = placeMedia(media, directory)
        return Drag(directory, contents.map { it.first }, contents)
    }

    /**
     * A directory named after [folder] with empty files for its media, like [prepare] for media, and the directories of
     * its sub folders.
     */
    fun prepare(folder: ProjectFolderModel): Drag {
        val directory = newDirectory()
        val target = freeDirectory(directory, folder.name)
        val contents = ArrayList<Pair<Path, HistoryEntryModel>>()
        placeFolder(folder, target, contents)
        return Drag(directory, listOf(target), contents)
    }

    /**
     * A new, empty directory among those of this run, for a file the application needs for a short time.
     *
     * @throws java.io.IOException if it cannot be made.
     */
    fun emptyDirectory(): Path = newDirectory()

    /** Deletes the directory of this run with everything in it. */
    override fun close() {
        runCatching { lock?.close() }
        lock = null
        session?.let(::deleteRecursively)
        session = null
    }

    /**
     * Deletes the directories of earlier runs that are not in use any more: those whose lock file nothing holds. May be
     * called from a background thread.
     */
    @Synchronized
    fun deleteLeftovers() {
        val candidates = runCatching { Files.newDirectoryStream(root, "$PREFIX*").use { it.toList() } }.getOrDefault(emptyList())
        for (directory in candidates) {
            val lockFile = directory.resolve(LOCK_FILE)
            if (directory == session || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) continue
            if (!Files.isRegularFile(lockFile, LinkOption.NOFOLLOW_LINKS)) continue
            // Closing the channel releases the lock again; a lock held by this process makes tryLock throw.
            val unused = runCatching {
                FileChannel.open(lockFile, StandardOpenOption.WRITE).use { it.tryLock() != null }
            }.getOrDefault(false)
            if (unused) deleteRecursively(directory)
        }
    }

    @Synchronized
    private fun createSession(): Path {
        val directory = Files.createTempDirectory(root, PREFIX)
        val channel = FileChannel.open(directory.resolve(LOCK_FILE), StandardOpenOption.CREATE, StandardOpenOption.WRITE)
        channel.lock()
        lock = channel
        session = directory
        return directory
    }

    private fun newDirectory(): Path = Files.createDirectory((session ?: createSession()).resolve((++count).toString()))

    private fun placeFolder(folder: ProjectFolderModel, directory: Path, contents: MutableList<Pair<Path, HistoryEntryModel>>) {
        Files.createDirectory(directory)
        contents += placeMedia(folder.mediaModels, directory)
        for (sub in folder.folderModels) placeFolder(sub, freeDirectory(directory, sub.name), contents)
    }

    // The names are those an export into an empty folder gives, so both agree.
    private fun placeMedia(media: List<ProjectMediaModel>, directory: Path): List<Pair<Path, HistoryEntryModel>> =
        MediaExport.toFolder(media.filter { it.historyModels.isNotEmpty() }, directory) { ExportCollision.RENAME }
            .orEmpty()
            .map {
                Files.createFile(it.target)
                it.target to it.medium.historyModels.last()
            }

    // Folders of one level may have the same name, and a medium may be named like a folder.
    private fun freeDirectory(parent: Path, name: String?): Path {
        val base = FileNames.sanitize(name.orEmpty())
        return generateSequence(1) { it + 1 }
            .map { parent.resolve(if (it == 1) base else "$base ($it)") }
            .first { !Files.exists(it) }
    }

    private companion object {
        const val PREFIX = "hocal-drag-"
        const val LOCK_FILE = ".lock"
        val logger = LoggerFactory.getLogger(DragExport::class.java)

        // Files.walk does not follow links, so only what lies inside is deleted.
        fun deleteRecursively(directory: Path) {
            runCatching {
                Files.walk(directory).use { paths ->
                    paths.sorted(Comparator.reverseOrder()).forEach { runCatching { Files.deleteIfExists(it) } }
                }
            }.onFailure { logger.warn("A temporary directory could not be deleted", it) }
        }
    }
}
