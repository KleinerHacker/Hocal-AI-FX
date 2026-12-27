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
import javafx.beans.binding.Bindings
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.value.ObservableBooleanValue
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFileFormat
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.ProjectNameRules
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.storage.internal.EncryptedTempMediaStore
import org.pcsoft.app.hocal.model.storage.internal.PreparedProjectFile
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileReader
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileWriter
import org.pcsoft.app.hocal.model.storage.internal.StorageLimits
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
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
 * ## Background operations
 *
 * [save], [load], [import] and [export] return at once and do their work on a thread of their own; the project and its
 * models are changed in ONE step on the FX thread when that work has ended successfully, and the result arrives there
 * as well. While an operation runs, its state property ([savingProperty], [loadingProperty], [importingProperty],
 * [exportingProperty]) is `true`; it is reset on every end, also after an error. The lock follows the classification of
 * the `ui-async` skill and is decided BEFORE a start: a start that clashes throws an [OperationInProgressException] and
 * changes nothing.
 *
 * - [save] and [import] are CHANGING: they are refused while a save, an import or a load runs.
 * - [load] and [reset] replace the project and [delete] removes media from it: they are refused while ANY operation
 *   runs, an export included, because the export reads the media content they would take away.
 * - [export] is NON-CHANGING: it is refused while an export or a load runs, and it never marks the project as modified.
 *   A save and an import run beside it.
 */
object ProjectManager {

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

    /** `true` while any of the four operations runs; derived from their state properties. */
    val busy: ObservableBooleanValue =
        Bindings.or(Bindings.or(savingProperty, loadingProperty), Bindings.or(importingProperty, exportingProperty))

    /** Value of [busy]. */
    val isBusy: Boolean
        get() = busy.get()

    // The media content of the open project. It is created when it is first needed, so a manager that is only
    // reset - the tests of the user interface - leaves no temporary directory behind.
    private var mediaStore: EncryptedTempMediaStore? = null

    // The password of the held file; `null` while the held file is plain or no file is held.
    private var filePassword: CharArray? = null

    // The threads of the running operations, which `abort` interrupts, and the generation they started in: an operation
    // of an earlier generation was aborted and applies nothing any more.
    private val workers = ConcurrentHashMap.newKeySet<Thread>()

    @Volatile
    private var generation = 0

    /**
     * Tells whether the held project file is encrypted, so [save] writes it with the remembered password. It is
     * `false` without a held file.
     */
    val isFileEncrypted: Boolean
        get() = filePassword != null

