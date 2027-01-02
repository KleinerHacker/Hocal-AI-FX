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

package org.pcsoft.app.hocal.fx.model

import javafx.application.Platform
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.value.ObservableBooleanValue
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import org.pcsoft.app.hocal.fx.model.internal.ProjectThumbnails
import org.pcsoft.app.hocal.fx.model.internal.StoredContent
import org.pcsoft.app.hocal.fx.model.internal.mediaBelow
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectContainer
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.ProjectNameRules
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.HistoryEntryData
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import org.pcsoft.app.hocal.model.project.internal.allFolders
import org.pcsoft.app.hocal.model.project.internal.allMedia
import org.pcsoft.app.hocal.model.project.internal.deepCopy
import org.pcsoft.app.hocal.model.storage.internal.EncryptedTempMediaStore
import org.pcsoft.app.hocal.model.storage.internal.PreparedProjectFile
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileReader
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileWriter
import org.pcsoft.app.hocal.model.storage.internal.StorageLimits
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.video.ContentSource
import org.pcsoft.app.hocal.video.VideoPictureKind
import org.pcsoft.app.hocal.video.VideoToolException
import org.pcsoft.app.hocal.video.VideoTools
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.channels.Channels
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.atomic.AtomicReference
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
 *
 * ## Thumbnails
 *
 * A version may have a [thumbnail], which is stored with its content. [entriesWithoutThumbnail] follows the project and
 * holds the versions that have none. They are created in the background without anybody asking for it, wherever their
 * versions come from; [entriesWithPendingThumbnail] tells which are still to come, and
 * [HistoryEntryModel.thumbnailStateProperty] tells it for one version, which is what a view follows. A thumbnail of an
 * opened file that cannot be shown counts as missing and is created again. The creation is no operation in the sense of the following
 * section: it blocks nothing, is blocked by nothing, does not count for [busy] and never marks the project as modified.
 * What is not finished when the application ends is created after the next opening.
 *
 * ## Background operations
 *
 * [save], [load], [import], [export], [moveFolder], [moveMedia] and [pasteMedia] return at once and run as a task of high
 * priority of [AsyncTasks], so only one of them runs at a time and tasks of a lower priority pause meanwhile; the project and its
 * models are changed in ONE step on the FX thread when that work has ended successfully, and the result arrives there
 * as well. While an operation runs, its state property ([savingProperty], [loadingProperty], [importingProperty],
 * [exportingProperty], [movingProperty]) is `true`; it is reset on every end, also after an error. The lock follows the classification of
 * the `ui-async` skill and is decided BEFORE a start: a start that clashes throws an [OperationInProgressException] and
 * changes nothing.
 *
 * - [save], [load], [import], [export], [moveFolder], [moveMedia] and [pasteMedia] are refused while ANY of them runs.
 *   [export] is NON-CHANGING and never marks the project as modified.
 * - [reset] replaces the project and [delete] removes media from it: they are refused while ANY operation runs, an
 *   export included, because the export reads the media content they would take away. A new or loaded project drops
 *   the tasks of a lower priority of the old one, a removed medium the tasks that carry its id as their tag.
 * - [addHistoryEntry] is synchronous and CHANGING: it is refused while a save, an import, a load or a move runs.
 * - The folder operations are synchronous. [createFolder], [renameFolder] and [pasteFolder] are CHANGING and refused
 *   while a save, an import, a load or a move runs; [deleteFolder] takes media away and is refused while ANY operation
 *   runs.
 *   [cutFolder], [copyFolder] and [folderStatistics] change nothing and are always allowed.
 */
object ProjectManager {

    // Every edited version is written as PNG, which loses nothing.
    private const val EDITED_EXTENSION = "png"

    /**
     * Tells whether the calling thread may use the manager. It recognizes the FX thread; only the tests of this
     * library replace it, because they run without a toolkit.
     */
    internal var threadCheck: () -> Boolean = { Platform.isFxApplicationThread() }

    /**
     * Hands an action over to the FX thread, where the result of a background operation is applied. Only the tests of
     * this library replace it, because they run without a toolkit; the application never sets it.
     */
    internal var fxDispatcher: (() -> Unit) -> Unit = { Platform.runLater(it) }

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

    private val savingWrapper = ReadOnlyBooleanWrapper(this, "saving", false)
    private val loadingWrapper = ReadOnlyBooleanWrapper(this, "loading", false)
    private val importingWrapper = ReadOnlyBooleanWrapper(this, "importing", false)
    private val exportingWrapper = ReadOnlyBooleanWrapper(this, "exporting", false)
    private val movingWrapper = ReadOnlyBooleanWrapper(this, "moving", false)

    /** `true` while [save] writes the project file. Changed on the FX thread only. */
    val savingProperty: ReadOnlyBooleanProperty = savingWrapper.readOnlyProperty

    /** Value of [savingProperty]. */
    val saving: Boolean
        get() = savingProperty.get()

    /** `true` while [load] reads a project file. Changed on the FX thread only. */
    val loadingProperty: ReadOnlyBooleanProperty = loadingWrapper.readOnlyProperty

    /** Value of [loadingProperty]. */
    val loading: Boolean
        get() = loadingProperty.get()

    /** `true` while [import] reads files. Changed on the FX thread only. */
    val importingProperty: ReadOnlyBooleanProperty = importingWrapper.readOnlyProperty

    /** Value of [importingProperty]. */
    val importing: Boolean
        get() = importingProperty.get()

    /** `true` while [export] writes files. Changed on the FX thread only. */
    val exportingProperty: ReadOnlyBooleanProperty = exportingWrapper.readOnlyProperty

    /** Value of [exportingProperty]. */
    val exporting: Boolean
        get() = exportingProperty.get()

    /** `true` while [moveFolder], [moveMedia] or [pasteMedia] works. Changed on the FX thread only. */
    val movingProperty: ReadOnlyBooleanProperty = movingWrapper.readOnlyProperty

    /** Value of [movingProperty]. */
    val moving: Boolean
        get() = movingProperty.get()

    /** `true` while any of the five operations runs; derived from their state properties. */
    val busy: ObservableBooleanValue = Bindings.or(
        Bindings.or(Bindings.or(savingProperty, loadingProperty), Bindings.or(importingProperty, exportingProperty)),
        movingProperty,
    )

    /** Value of [busy]. */
    val isBusy: Boolean
        get() = busy.get()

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
     * The calls to FFmpeg that tell whether a file to import is a video and preview videos; `null`, which is the start
     * value, without a usable FFmpeg, and no video can be imported or previewed then. The application sets it once at its
     * start, on the FX thread.
     */
    var videoTools: VideoTools? = null
        set(value) {
            checkThread()
            field = value
            thumbnails.useVideoTools(value)
        }

    /**
     * Discards the open project and starts a new one without media: an empty name, the current time as creation and
     * modification time and the empty folders of [rootFolders], with everything inside of them. The folders are part
     * of the new project from the start, so it has no unsaved changes. The [projectProperty] stays the same object and
     * reports the change. The held file is cleared, its remembered password is overwritten and the media content of
     * the discarded project is deleted.
     *
     * @param rootFolders the folders of the project root, in their order; none by default. Each name has to be valid and
     * unique among its siblings without regard to case, see [FolderStructure.problem].
     * @throws IllegalArgumentException if a name is invalid or used twice; nothing is changed then.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if an operation runs.
     */
    fun reset(rootFolders: List<FolderStructure> = emptyList()) {
        checkThread()
        checkReplaceAllowed("reset")
        val problem = FolderStructure.problem(rootFolders)
        require(problem == null) { problem.orEmpty() }
        val folders = rootFolders.mapTo(mutableListOf(), ::newFolder)
        val old = mediaStore
        mediaStore = null
        thumbnails.cancel()
        discardProjectTasks()
        projectProperty.set(Project(folders = folders))
        projectFileWrapper.set(null)
        unsavedChangesWrapper.set(false)
        holdPassword(null)
        release(old)
    }

