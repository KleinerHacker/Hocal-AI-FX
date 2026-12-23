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

package org.pcsoft.app.hocal.fx.model

import javafx.application.Platform
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.ProjectNameRules
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.storage.internal.EncryptedTempMediaStore
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileReader
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileWriter
import org.pcsoft.app.hocal.model.storage.internal.StorageLimits
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream

/**
 * The one place that owns the open project: the application holds exactly one project at a time, so the manager is a
 * singleton the view models use directly.
 *
 * The [projectProperty] is created once and never replaced; "New" and a loading only set another [Project] into it,
 * so no component has to be bound again. Together with the project the manager holds the media content of the
 * project in one media store, which is replaced and discarded with the project. Every operation belongs to the FX
 * thread and is rejected on any other.
 *
 * The password of an encrypted project file is kept in memory while that file is held, so [save] writes it encrypted
 * again without asking. It is overwritten as soon as another file is held or the project is reset. A `PasswordField`
 * of the user interface only hands out a `String`, which cannot be wiped; the copy of the manager can.
 */
object ProjectManager {

    /**
     * Tells whether the calling thread may use the manager. It recognizes the FX thread; only the tests of this
     * library replace it, because they run without a toolkit.
     */
    internal var threadCheck: () -> Boolean = { Platform.isFxApplicationThread() }

    /**
     * The holder of the open project. It is the same object for the whole run; only the project inside it is
     * exchanged, which reports on it like any other change.
     */
    val projectProperty: ProjectProperty = ProjectProperty(Project())

    private val projectFileWrapper = ReadOnlyObjectWrapper<Path?>(this, "projectFile")

    /**
     * The file of the open project; `null` as long as the project was neither loaded from nor saved to a file, and
     * after [reset].
     */
    val projectFileProperty: ReadOnlyObjectProperty<Path?> = projectFileWrapper.readOnlyProperty

    /** Value of [projectFileProperty]. */
    val projectFile: Path?
        get() = projectFileProperty.get()

    private val unsavedChangesWrapper = ReadOnlyBooleanWrapper(this, "hasUnsavedChanges", false)

    /**
     * Tells whether the open project has changes that no file holds yet. It is `false` for a new project, a loaded one
     * and a saved one, and `true` after [markModified]; the user interface asks before it would discard such changes.
     */
    val hasUnsavedChangesProperty: ReadOnlyBooleanProperty = unsavedChangesWrapper.readOnlyProperty

    /** Value of [hasUnsavedChangesProperty]. */
    val hasUnsavedChanges: Boolean
        get() = hasUnsavedChangesProperty.get()

    // The media content of the open project. It is created when it is first needed, so a manager that is only
    // reset - the tests of the user interface - leaves no temporary directory behind.
    private var mediaStore: EncryptedTempMediaStore? = null

    // The password of the held file; `null` while the held file is plain or no file is held.
    private var filePassword: CharArray? = null

    /**
     * Tells whether the held project file is encrypted, so [save] writes it with the remembered password. It is
     * `false` without a held file.
     */
    val isFileEncrypted: Boolean
        get() = filePassword != null