    /**
     * Discards the open project and starts a new one without media: an empty name, the current time as creation and
     * modification time and one empty folder per entry of [rootFolderNames] in the project root. The folders are part
     * of the new project from the start, so it has no unsaved changes. The [projectProperty] stays the same object and
     * reports the change. The held file is cleared, its remembered password is overwritten and the media content of
     * the discarded project is deleted.
     *
     * @param rootFolderNames the names of the folders of the project root, in their order; none by default. Each has to
     * be valid and unique without regard to case, see [ProjectNameRules].
     * @throws IllegalArgumentException if a name is invalid or used twice; nothing is changed then.
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if an operation runs.
     */
    fun reset(rootFolderNames: List<String> = emptyList()) {
        checkThread()
        checkReplaceAllowed("reset")
        val invalid = rootFolderNames.firstOrNull { !ProjectNameRules.isValidName(it) }
        require(invalid == null) { "Invalid folder name: '$invalid'" }
        require(rootFolderNames.distinctBy(ProjectNameRules::comparisonKey).size == rootFolderNames.size) {
            "Folder names are used twice: $rootFolderNames"
        }
        val folders = rootFolderNames.mapTo(mutableListOf()) { ProjectFolder(name = it) }
        val old = mediaStore
        mediaStore = null
        projectProperty.set(Project(folders = folders))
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
     * Reads the project file [file] on a thread of its own and replaces the open project, the held file and the media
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
        background(
            name = "hocal-load",
            daemon = true,
            work = {
                try {
                    val encrypted = ProjectFileReader().readHeader(file).encrypted
                    val remembered = if (encrypted) password?.copyOf() else null
                    val store = EncryptedTempMediaStore()
                    try {
                        Loaded(ProjectFileReader().read(file, store, password), store, remembered)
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
     * @throws OperationInProgressException if a save, an import or a load runs.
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
     * CHANGING, see the lock matrix of the `ui-async` skill: refused while a save, an import or a load runs. The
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
     * @throws OperationInProgressException if a save, an import or a load runs.
     */
    fun save(file: Path, password: CharArray? = null, onResult: (Result<Unit>) -> Unit = {}) {
        val remembered = password?.copyOf()
        val project: Project
        val store: EncryptedTempMediaStore
        try {
            checkThread()
            checkChangingAllowed("save")
            project = checkNotNull(projectProperty.get()) { "The project holder is empty" }
            store = store()
        } catch (e: Throwable) {
            remembered?.fill('\u0000')
            password?.fill('\u0000')
            throw e
        }
        savingWrapper.set(true)
        background(
            name = "hocal-save",
            daemon = true,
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
     * Returns at once; [importingProperty] is `true` until [onResult] is called. CHANGING, see the lock matrix of the
     * `ui-async` skill: refused while a save, an import or a load runs. It runs in two phases: a background thread reads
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
     * @throws OperationInProgressException if a save, an import or a load runs.
     */
    fun import(target: ProjectContainerModel, files: List<Path>, onResult: (Result<ImportResult>) -> Unit = {}) {
        checkThread()
        checkChangingAllowed("import")
        val store = store()
        importingWrapper.set(true)
        background(
            name = "hocal-import",
            daemon = true,
            work = { prepareImport(store, files) },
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
        if (removed > 0) markModified()
        return removed
    }

    /**
     * Writes the current content of the media of [items] into the files they name. Returns at once;
     * [exportingProperty] is `true` until [onResult] is called. NON-CHANGING, see the lock matrix of the `ui-async` skill:
     * refused while an export or a load runs; a save and an import run beside it, and it does NOT mark the project as
     * modified.
     *
     * The content of each medium is requested on the FX thread and copied on a background thread. A medium that cannot
     * be written does not stop the others; its half written file is removed again and it is reported in the result.
     *
     * @param items the media and their target files; the caller has made the names unique and asked about files that
     * exist already
     * @param onResult called on the FX thread when the operation has ended, after [exportingProperty] is `false` again,
     * with the media that could not be written; empty if all were written
     * @throws IllegalStateException if the caller is not on the FX thread.
     * @throws OperationInProgressException if an export or a load runs.
     */
    fun export(items: List<ExportItem>, onResult: (Result<List<ExportFailure>>) -> Unit = {}) {
        checkThread()
        if (exporting || loading) throw OperationInProgressException("export")
        // Read on the FX thread: the models belong to it.
        val jobs = items.map { ExportJob(it.medium.name ?: "", it.medium.historyModels.lastOrNull(), it.target) }
        exportingWrapper.set(true)
        background(
            name = "hocal-export",
            daemon = true,
            work = { jobs.mapNotNull(::copyContent) },
            discard = {},
            done = { result -> finish(exportingWrapper, result, onResult) { it } },
        )
    }

    /**
     * Aborts every running operation, for the closing of the application: the background threads are interrupted, their
     * results are never applied and all four state properties are `false` afterwards. A save that is writing its
     * temporary file stops at once and leaves the project file as it was; a save that is just replacing the project file
     * is not stopped half way: that step runs on a thread of its own that is not a daemon thread and is not interrupted,
     * so the process waits for it in the background. No operation of the project is possible afterwards but a new start.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun abort() {
        checkThread()
        generation++
        workers.toList().forEach(Thread::interrupt)
        workers.clear()
        savingWrapper.set(false)
        loadingWrapper.set(false)
        importingWrapper.set(false)
        exportingWrapper.set(false)
    }

    // The three results of a start: a refusal is decided BEFORE anything is started.
    private fun checkChangingAllowed(operation: String) {
        if (saving || importing || loading) throw OperationInProgressException(operation)
    }

    private fun checkReplaceAllowed(operation: String) {
        if (isBusy) throw OperationInProgressException(operation)
    }

    // Runs [work] on a thread of its own; its result is handed to [done] on the FX thread, unless the operation was
    // aborted meanwhile, then [discard] frees what the work produced.
    private fun <T> background(name: String, daemon: Boolean, work: () -> T, discard: (T) -> Unit, done: (Result<T>) -> Unit) {
        val started = generation
        val thread = Thread({
            val result = try {
                Result.success(work())
            } catch (e: Throwable) {
                Result.failure(e)
            }
            workers.remove(Thread.currentThread())
            if (started != generation) {
                result.onSuccess(discard)
            } else {
                fxDispatcher {
                    if (started == generation) done(result) else result.onSuccess(discard)
                }
            }
        }, name)
        thread.isDaemon = daemon
        workers.add(thread)
        thread.start()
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
    private fun prepareImport(store: EncryptedTempMediaStore, files: List<Path>): List<Outcome> {
        val outcomes = ArrayList<Outcome>()
        try {
            for (file in files) {
                if (Thread.currentThread().isInterrupted) throw InterruptedException()
                outcomes += try {
                    prepareFile(store, file)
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
    private fun prepareFile(store: EncryptedTempMediaStore, file: Path): Outcome.Prepared {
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
        try {
            store.write(entry.id, bytes)
        } catch (_: IOException) {
            runCatching { store.remove(entry.id) }
            throw ImportException(ImportFailureReason.UNREADABLE)
        }
        return Outcome.Prepared(file, entry, mediaName(fileName))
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