    private fun newFolder(structure: FolderStructure): ProjectFolder =
        ProjectFolder(name = structure.name, folders = structure.folders.mapTo(mutableListOf(), ::newFolder))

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
     * Reads the project file [file] in the background and replaces the open project, the held file and the media
     * content by it, in one step on the FX thread. The password is remembered for [save] if the file is encrypted.
     * Returns at once; [loadingProperty] is `true` until [onResult] is called.
     *
     * CHANGING and REPLACING, see the lock matrix of the `ui-async` skill: refused while any operation runs.
     *
     * A file that cannot be read leaves the project, the held file, the remembered password and the unsaved changes
     * untouched. A loaded project has no unsaved changes. The [password] array is overwritten after the background
     * task has ended, whatever the outcome.
     *
     * @param password the password of an encrypted file; `null` for a plain one.
     * @param onResult called on the FX thread when the operation has ended, after [loadingProperty] is `false` again; the
     * failure is a [org.pcsoft.app.hocal.model.storage.ProjectPasswordRequiredException] if the file is encrypted and no
     * password is given, a [org.pcsoft.app.hocal.model.storage.WrongProjectPasswordException] if the password does not
     * open the file, a [org.pcsoft.app.hocal.model.storage.ProjectFileException] if the file is no readable project file
     * or an [IOException] if the file system fails.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if an operation runs.
     */
    fun load(file: Path, password: CharArray? = null, onResult: (Result<Unit>) -> Unit = {}) {
        try {
            checkThread()
            checkReplaceAllowed("load")
        } catch (e: Throwable) {
            password?.fill('\u0000')
            throw e
        }
        loadingWrapper.set(true)
        runHigh(
            kind = TaskKinds.LOAD,
            blocking = true,
            work = {
                try {
                    val encrypted = ProjectFileReader().readHeader(file).encrypted
                    val remembered = if (encrypted) password?.copyOf() else null
                    val store = EncryptedTempMediaStore()
                    try {
                        // A thumbnail that cannot be shown counts as missing, so it is created again.
                        val reader = ProjectFileReader(acceptThumbnail = thumbnails::isUsable)
                        Loaded(reader.read(file, store, password), store, remembered)
                    } catch (e: Throwable) {
                        remembered?.fill('\u0000')
                        release(store)
                        throw e
                    }
                } finally {
                    password?.fill('\u0000')
                }
            },
            discard = { loaded ->
                loaded.remembered?.fill('\u0000')
                release(loaded.store)
            },
            done = { result ->
                finish(loadingWrapper, result, onResult) { loaded ->
                    val old = mediaStore
                    mediaStore = loaded.store
                    thumbnails.cancel()
                    discardProjectTasks()
                    projectProperty.set(loaded.project)
                    projectFileWrapper.set(file)
                    unsavedChangesWrapper.set(false)
                    holdPassword(loaded.remembered)
                    release(old)
                }
            },
        )
    }

    /**
     * Writes the open project to the held file on a thread of its own, encrypted with the remembered password if the
     * file is encrypted and plain otherwise. Returns at once; see [save] with a file for the rest.
     *
     * @param onResult called on the FX thread when the operation has ended
     * @throws IllegalStateException if the caller is not on the FX thread or no file is held yet; then the caller
     * has to choose a file and use [save] with it.
     * @throws OperationInProgressException if a save, an import, a load or a move runs.
     */
    fun save(onResult: (Result<Unit>) -> Unit = {}) {
        checkThread()
        val file = checkNotNull(projectFile) { "No file is held yet, choose one and save to it" }
        save(file, filePassword?.copyOf(), onResult)
    }

    /**
     * Writes the open project to [file] on a thread of its own and holds the file afterwards, together with the
     * password for [save]. Returns at once; [savingProperty] is `true` until [onResult] is called.
     *
     * CHANGING, see the lock matrix of the `ui-async` skill: refused while any operation runs. The
     * background task only reads the project and the media store. It has two steps on two threads: the project is
     * written into a temporary file on a daemon thread, which an [abort] can still stop; then the temporary file replaces
     * the project file on a thread that is NOT a daemon thread and is not interrupted, so the process stays alive until
     * the file is replaced completely, and an abort can no longer cut it off.
     *
     * A saved project has no unsaved changes. A project that cannot be written leaves the held file, its password and
     * the unsaved changes untouched; a file that already exists keeps its previous content then. The [password] array
     * is overwritten after the background task has ended, whatever the outcome.
     *
     * @param password the password to encrypt the file with; `null` writes a plain file.
     * @param onResult called on the FX thread when the operation has ended, after [savingProperty] is `false` again; the
     * failure is a [org.pcsoft.app.hocal.model.storage.ProjectFileException] if the project must not be written or an
     * [IOException] if the file system fails.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if a save, an import, a load or a move runs.
     */
    fun save(file: Path, password: CharArray? = null, onResult: (Result<Unit>) -> Unit = {}) {
        val remembered = password?.copyOf()
        val project: Project
        val store: EncryptedTempMediaStore
        try {
            checkThread()
            checkHighAllowed("save")
            project = checkNotNull(projectProperty.get()) { "The project holder is empty" }
            store = store()
        } catch (e: Throwable) {
            remembered?.fill('\u0000')
            password?.fill('\u0000')
            throw e
        }
        savingWrapper.set(true)
        runHigh(
            kind = TaskKinds.SAVE,
            work = {
                try {
                    commit(ProjectFileWriter().prepare(project, store, file, password))
                } finally {
                    password?.fill('\u0000')
                }
            },
            discard = { remembered?.fill('\u0000') },
            done = { result ->
                if (result.isFailure) remembered?.fill('\u0000')
                finish(savingWrapper, result, onResult) {
                    projectFileWrapper.set(file)
                    unsavedChangesWrapper.set(false)
                    holdPassword(remembered)
                }
            },
        )
    }

    /**
     * The content of the history entry [entry] of the open project as a stream the caller closes; it is decrypted while
     * it is read and never held in memory as a whole. The content never reaches the caller as a file.
     *
     * @throws NoSuchElementException if the open project holds no content for the entry.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun resolveContent(entry: HistoryEntryModel): InputStream {
        checkThread()
        val id = entry.pojo.id
        val current = mediaStore
        if (current == null || id !in current) throw NoSuchElementException("No media content for $id")
        return Channels.newInputStream(current.open(id))
    }

    /**
     * The content of the history entry [entry] of the open project as a source that can be read from any position, for
     * FFmpeg for instance. It may be opened on any thread, as long as the project holds the entry.
     *
     * @throws NoSuchElementException if the open project holds no content for the entry.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun contentSource(entry: HistoryEntryModel): ContentSource {
        checkThread()
        val id = entry.pojo.id
        val current = mediaStore
        if (current == null || id !in current) throw NoSuchElementException("No media content for $id")
        return StoredContent(current, id)
    }

    /**
     * The size in bytes of the content of the history entry [entry], without reading it; `0` if the open project holds
     * no content for the entry.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun contentSize(entry: HistoryEntryModel): Long {
        checkThread()
        val id = entry.pojo.id
        val store = mediaStore
        return if (store != null && id in store) store.size(id) else 0L
    }

    /**
     * The medium of the project with the id [id], or `null` if there is none. A medium that is moved gets a new model, so
     * whoever works on it for longer finds it by its id.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun findMedium(id: UUID): ProjectMediaModel? {
        checkThread()
        return projectProperty.mediaBelow().firstOrNull { it.pojo.id == id }
    }

    // Thumbnails.

    /** Finds, creates and keeps the thumbnails; only the tests of this library reach into it. */
    internal val thumbnails = ProjectThumbnails(projectProperty, { mediaStore }, { fxDispatcher(it) })