    /**
     * Discards the open project and starts a new, empty one: an empty name and the current time as creation and
     * modification time. The [projectProperty] stays the same object and reports the change. The held file is
     * cleared, its remembered password is overwritten and the media content of the discarded project is deleted.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun reset() {
        checkThread()
        val old = mediaStore
        mediaStore = null
        projectProperty.set(Project())
        projectFileWrapper.set(null)
        unsavedChangesWrapper.set(false)
        holdPassword(null)
        release(old)
    }

    /**
     * Marks the open project as having unsaved changes. An operation that changes the project calls it once the change
     * is made; [reset], a successful [load] and a successful [save] clear the mark again.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun markModified() {
        checkThread()
        unsavedChangesWrapper.set(true)
    }

    /**
     * Tells whether the project file [file] is encrypted, so [load] needs a password for it. Only the plain header
     * of the file is read; no password is asked for and a plain file never fails.
     *
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the file has no readable header.
     * @throws IOException if the file system fails.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun requiresPassword(file: Path): Boolean {
        checkThread()
        return ProjectFileReader().readHeader(file).encrypted
    }

    /**
     * Reads the project file [file] and replaces the open project, the held file and the media content by it. The
     * password is remembered for [save] if the file is encrypted.
     *
     * A file that cannot be read leaves all three, the remembered password and the unsaved changes untouched. A loaded project has no unsaved changes. The [password] array is
     * overwritten before the call returns, whatever the outcome.
     *
     * @param password the password of an encrypted file; `null` for a plain one.
     * @throws org.pcsoft.app.hocal.model.storage.ProjectPasswordRequiredException if the file is encrypted and no
     * password is given.
     * @throws org.pcsoft.app.hocal.model.storage.WrongProjectPasswordException if the password does not open the file.
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the file is no readable project file.
     * @throws IOException if the file system fails.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun load(file: Path, password: CharArray? = null) {
        try {
            checkThread()
            val encrypted = ProjectFileReader().readHeader(file).encrypted
            val remembered = if (encrypted) password?.copyOf() else null
            val store = EncryptedTempMediaStore()
            val project = try {
                ProjectFileReader().read(file, store, password)
            } catch (e: Throwable) {
                remembered?.fill('\u0000')
                release(store)
                throw e
            }
            val old = mediaStore
            mediaStore = store
            projectProperty.set(project)
            projectFileWrapper.set(file)
            unsavedChangesWrapper.set(false)
            holdPassword(remembered)
            release(old)
        } finally {
            password?.fill('\u0000')
        }
    }

    /**
     * Writes the open project to the held file, encrypted with the remembered password if the file is encrypted and
     * plain otherwise.
     *
     * @throws IllegalStateException if the caller is not on the FX thread or no file is held yet; then the caller
     * has to choose a file and use [save] with it.
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the project must not be written.
     * @throws IOException if the file system fails.
     */
    fun save() {
        checkThread()
        val file = checkNotNull(projectFile) { "No file is held yet, choose one and save to it" }
        save(file, filePassword?.copyOf())
    }