    /**
     * The versions of all media of the open project that have no thumbnail, wherever they come from: an opened file, an
     * import or an edit. Read-only; it is bound to the project and belongs to the FX thread like it. A version leaves it
     * as soon as its thumbnail is stored. A medium that is moved gets new models, so its versions are listed with these.
     */
    val entriesWithoutThumbnail: ObservableList<HistoryEntryModel> = thumbnails.missing

    /**
     * Those of [entriesWithoutThumbnail] whose thumbnail is still to come: it waits for its creation or is being created.
     * Read-only; it belongs to the FX thread. A version leaves it when its thumbnail is stored or turns out to be
     * impossible; one of a type that gets no thumbnails is never in it.
     */
    val entriesWithPendingThumbnail: ObservableList<HistoryEntryModel> = thumbnails.pending

    /**
     * The thumbnail of the history entry [entry] of the open project with its kind, which decides how it is shown; `null`
     * if there is none, see [entriesWithoutThumbnail]. It never reaches the caller as a file.
     *
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the stored thumbnail is damaged or lost.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun thumbnail(entry: HistoryEntryModel): Thumbnail? {
        checkThread()
        return thumbnails.read(entry)
    }

    /**
     * Adds a new version to [medium], the result of an edit, and marks the project as modified. It becomes the current
     * version; the earlier ones stay as they are. This is the only way the content of a medium changes. There is no
     * undo.
     *
     * The content goes into the media store of the open project, encrypted like all content, so it can be resolved at
     * once and is written by the next save. Synchronous and CHANGING, see the lock matrix of the `ui-async` skill.
     *
     * @param medium the medium that was edited; it must belong to the open project.
     * @param name the name of the version, for instance the name of the filter; may be empty.
     * @param content the edited picture as a PNG file; the version gets the extension `png`.
     * @param data what produced the version; not `original`, which only the first version of a medium is.
     * @return the model of the new version, the last one of the history of [medium]
     * @throws IllegalArgumentException if the medium is no part of the project, has as many versions as it can hold,
     * the data is `original` or the content is empty or too large; nothing is changed then.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if a save, an import, a load or a move runs.
     * @throws IOException if the content cannot be stored; nothing is changed then.
     */
    fun addHistoryEntry(
        medium: ProjectMediaModel,
        name: String,
        content: ByteArray,
        data: HistoryEntryData,
    ): HistoryEntryModel {
        checkEntryAllowed(medium, data)
        require(content.isNotEmpty()) { "The content is empty" }
        require(content.size <= StorageLimits().maxMediaSize) { "The content is too large" }
        val entry = HistoryEntry(extension = EDITED_EXTENSION, data = data, name = name)
        val store = store()
        try {
            store.write(entry.id, content)
        } catch (e: IOException) {
            runCatching { store.remove(entry.id) }
            throw e
        }
        return append(medium, entry)
    }

    /**
     * Room for the content of a new version that is too large to be held in memory, for instance a video. Whoever asks
     * for it writes the content, on any thread, and then hands it to [addHistoryEntry] or drops it.
     *
     * @param maxSize the most bytes it takes; only tests pass it.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun stageContent(maxSize: Int = StorageLimits().maxMediaSize): StagedContent {
        checkThread()
        return StagedContent(store(), maxSize)
    }

    /**
     * Adds a new version to [medium] whose content has been written into [content] before, see the other
     * [addHistoryEntry]. Synchronous and CHANGING; the content is not read again.
     *
     * @param extension the kind of file the content is, for instance `mp4`.
     * @throws IllegalArgumentException if the medium is no part of the project, has as many versions as it can hold,
     * the data is `original`, the extension is none, or the content is not written or belongs to another project;
     * nothing is changed then.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if a save, an import, a load or a move runs.
     */
    fun addHistoryEntry(
        medium: ProjectMediaModel,
        name: String,
        content: StagedContent,
        extension: String,
        data: HistoryEntryData,
    ): HistoryEntryModel {
        checkEntryAllowed(medium, data)
        require(ProjectNameRules.isValidExtension(extension)) { "Not an extension: $extension" }
        require(content.written && !content.committed) { "The content is not written" }
        require(content.store === mediaStore) { "The content belongs to another project" }
        val entry = HistoryEntry(id = content.id, extension = extension, data = data, name = name)
        content.committed = true
        return append(medium, entry)
    }

    private fun checkEntryAllowed(medium: ProjectMediaModel, data: HistoryEntryData) {
        checkThread()
        checkChangingAllowed("addHistoryEntry")
        require(containerOf(projectProperty, medium) != null) { "The medium is no part of the project" }
        require(medium.historyModels.size < ProjectFileFormat.HISTORY_MAX_SIZE) { "The medium has too many versions" }
        require(data !is OriginalEntryData) { "Only the first version of a medium is the original" }
    }

    private fun append(medium: ProjectMediaModel, entry: HistoryEntry): HistoryEntryModel {
        medium.historyProperty.add(entry)
        markModified()
        return medium.historyModels.last()
    }

    /**
     * Adds the image and video files [files] to [target] as new media: one medium per file, with one `original` history
     * entry holding the content of the file. The content goes into the media store of the open project, so it can be
     * resolved at once, saved and previewed like the content of a loaded project. It is streamed there and never held in
     * memory as a whole.
     *
     * A file an image reader of the Java runtime recognizes is an image. Any other file is a video if [videoTools] finds
     * a moving picture in it; a single picture and a sound file with a cover picture are none.
     *
     * Returns at once; [importingProperty] is `true` until [onResult] is called. CHANGING, see the lock matrix of the
     * `ui-async` skill: refused while any operation runs. It runs in two phases: a background thread reads
     * and checks the files and stores their content; then, on the FX thread, the names are given, the models are
     * created and all media are inserted in one step, so a half imported project is never visible.
     *
     * The name of a medium is the name of its file without the extension, with the characters a name must not have
     * replaced by `_`. A name that a medium of the target already has - without regard to case - gets ` (2)`, ` (3)`
     * and so on. The extension of the file, in lower case, becomes the extension of the history entry.
     *
     * A file that cannot be imported does not stop the others; it is reported in the result, and the content already
     * stored for it is dropped again. If at least one file was imported, the project is marked as having unsaved changes.
     *
     * @param target the folder or the project root that gets the media; it must belong to the open project.
     * @param files the files to import, in the order the media are added.
     * @param onResult called on the FX thread when the operation has ended, after [importingProperty] is `false` again
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if a save, an import, a load or a move runs.
     */
    fun import(target: ProjectContainerModel, files: List<Path>, onResult: (Result<ImportResult>) -> Unit = {}) {
        checkThread()
        checkHighAllowed("import")
        val store = store()
        val tools = videoTools
        importingWrapper.set(true)
        runHigh(
            kind = TaskKinds.IMPORT,
            work = { prepareImport(store, files, tools) },
            discard = { outcomes -> outcomes.forEach { (it as? Outcome.Prepared)?.let { prepared -> dropContent(store, prepared) } } },
            done = { result ->
                finish(importingWrapper, result, onResult) { insert(target, store, it) }
            },
        )
    }