    /**
     * Writes the open project to [file] and holds the file afterwards, together with the password for [save].
     *
     * A saved project has no unsaved changes. A project that cannot be written leaves the held file, its password and
     * the unsaved changes untouched; a file that already exists
     * keeps its previous content then. The [password] array is overwritten before the call returns, whatever the
     * outcome.
     *
     * @param password the password to encrypt the file with; `null` writes a plain file.
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the project must not be written.
     * @throws IOException if the file system fails.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun save(file: Path, password: CharArray? = null) {
        val remembered = password?.copyOf()
        try {
            checkThread()
            val project = checkNotNull(projectProperty.get()) { "The project holder is empty" }
            ProjectFileWriter().write(project, store(), file, password)
            projectFileWrapper.set(file)
            unsavedChangesWrapper.set(false)
            holdPassword(remembered)
        } catch (e: Throwable) {
            remembered?.fill('\u0000')
            throw e
        } finally {
            password?.fill('\u0000')
        }
    }

    /**
     * The content of the history entry [entry] of the open project, already decrypted, as a stream the caller closes.
     * The content never reaches the caller as a file.
     *
     * @throws NoSuchElementException if the open project holds no content for the entry.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun resolveContent(entry: HistoryEntryModel): InputStream {
        checkThread()
        val id = entry.pojo.id
        val current = mediaStore
        if (current == null || id !in current) throw NoSuchElementException("No media content for $id")
        return ByteArrayInputStream(current.read(id))
    }

    /**
     * Adds the image files [files] to [target] as new media: one medium per file, with one `original` history entry
     * holding the content of the file. The content goes into the media store of the open project, so it can be
     * resolved at once, saved and previewed like the content of a loaded project.
     *
     * The name of a medium is the name of its file without the extension, with the characters a name must not have
     * replaced by `_`. A name that a medium of the target already has - without regard to case - gets ` (2)`, ` (3)`
     * and so on. The extension of the file, in lower case, becomes the extension of the history entry.
     *
     * A file that cannot be imported does not stop the others; it is reported in the result. If at least one file was
     * imported, the project is marked as having unsaved changes.
     *
     * @param target the folder or the project root that gets the media; it must belong to the open project.
     * @param files the files to import, in the order the media are added.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun import(target: ProjectContainerModel, files: List<Path>): ImportResult {
        checkThread()
        val imported = ArrayList<ProjectMediaModel>()
        val failed = ArrayList<ImportFailure>()
        for (file in files) {
            val medium = try {
                importFile(target, file)
            } catch (e: ImportException) {
                failed += ImportFailure(file, e.reason)
                continue
            }
            imported += medium
        }
        if (imported.isNotEmpty()) markModified()
        return ImportResult(imported, failed)
    }

    /**
     * Removes the media [media] from the open project: each one leaves the folder or the project root it lies in, and the
     * content of all its versions is removed from the media store, so it takes no room any longer. A medium that does not
     * belong to the open project is ignored. If at least one medium was removed, the project is marked as having unsaved
     * changes. There is no undo.
     *
     * @param media the media to remove, as the user interface holds them
     * @return how many media were removed
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun delete(media: Collection<ProjectMediaModel>): Int {
        checkThread()
        var removed = 0
        for (medium in media.toList()) {
            val container = containerOf(projectProperty, medium) ?: continue
            container.mediaProperty.removeIf { it === medium.pojo }
            mediaStore?.let { store -> medium.pojo.history.forEach { store.remove(it.id) } }
            removed++
        }
        if (removed > 0) markModified()
        return removed
    }

    // The project root or the folder below it that holds the medium itself, `null` if the project does not hold it.
    private fun containerOf(container: ProjectContainerModel, medium: ProjectMediaModel): ProjectContainerModel? {
        if (container.mediaModels.any { it === medium }) return container
        return container.folderModels.firstNotNullOfOrNull { containerOf(it, medium) }
    }

    // Imports one file; the content is stored before the medium is added, and removed again if adding fails.
    private fun importFile(target: ProjectContainerModel, file: Path): ProjectMediaModel {
        val fileName = file.fileName?.toString() ?: throw ImportException(ImportFailureReason.UNREADABLE)
        val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (!ProjectNameRules.isValidExtension(extension)) throw ImportException(ImportFailureReason.NOT_AN_IMAGE)
        val bytes = try {
            if (Files.size(file) > StorageLimits().maxMediaSize) throw ImportException(ImportFailureReason.TOO_LARGE)
            Files.readAllBytes(file)
        } catch (_: IOException) {
            throw ImportException(ImportFailureReason.UNREADABLE)
        }
        if (!isImage(bytes)) throw ImportException(ImportFailureReason.NOT_AN_IMAGE)

        val entry = HistoryEntry(extension = extension)
        val medium = ProjectMedia(name = uniqueName(target, mediaName(fileName)), history = mutableListOf(entry))
        val store = store()
        try {
            store.write(entry.id, bytes)
        } catch (_: IOException) {
            throw ImportException(ImportFailureReason.UNREADABLE)
        }
        try {
            target.mediaProperty.add(medium)
        } catch (e: Throwable) {
            store.remove(entry.id)
            throw e
        }
        return target.mediaModels.first { it.pojo === medium }
    }

    // The memory based stream keeps the content out of the cache file of the image reader, which would write it to
    // disk in the clear.
    private fun isImage(bytes: ByteArray): Boolean =
        MemoryCacheImageInputStream(ByteArrayInputStream(bytes)).use { ImageIO.getImageReaders(it).hasNext() }

    // The file name without its extension; a name that is nothing but an extension (".png") stays whole.
    private fun mediaName(fileName: String): String {
        val base = fileName.substringBeforeLast('.').ifEmpty { fileName }
        val cleaned = base.map { if (ProjectNameRules.isValidName(it.toString()) || it == ' ') it else '_' }
            .joinToString("")
        return shorten(cleaned, ProjectFileFormat.NAME_MAX_LENGTH).ifEmpty { "_" }
    }

    // At most [maxLength] characters without white space at the ends, which a name must not have.
    private fun shorten(name: String, maxLength: Int): String {
        val tooLong = name.codePointCount(0, name.length) > maxLength
        val end = if (tooLong) name.offsetByCodePoints(0, maxLength) else name.length
        return name.substring(0, end).trim()
    }

    // The name itself, or the name with the lowest number in brackets that no medium of the target has.
    private fun uniqueName(target: ProjectContainerModel, name: String): String {
        val taken = target.media.mapTo(HashSet()) { ProjectNameRules.comparisonKey(it.name) }
        var candidate = name
        var number = 2
        while (ProjectNameRules.comparisonKey(candidate) in taken) {
            val suffix = " ($number)"
            candidate = shorten(name, ProjectFileFormat.NAME_MAX_LENGTH - suffix.length) + suffix
            number++
        }
        return candidate
    }

    private class ImportException(val reason: ImportFailureReason) : Exception()

    // Takes over the password of the held file and overwrites the previous one.
    private fun holdPassword(password: CharArray?) {
        filePassword?.fill('\u0000')
        filePassword = password
    }

    private fun store(): EncryptedTempMediaStore = mediaStore ?: EncryptedTempMediaStore().also { mediaStore = it }

    // A store that cannot be deleted only leaves encrypted files behind, which nobody can read without its key.
    private fun release(store: EncryptedTempMediaStore?) {
        try {
            store?.close()
        } catch (_: IOException) {
        }
    }

    private fun checkThread() {
        check(threadCheck()) { "The project manager must be used on the FX thread" }
    }
}