    /**
     * Removes the media [media] from the open project: each one leaves the folder or the project root it lies in, and the
     * content of all its versions is removed from the media store, so it takes no room any longer. A medium that does not
     * belong to the open project is ignored. If at least one medium was removed, the project is marked as having unsaved
     * changes. There is no undo.
     *
     * Synchronous; it takes media away that an export might read, so it is refused while any operation runs.
     *
     * @param media the media to remove, as the user interface holds them
     * @return how many media were removed
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if an operation runs.
     */
    fun delete(media: Collection<ProjectMediaModel>): Int {
        checkThread()
        checkReplaceAllowed("delete")
        var removed = 0
        for (medium in media.toList()) {
            val container = containerOf(projectProperty, medium) ?: continue
            container.mediaProperty.removeIf { it === medium.pojo }
            mediaStore?.let { store -> medium.pojo.history.forEach { store.remove(it.id) } }
            removed++
        }
        if (removed > 0) {
            markModified()
            discardOrphanedTasks()
        }
        return removed
    }

    /**
     * Writes the current content of the media of [items] into the files they name. Returns at once;
     * [exportingProperty] is `true` until [onResult] is called. NON-CHANGING, see the lock matrix of the `ui-async` skill:
     * refused while any operation runs, and it does NOT mark the project as modified.
     *
     * The content of each medium is requested on the FX thread and copied on a background thread. A medium that cannot
     * be written does not stop the others; its half written file is removed again and it is reported in the result.
     *
     * @param items the media and their target files; the caller has made the names unique and asked about files that
     * exist already
     * @param onResult called on the FX thread when the operation has ended, after [exportingProperty] is `false` again,
     * with the media that could not be written; empty if all were written
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if an operation runs.
     */
    fun export(items: List<ExportItem>, onResult: (Result<List<ExportFailure>>) -> Unit = {}) {
        checkThread()
        checkHighAllowed("export")
        // Read on the FX thread: the models belong to it.
        val jobs = items.map { ExportJob(it.medium.name ?: "", it.medium.historyModels.lastOrNull(), it.target) }
        exportingWrapper.set(true)
        runHigh(
            kind = TaskKinds.EXPORT,
            work = { jobs.mapNotNull(::copyContent) },
            discard = {},
            done = { result -> finish(exportingWrapper, result, onResult) { it } },
        )
    }

    /**
     * Aborts every task of [AsyncTasks], for the closing of the application: the background threads are interrupted,
     * their results are never applied and all five state properties are `false` afterwards. A save that is writing its
     * temporary file stops at once and leaves the project file as it was; a save that is just replacing the project file
     * is not stopped half way: that step runs on a thread of its own that is not a daemon thread and is not interrupted,
     * so the process waits for it in the background. No operation of the project is possible afterwards but a new start.
     * A thumbnail that is being created is dropped as well.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun abort() {
        checkThread()
        AsyncTasks.abortAll()
        thumbnails.cancel()
        savingWrapper.set(false)
        loadingWrapper.set(false)
        importingWrapper.set(false)
        exportingWrapper.set(false)
        movingWrapper.set(false)
    }

    // The three results of a start: a refusal is decided BEFORE anything is started.
    private fun checkChangingAllowed(operation: String) {
        if (saving || importing || loading || moving) throw OperationInProgressException(operation)
    }

    private fun checkReplaceAllowed(operation: String) {
        if (isBusy) throw OperationInProgressException(operation)
    }

    // Only one operation of high priority runs at a time.
    private fun checkHighAllowed(operation: String) {
        if (isBusy) throw OperationInProgressException(operation)
    }

    // Runs [work] in the background as a task of high priority; its result is handed to [done] on the FX thread, unless
    // the task was aborted meanwhile, then [discard] frees what the work produced.
    private fun <T> runHigh(
        kind: String,
        blocking: Boolean = false,
        work: () -> T,
        discard: (T) -> Unit,
        done: (Result<T>) -> Unit,
    ) {
        AsyncTasks.submit(
            asyncTask(kind, TaskPriority.HIGH, blocking = blocking) {
                val produced = asyncStep { work() }
                // Only if the task is aborted before [done] gets the result.
                onDiscard { discard(produced) }
                produced
            }.asyncDone(done),
        )
    }

    // A project that is replaced takes its tasks of a lower priority with it.
    private fun discardProjectTasks() {
        AsyncTasks.discard { it.priority != TaskPriority.HIGH && it.kind != TaskKinds.CLEANUP }
    }

    // Drops the tasks of media that are no part of the project any more.
    private fun discardOrphanedTasks() {
        val present = projectProperty.mediaBelow().mapTo(HashSet<Any?>()) { it.pojo.id }
        AsyncTasks.discard { it.tag is UUID && it.tag !in present }
    }

    // The second step of a save: replaces the project file by the temporary file on a thread of its own. That thread is
    // not a daemon thread and not in [workers], so neither the end of the process nor [abort] cuts the replacing off. An
    // interrupt of the caller while it waits only stops the waiting; the replacing goes on and cleans up after itself.
    private fun commit(prepared: PreparedProjectFile) {
        if (Thread.currentThread().isInterrupted) {
            prepared.discard()
            throw InterruptedException()
        }
        val failure = AtomicReference<Throwable?>()
        val thread = Thread({
            try {
                prepared.commit()
            } catch (e: Throwable) {
                failure.set(e)
            }
        }, "hocal-save-commit")
        thread.isDaemon = false
        thread.start()
        thread.join()
        failure.get()?.let { throw it }
    }

    // Ends an operation on the FX thread: applies a success in one step, resets the state on EVERY end, then reports.
    private fun <T, R> finish(
        state: ReadOnlyBooleanWrapper,
        result: Result<T>,
        onResult: (Result<R>) -> Unit,
        apply: (T) -> R,
    ) {
        val outcome = try {
            result.map(apply)
        } catch (e: Throwable) {
            Result.failure(e)
        } finally {
            state.set(false)
        }
        onResult(outcome)
    }

    private class Loaded(val project: Project, val store: EncryptedTempMediaStore, val remembered: CharArray?)

    private class ExportJob(val name: String, val entry: HistoryEntryModel?, val target: Path)

    // Copies the content of the current version; a file that failed half way is deleted, so no broken file stays.
    private fun copyContent(job: ExportJob): ExportFailure? {
        if (Thread.currentThread().isInterrupted) throw InterruptedException()
        return try {
            val entry = job.entry ?: throw NoSuchElementException("The medium has no version")
            // Requested before anything is written, so a medium without content leaves an existing file untouched.
            val content = onFxThread { resolveContent(entry) }
            try {
                content.use { Files.copy(it, job.target, StandardCopyOption.REPLACE_EXISTING) }
            } catch (e: Exception) {
                runCatching { Files.deleteIfExists(job.target) }
                throw e
            }
            null
        } catch (e: InterruptedException) {
            throw e
        } catch (e: Exception) {
            ExportFailure(job.name, e)
        }
    }

    // Runs [action] on the FX thread and waits for its answer; a background thread never calls the manager directly.
    private fun <T> onFxThread(action: () -> T): T {
        val answer = CompletableFuture<T>()
        fxDispatcher {
            try {
                answer.complete(action())
            } catch (e: Throwable) {
                answer.completeExceptionally(e)
            }
        }
        try {
            return answer.get()
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        }
    }

    // The project root or the folder below it that holds the medium itself, `null` if the project does not hold it.
    private fun containerOf(container: ProjectContainerModel, medium: ProjectMediaModel): ProjectContainerModel? {
        if (container.mediaModels.any { it === medium }) return container
        return container.folderModels.firstNotNullOfOrNull { containerOf(it, medium) }
    }

    // What the first phase of an import found for one file, in the order of the files.
    private sealed interface Outcome {
        class Prepared(val file: Path, val entry: HistoryEntry, val name: String) : Outcome

        class Failed(val failure: ImportFailure) : Outcome
    }

    // First phase, on the background thread: reads, checks and stores the content of every file. A file that fails does
    // not stop the others; an interruption or another error drops everything stored so far.
    private fun prepareImport(store: EncryptedTempMediaStore, files: List<Path>, tools: VideoTools?): List<Outcome> {
        val outcomes = ArrayList<Outcome>()
        try {
            for (file in files) {
                if (Thread.currentThread().isInterrupted) throw InterruptedException()
                outcomes += try {
                    prepareFile(store, file, tools)
                } catch (e: ImportException) {
                    Outcome.Failed(ImportFailure(file, e.reason))
                }
            }
        } catch (e: Throwable) {
            outcomes.forEach { (it as? Outcome.Prepared)?.let { prepared -> dropContent(store, prepared) } }
            throw e
        }
        return outcomes
    }

    // Reads and checks one file and stores its content under the id of its first version; the medium is created later.
    private fun prepareFile(store: EncryptedTempMediaStore, file: Path, tools: VideoTools?): Outcome.Prepared {
        val fileName = file.fileName?.toString() ?: throw ImportException(ImportFailureReason.UNREADABLE)
        val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (!ProjectNameRules.isValidExtension(extension)) throw ImportException(ImportFailureReason.NOT_SUPPORTED)
        if (!Files.isRegularFile(file)) throw ImportException(ImportFailureReason.UNREADABLE)
        val limit = StorageLimits().maxMediaSize
        val image = try {
            if (Files.size(file) > limit) throw ImportException(ImportFailureReason.TOO_LARGE)
            isImage(file)
        } catch (_: IOException) {
            throw ImportException(ImportFailureReason.UNREADABLE)
        }
        if (!image) checkVideo(file, extension, tools)

        val entry = HistoryEntry(extension = extension)
        try {
            // The file may have grown since its size was asked, so the limit is checked while it is read as well.
            Files.newInputStream(file).use { store.write(entry.id, LimitedImport(it, limit)) }
        } catch (_: IOException) {
            runCatching { store.remove(entry.id) }
            throw ImportException(ImportFailureReason.UNREADABLE)
        }
        return Outcome.Prepared(file, entry, mediaName(fileName))
    }

    // A file that is no image has to be a video: FFmpeg looks into it, the extension does not count.
    private fun checkVideo(file: Path, extension: String, tools: VideoTools?) {
        if (tools == null) {
            val video = MediaCategory.ofExtension(extension) == MediaCategory.VIDEO
            throw ImportException(
                if (video) ImportFailureReason.VIDEO_UNAVAILABLE else ImportFailureReason.NOT_SUPPORTED,
            )
        }
        val probe = try {
            tools.probe(file)
        } catch (_: VideoToolException) {
            throw ImportException(ImportFailureReason.NOT_SUPPORTED)
        }
        if (probe.pictureKind != VideoPictureKind.MOVING) throw ImportException(ImportFailureReason.NOT_SUPPORTED)
    }

    // A store that cannot drop the content only keeps an encrypted file nobody can read without its key.
    private fun dropContent(store: EncryptedTempMediaStore, prepared: Outcome.Prepared) {
        runCatching { store.remove(prepared.entry.id) }
    }

    // Second phase, on the FX thread: names, models and the insertion of all prepared media in one step.
    private fun insert(target: ProjectContainerModel, store: EncryptedTempMediaStore, outcomes: List<Outcome>): ImportResult {
        val imported = ArrayList<ProjectMediaModel>()
        val failed = ArrayList<ImportFailure>()
        for (outcome in outcomes) {
            when (outcome) {
                is Outcome.Failed -> failed += outcome.failure
                is Outcome.Prepared -> {
                    val medium = ProjectMedia(name = uniqueName(target, outcome.name), history = mutableListOf(outcome.entry))
                    try {
                        target.mediaProperty.add(medium)
                    } catch (_: Throwable) {
                        dropContent(store, outcome)
                        failed += ImportFailure(outcome.file, ImportFailureReason.UNREADABLE)
                        continue
                    }
                    imported += target.mediaModels.first { it.pojo === medium }
                }
            }
        }
        if (imported.isNotEmpty()) markModified()
        return ImportResult(imported, failed)
    }

    // The memory based stream keeps the content out of the cache file of the image reader, which would write it to
    // disk in the clear. Only the start of the file is read.
    // A reader of WebP is installed for the previews of videos only; it does not make a WebP file a picture of a project.
    private fun isImage(file: Path): Boolean = Files.newInputStream(file).use { stream ->
        MemoryCacheImageInputStream(stream).use { input ->
            ImageIO.getImageReaders(input).asSequence().any { !it.formatName.equals("webp", ignoreCase = true) }
        }
    }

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
    private fun uniqueName(target: ProjectContainerModel, name: String): String =
        uniqueName(target.media.map { it.name }, name)

    // The name itself, or the name with the lowest number in brackets that is not taken, without regard to case.
    private fun uniqueName(takenNames: List<String>, name: String): String {
        val taken = takenNames.mapTo(HashSet()) { ProjectNameRules.comparisonKey(it) }
        var candidate = name
        var number = 2
        while (ProjectNameRules.comparisonKey(candidate) in taken) {
            val suffix = " ($number)"
            candidate = shorten(name, ProjectFileFormat.NAME_MAX_LENGTH - suffix.length) + suffix
            number++
        }
        return candidate
    }

    // Folders of the project tree.

    private val clipboardWrapper = ReadOnlyObjectWrapper<ProjectClipboard?>(this, "clipboard")

    /**
     * The folder or the media that were cut or copied, `null` while the clipboard is empty. What is no part of the open
     * project any more - it was deleted, or another project was set - leaves the clipboard.
     */
    val clipboardProperty: ReadOnlyObjectProperty<ProjectClipboard?> = clipboardWrapper.readOnlyProperty

    init {
        projectProperty.addListener(InvalidationListener { clipboardWrapper.set(retained(clipboardWrapper.get())) })
    }

    // What of [held] is still part of the project and was not moved; the same instance if that is all of it.
    private fun retained(
        held: ProjectClipboard?,
        movedFolder: ProjectFolder? = null,
        movedMedia: List<ProjectMedia> = emptyList(),
    ): ProjectClipboard? {
        val project = projectProperty.get() ?: return null
        return when (held) {
            null -> null
            is ProjectClipboard.Folder ->
                held.takeIf { it.folder !== movedFolder && project.allFolders().any { f -> f === it.folder } }
            is ProjectClipboard.Media -> {
                val present = project.allMedia()
                val rest = held.media.filter { m -> movedMedia.none { it === m } && present.any { it === m } }
                when (rest.size) {
                    held.media.size -> held
                    0 -> null
                    else -> ProjectClipboard.Media(rest, held.isCut)
                }
            }
        }
    }

    /**
     * The project root or the folder that holds [folder] directly; `null` if the folder is no part of the open project.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun parentOf(folder: ProjectFolderModel): ProjectContainerModel? {
        checkThread()
        return parentIn(projectProperty, folder)
    }

    /**
     * Creates an empty folder at the end of [parent] and marks the project as modified.
     *
     * @param parent the project root or a folder of the open project
     * @param name the name of the folder, valid and not used by a sibling without regard to case
     * @return the model of the new folder
     * @throws IllegalArgumentException if the parent is no part of the project or the name cannot be used.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if a save, an import, a load or a move runs.
     */
    fun createFolder(parent: ProjectContainerModel, name: String): ProjectFolderModel {
        checkThread()
        checkChangingAllowed("createFolder")
        checkPartOfProject(parent)
        checkName(name, parent.folderModels.map { it.name.orEmpty() })
        return addFolder(parent, ProjectFolder(name = name))
    }

    /**
     * Renames [folder] and marks the project as modified; its own name changes nothing.
     *
     * @param name the new name, valid and not used by another sibling without regard to case
     * @throws IllegalArgumentException if the folder is no part of the project or the name cannot be used.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if a save, an import, a load or a move runs.
     */
    fun renameFolder(folder: ProjectFolderModel, name: String) {
        checkThread()
        checkChangingAllowed("renameFolder")
        val parent = requireNotNull(parentOf(folder)) { "The folder is no part of the project" }
        if (folder.name == name) return
        checkName(name, parent.folderModels.filter { it !== folder }.map { it.name.orEmpty() })
        folder.nameProperty.set(name)
        markModified()
    }

    /**
     * Renames [medium] and marks the project as modified; its own name changes nothing.
     *
     * @param name the new name, valid and not used by another medium beside it without regard to case
     * @throws IllegalArgumentException if the medium is no part of the project or the name cannot be used.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if a save, an import, a load or a move runs.
     */
    fun renameMedia(medium: ProjectMediaModel, name: String) {
        checkThread()
        checkChangingAllowed("renameMedia")
        val container = requireNotNull(containerOf(projectProperty, medium)) { "The medium is no part of the project" }
        if (medium.name == name) return
        checkName(name, container.mediaModels.filter { it !== medium }.map { it.name.orEmpty() })
        medium.nameProperty.set(name)
        markModified()
    }

    /**
     * Removes [folder] with everything below it and the content of all versions of its media, and marks the project as
     * modified. There is no undo.
     *
     * @return `false` if the folder is no part of the open project, so nothing happened
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if an operation runs.
     */
    fun deleteFolder(folder: ProjectFolderModel): Boolean {
        checkThread()
        checkReplaceAllowed("deleteFolder")
        val parent = parentOf(folder) ?: return false
        val versions = folder.pojo.allMedia().flatMap { it.history }
        parent.foldersProperty.removeIf { it === folder.pojo }
        mediaStore?.let { store -> versions.forEach { store.remove(it.id) } }
        markModified()
        discardOrphanedTasks()
        return true
    }

    /**
     * Puts [folder] into the clipboard to be moved by [pasteFolder]; the project is not changed.
     *
     * @throws IllegalArgumentException if the folder is no part of the project.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun cutFolder(folder: ProjectFolderModel) {
        hold(folder, cut = true)
    }

    /**
     * Puts [folder] into the clipboard to be copied by [pasteFolder]; the project is not changed. What is pasted is the
     * folder as it is at the time of pasting.
     *
     * @throws IllegalArgumentException if the folder is no part of the project.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun copyFolder(folder: ProjectFolderModel) {
        hold(folder, cut = false)
    }

    /**
     * Puts [media] into the clipboard to be moved there where they are pasted; the project is not changed.
     *
     * @throws IllegalArgumentException if there is no medium or one is no part of the project.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun cutMedia(media: Collection<ProjectMediaModel>) {
        holdMedia(media, cut = true)
    }

    /**
     * Puts [media] into the clipboard to be copied by [pasteMedia]; the project is not changed. What is pasted are the
     * media as they are at the time of pasting.
     *
     * @throws IllegalArgumentException if there is no medium or one is no part of the project.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun copyMedia(media: Collection<ProjectMediaModel>) {
        holdMedia(media, cut = false)
    }

    /**
     * Tells whether the clipboard can be pasted into [target]: it holds something and the target is part of the project.
     * A cut folder or cut media are moved by [moveFolder] or [moveMedia], so [canMove] or [canMoveMedia] has to allow
     * the target. Running operations are not considered.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun canPaste(target: ProjectContainerModel): Boolean {
        checkThread()
        val held = clipboardWrapper.get() ?: return false
        if (!isPartOfProject(target)) return false
        if (!held.isCut) return true
        return when (held) {
            is ProjectClipboard.Folder -> cutFolderInClipboard()?.let { canMove(it, target) } == true
            is ProjectClipboard.Media -> canMoveMedia(mediaInClipboard(), target)
        }
    }

    /**
     * The folder that was cut and waits to be moved by [moveFolder]; `null` if the clipboard holds none.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun cutFolderInClipboard(): ProjectFolderModel? {
        checkThread()
        val held = (clipboardWrapper.get() as? ProjectClipboard.Folder)?.takeIf { it.isCut } ?: return null
        return modelOf(projectProperty, held.folder)
    }

    /**
     * The media of the clipboard, cut or copied; empty if it holds none. Cut media wait to be moved by [moveMedia].
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun mediaInClipboard(): List<ProjectMediaModel> {
        checkThread()
        val held = clipboardWrapper.get() as? ProjectClipboard.Media ?: return emptyList()
        val all = projectProperty.mediaBelow()
        return held.media.mapNotNull { medium -> all.firstOrNull { it.pojo === medium } }
    }

    /**
     * Pastes a copy of the copied folder at the end of [target]: with new ids and its own content. The folder stays in
     * the clipboard. A name a folder of the target already has - without regard to case - gets ` (2)`, ` (3)` and so on.
     * A cut folder is not pasted, it is moved by [moveFolder].
     *
     * @return the model of the pasted folder
     * @throws IllegalArgumentException if the clipboard holds no copied folder or [canPaste] is `false` for the target.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if a save, an import, a load or a move runs.
     */
    fun pasteFolder(target: ProjectContainerModel): ProjectFolderModel {
        checkThread()
        checkChangingAllowed("pasteFolder")
        val held = clipboardWrapper.get() as? ProjectClipboard.Folder
        require(held != null && !held.isCut && canPaste(target)) { "Nothing can be pasted into this folder" }
        return pasteCopy(held.folder, target)
    }

    /**
     * The media of [target] whose name - without regard to case - one of the media of the clipboard has, the clipboard
     * media themselves not counted. They make [pasteMedia] need a [MediaConflict].
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun pasteDuplicates(target: ProjectContainerModel): List<ProjectMediaModel> {
        val held = mediaInClipboard()
        return mediaDuplicates(held, target).filter { it !in held }
    }

    /**
     * Pastes copies of the copied media at the end of [target], with new ids and their own content, and marks the project
     * as modified. The media stay in the clipboard. Returns at once; [movingProperty] is `true` until [onResult] is
     * called: the content is copied in the background, then the project is changed in one step on the FX thread. A name
     * of one of the clipboard media in their own folder gets ` (2)`, ` (3)` and so on without a question. Cut media are
     * not pasted, they are moved by [moveMedia].
     *
     * CHANGING, see the lock matrix of the `ui-async` skill.
     *
     * @param conflict what to do with media whose name the target has already, see [pasteDuplicates]; ignored without any
     * @param onResult called on the FX thread when the operation has ended, with the pasted media
     * @throws IllegalArgumentException if the clipboard holds no copied media, the target is no part of the project or a
     * needed [conflict] is missing; nothing is changed then.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if the lock matrix forbids the start.
     */
    fun pasteMedia(
        target: ProjectContainerModel,
        conflict: MediaConflict? = null,
        onResult: (Result<List<ProjectMediaModel>>) -> Unit = {},
    ) {
        checkThread()
        checkHighAllowed("pasteMedia")
        val held = clipboardWrapper.get() as? ProjectClipboard.Media
        require(held != null && !held.isCut && canPaste(target)) { "No media can be pasted into this folder" }
        if (pasteDuplicates(target).isNotEmpty()) {
            val choice = requireNotNull(conflict) { "Media of these names exist, the conflict has to be decided" }
        }
        // A folder that only carries the media gets them copied the way a copied folder does.
        val copy = ProjectFolder(name = "clipboard", media = held.media.toMutableList()).deepCopy()
        val store = mediaStore
        move(
            TaskKinds.PASTE,
            onResult,
            prepare = { copyStoredContent(copy.contentIds) },
            discard = { copy.contentIds.values.forEach { id -> runCatching { store?.remove(id) } } },
        ) { obsolete -> applyMediaPaste(copy.folder.media, held.media, target, conflict ?: MediaConflict.RENAME, obsolete) }
    }

    // Moving folders and media.

    /**
     * Tells whether [moveFolder] can move [folder] into [target]: both belong to the project, the target is neither the
     * folder nor below it, and the folder does not lie in the target already. Running operations are not considered.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun canMove(folder: ProjectFolderModel, target: ProjectContainerModel): Boolean {
        checkThread()
        val parent = parentIn(projectProperty, folder) ?: return false
        if (!isPartOfProject(target) || parent === target) return false
        val pojo = pojoOf(target)
        return pojo !== folder.pojo && folder.pojo.allFolders().none { it === pojo }
    }

    /**
     * The folder of [target] that has the name of [folder] without regard to case, `null` if there is none. Such a
     * folder makes [moveFolder] need a [FolderConflict].
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun namesakeOf(folder: ProjectFolderModel, target: ProjectContainerModel): ProjectFolderModel? {
        checkThread()
        val key = ProjectNameRules.comparisonKey(folder.name.orEmpty())
        return target.folderModels.firstOrNull { it !== folder && ProjectNameRules.comparisonKey(it.name.orEmpty()) == key }
    }

    /**
     * The media that would have a namesake if [folder] was merged into [into]: those of [into] and of its sub folders
     * whose name a medium of the matching folder of [folder] has.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun mergeDuplicates(folder: ProjectFolderModel, into: ProjectFolderModel): List<ProjectMediaModel> {
        checkThread()
        val own = mediaDuplicates(folder.mediaModels, into)
        return own + folder.folderModels.flatMap { sub -> namesakeOf(sub, into)?.let { mergeDuplicates(sub, it) }.orEmpty() }
    }

    /**
     * How many folders below it and how many media [FolderConflict.Replace] would remove when [folder] is moved into
     * [target]: what lies in the namesake of the target, without the moved folder if that lies in there. `0` and `0`
     * without a namesake.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun replacedContent(folder: ProjectFolderModel, target: ProjectContainerModel): ReplacedContent {
        val namesake = namesakeOf(folder, target) ?: return ReplacedContent(0, 0)
        val folders = namesake.pojo.allFolders()
        val inside = folders.any { it === folder.pojo }
        val movedFolders = if (inside) folder.pojo.allFolders().size + 1 else 0
        val movedMedia = if (inside) folder.pojo.allMedia().size else 0
        return ReplacedContent(folders.size - movedFolders, namesake.pojo.allMedia().size - movedMedia)
    }

    /**
     * Moves [folder] with everything in it to the end of [target] and marks the project as modified. Returns at once;
     * [movingProperty] is `true` until [onResult] is called. The project is changed in one step on the FX thread; the
     * content of replaced media is removed afterwards in the background. Media are kept by their id, so no file of a
     * moved medium is touched. A folder that is moved leaves the clipboard.
     *
     * CHANGING, see the lock matrix of the `ui-async` skill.
     *
     * @param conflict what to do if [namesakeOf] finds a folder of the same name; ignored without one
     * @param onResult called on the FX thread when the operation has ended, after [movingProperty] is `false` again, with
     * the moved folder, or with the folder it was merged into
     * @throws IllegalArgumentException if [canMove] is `false`, a needed [conflict] is missing or its new name cannot be
     * used; nothing is changed then.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if the lock matrix forbids the start.
     */
    fun moveFolder(
        folder: ProjectFolderModel,
        target: ProjectContainerModel,
        conflict: FolderConflict? = null,
        onResult: (Result<ProjectFolderModel>) -> Unit = {},
    ) {
        checkThread()
        checkHighAllowed("moveFolder")
        require(canMove(folder, target)) { "The folder cannot be moved there" }
        val namesake = namesakeOf(folder, target)
        if (namesake != null) {
            val choice = requireNotNull(conflict) { "A folder of this name exists, the conflict has to be decided" }
            if (choice is FolderConflict.Rename) checkName(choice.name, target.folderModels.map { it.name.orEmpty() })
        }
        move(TaskKinds.MOVE, onResult) { obsolete -> applyFolderMove(folder, target, namesake, conflict, obsolete) }
    }

    /**
     * Tells whether [moveMedia] can move [media] into [target]: there is at least one medium, the target and every medium
     * belong to the project, and none of them lies in the target already. Running operations are not considered.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun canMoveMedia(media: Collection<ProjectMediaModel>, target: ProjectContainerModel): Boolean {
        checkThread()
        return media.isNotEmpty() && isPartOfProject(target) && media.all { medium ->
            containerOf(projectProperty, medium).let { it != null && it !== target }
        }
    }

    /**
     * The media of [target] whose name - without regard to case - one of [media] has. They make [moveMedia] need a
     * [MediaConflict].
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun mediaDuplicates(media: Collection<ProjectMediaModel>, target: ProjectContainerModel): List<ProjectMediaModel> {
        checkThread()
        val moved = media.mapTo(HashSet()) { ProjectNameRules.comparisonKey(it.name.orEmpty()) }
        return target.mediaModels.filter { ProjectNameRules.comparisonKey(it.name.orEmpty()) in moved }
    }

    /**
     * Moves [media] to the end of [target] and marks the project as modified. Returns at once; [movingProperty] is `true`
     * until [onResult] is called. It behaves like [moveFolder] otherwise.
     *
     * @param conflict what to do with media whose name the target has already, see [mediaDuplicates]; ignored without any
     * @param onResult called on the FX thread when the operation has ended, with the moved media in the target
     * @throws IllegalArgumentException if [canMoveMedia] is `false` or a needed [conflict] is missing.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if the lock matrix forbids the start.
     */
    fun moveMedia(
        media: List<ProjectMediaModel>,
        target: ProjectContainerModel,
        conflict: MediaConflict? = null,
        onResult: (Result<List<ProjectMediaModel>>) -> Unit = {},
    ) {
        checkThread()
        checkHighAllowed("moveMedia")
        require(canMoveMedia(media, target)) { "The media cannot be moved there" }
        if (mediaDuplicates(media, target).isNotEmpty()) {
            requireNotNull(conflict) { "Media of these names exist, the conflict has to be decided" }
        }
        val moved = media.toList()
        move(TaskKinds.MOVE, onResult) { obsolete -> applyMediaMove(moved, target, conflict ?: MediaConflict.RENAME, obsolete) }
    }

    // The frame of both moves: [apply] changes the project in one step on the FX thread and collects the ids of the
    // content nobody needs any more, which is removed in the background before the result is reported.
    private fun <T> move(
        kind: String,
        onResult: (Result<T>) -> Unit,
        prepare: () -> Unit = {},
        discard: () -> Unit = {},
        apply: (MutableList<UUID>) -> T,
    ) {
        val store = mediaStore
        val obsolete = ArrayList<UUID>()
        movingWrapper.set(true)
        AsyncTasks.submit(
            asyncTask(kind, TaskPriority.HIGH, blocking = true) {
                var applied = false
                // What was prepared is only dropped while it is not part of the project.
                onDiscard { if (!applied) discard() }
                asyncStep { prepare() }
                val outcome = asyncUiStep {
                    applied = true
                    runCatching { apply(obsolete) }.also { discardOrphanedTasks() }
                }
                // Content that cannot be removed stays as an encrypted file of the temporary directory.
                asyncStep { obsolete.forEach { id -> runCatching { store?.remove(id) } } }
                outcome
            }.asyncDone { result -> finish(movingWrapper, result.mapCatching { it.getOrThrow() }, onResult) { it } },
        )
    }

    private fun applyFolderMove(
        folder: ProjectFolderModel,
        target: ProjectContainerModel,
        namesake: ProjectFolderModel?,
        conflict: FolderConflict?,
        obsolete: MutableList<UUID>,
    ): ProjectFolderModel {
        val held = clipboardWrapper.get()
        val pojo = folder.pojo
        // Detached first: the namesake may be the folder that holds the moved one.
        checkNotNull(parentIn(projectProperty, folder)).foldersProperty.removeIf { it === pojo }
        val result = when {
            namesake == null -> addFolder(target, pojo)
            conflict is FolderConflict.Merge -> {
                merge(pojo, namesake, conflict.media, obsolete)
                markModified()
                namesake
            }
            conflict is FolderConflict.Rename -> {
                pojo.name = conflict.name
                addFolder(target, pojo)
            }
            else -> {
                target.foldersProperty.removeIf { it === namesake.pojo }
                namesake.pojo.allMedia().forEach { medium -> medium.history.forEach { obsolete += it.id } }
                addFolder(target, pojo)
            }
        }
        // The moved folder leaves the clipboard; what else is held there stays as long as it is still in the project.
        clipboardWrapper.set(retained(held, movedFolder = pojo))
        return result
    }

    // Puts everything of the detached folder [source] into [into]; sub folders of the same name are merged as well.
    private fun merge(source: ProjectFolder, into: ProjectFolderModel, media: MediaConflict, obsolete: MutableList<UUID>) {
        for (folder in source.folders.toList()) {
            val key = ProjectNameRules.comparisonKey(folder.name)
            val namesake = into.folderModels.firstOrNull { ProjectNameRules.comparisonKey(it.name.orEmpty()) == key }
            if (namesake == null) into.foldersProperty.add(folder) else merge(folder, namesake, media, obsolete)
        }
        val present = into.media.toList()
        source.media.toList().forEach { place(it, into, present, media, obsolete) }
    }

    private fun applyMediaMove(
        media: List<ProjectMediaModel>,
        target: ProjectContainerModel,
        conflict: MediaConflict,
        obsolete: MutableList<UUID>,
    ): List<ProjectMediaModel> {
        val held = clipboardWrapper.get()
        val present = target.media.toList()
        val moved = media.map { medium ->
            val pojo = medium.pojo
            checkNotNull(containerOf(projectProperty, medium)).mediaProperty.removeIf { it === pojo }
            place(pojo, target, present, conflict, obsolete)
            pojo
        }
        markModified()
        clipboardWrapper.set(retained(held, movedMedia = moved))
        return moved.map { pojo -> target.mediaModels.first { it.pojo === pojo } }
    }

    // Adds the [copies] of the clipboard media [originals], which are never replaced by their own copies.
    private fun applyMediaPaste(
        copies: List<ProjectMedia>,
        originals: List<ProjectMedia>,
        target: ProjectContainerModel,
        conflict: MediaConflict,
        obsolete: MutableList<UUID>,
    ): List<ProjectMediaModel> {
        val present = target.media.filter { medium -> originals.none { it === medium } }
        copies.forEach { place(it, target, present, conflict, obsolete) }
        markModified()
        return copies.map { pojo -> target.mediaModels.first { it.pojo === pojo } }
    }

    // Adds [medium] to [target]. Only a medium that was [present] there before the move is replaced.
    private fun place(
        medium: ProjectMedia,
        target: ProjectContainerModel,
        present: List<ProjectMedia>,
        conflict: MediaConflict,
        obsolete: MutableList<UUID>,
    ) {
        val key = ProjectNameRules.comparisonKey(medium.name)
        val namesake = target.media.firstOrNull { ProjectNameRules.comparisonKey(it.name) == key }
        if (namesake != null) {
            if (conflict == MediaConflict.REPLACE && present.any { it === namesake }) {
                namesake.history.forEach { obsolete += it.id }
                target.mediaProperty.removeIf { it === namesake }
            } else {
                medium.name = uniqueName(target, medium.name)
            }
        }
        target.mediaProperty.add(medium)
    }

    /**
     * What lies in [container], everything below it included.
     *
     * @param container the project root or a folder of the open project
     * @throws IllegalArgumentException if the container is no part of the project.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun folderStatistics(container: ProjectContainerModel): FolderStatistics {
        checkThread()
        checkPartOfProject(container)
        val store = mediaStore
        return FolderStatistics.of(pojoOf(container)) { id -> if (store != null && id in store) store.size(id) else 0L }
    }

    private fun hold(folder: ProjectFolderModel, cut: Boolean) {
        checkThread()
        checkPartOfProject(folder)
        clipboardWrapper.set(ProjectClipboard.Folder(folder.pojo, cut))
    }

    private fun holdMedia(media: Collection<ProjectMediaModel>, cut: Boolean) {
        checkThread()
        require(media.isNotEmpty() && media.all { containerOf(projectProperty, it) != null }) {
            "The media are no part of the project"
        }
        clipboardWrapper.set(ProjectClipboard.Media(media.map { it.pojo }, cut))
    }

    private fun pasteCopy(folder: ProjectFolder, target: ProjectContainerModel): ProjectFolderModel {
        val copy = folder.deepCopy()
        copyStoredContent(copy.contentIds)
        copy.folder.name = uniqueName(target.folderModels.map { it.name.orEmpty() }, folder.name)
        return addFolder(target, copy.folder)
    }

    // Copies the content of every version; a failure removes what was copied so far.
    private fun copyStoredContent(ids: Map<UUID, UUID>) {
        val store = mediaStore ?: return
        try {
            ids.forEach { (source, target) -> if (source in store) store.copy(source, target) }
        } catch (e: Throwable) {
            ids.values.forEach { runCatching { store.remove(it) } }
            throw e
        }
    }

    private fun addFolder(parent: ProjectContainerModel, folder: ProjectFolder): ProjectFolderModel {
        parent.foldersProperty.add(folder)
        markModified()
        return parent.folderModels.first { it.pojo === folder }
    }

    private fun checkName(name: String, siblings: List<String>) {
        require(ProjectNameRules.isValidName(name)) { "Invalid name: '$name'" }
        val key = ProjectNameRules.comparisonKey(name)
        require(siblings.none { ProjectNameRules.comparisonKey(it) == key }) { "The name '$name' is used already" }
    }

    private fun isPartOfProject(container: ProjectContainerModel): Boolean = when (container) {
        is ProjectFolderModel -> parentIn(projectProperty, container) != null
        is ProjectProperty -> container === projectProperty
    }

    private fun checkPartOfProject(container: ProjectContainerModel) =
        require(isPartOfProject(container)) { "The folder is no part of the project" }

    private fun pojoOf(container: ProjectContainerModel): ProjectContainer = when (container) {
        is ProjectFolderModel -> container.pojo
        is ProjectProperty -> checkNotNull(container.get()) { "The project holder is empty" }
    }

    private fun parentIn(container: ProjectContainerModel, folder: ProjectFolderModel): ProjectContainerModel? =
        if (container.folderModels.any { it === folder }) {
            container
        } else {
            container.folderModels.firstNotNullOfOrNull { parentIn(it, folder) }
        }

    private fun modelOf(container: ProjectContainerModel, folder: ProjectFolder): ProjectFolderModel? =
        container.folderModels.firstNotNullOfOrNull { if (it.pojo === folder) it else modelOf(it, folder) }

    private class ImportException(val reason: ImportFailureReason) : Exception()

    // The file of an import, refused as soon as it holds more than [limit] bytes.
    private class LimitedImport(file: InputStream, private val limit: Int) : FilterInputStream(file) {

        private var total = 0L

        override fun read(): Int = super.read().also { if (it >= 0) count(1) }

        override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { if (it > 0) count(it) }

        private fun count(bytes: Int) {
            total += bytes
            if (total > limit) throw ImportException(ImportFailureReason.TOO_LARGE)
        }
    }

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
