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
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.storage.internal.EncryptedTempMediaStore
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileReader
import org.pcsoft.app.hocal.model.storage.internal.ProjectFileWriter
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Path

/**
 * The one place that owns the open project: the application holds exactly one project at a time, so the manager is a
 * singleton the view models use directly.
 *
 * The [projectProperty] is created once and never replaced; "New" and a loading only set another [Project] into it,
 * so no component has to be bound again. Together with the project the manager holds the media content of the
 * project in one media store, which is replaced and discarded with the project. Every operation belongs to the FX
 * thread and is rejected on any other.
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

    // The media content of the open project. It is created when it is first needed, so a manager that is only
    // reset - the tests of the user interface - leaves no temporary directory behind.
    private var mediaStore: EncryptedTempMediaStore? = null

    /**
     * Discards the open project and starts a new, empty one: an empty name and the current time as creation and
     * modification time. The [projectProperty] stays the same object and reports the change. The held file is
     * cleared and the media content of the discarded project is deleted.
     *
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun reset() {
        checkThread()
        val old = mediaStore
        mediaStore = null
        projectProperty.set(Project())
        projectFileWrapper.set(null)
        release(old)
    }

    /**
     * Reads the project file [file] and replaces the open project, the held file and the media content by it.
     *
     * A file that cannot be read leaves all three untouched.
     *
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the file is no readable project file.
     * @throws IOException if the file system fails.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun load(file: Path) {
        checkThread()
        val store = EncryptedTempMediaStore()
        val project = try {
            ProjectFileReader().read(file, store)
        } catch (e: Throwable) {
            release(store)
            throw e
        }
        val old = mediaStore
        mediaStore = store
        projectProperty.set(project)
        projectFileWrapper.set(file)
        release(old)
    }

    /**
     * Writes the open project to the held file.
     *
     * @throws IllegalStateException if the caller is not on the FX thread or no file is held yet; then the caller
     * has to choose a file and use [save] with it.
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the project must not be written.
     * @throws IOException if the file system fails.
     */
    fun save() {
        checkThread()
        val file = checkNotNull(projectFile) { "No file is held yet, choose one and save to it" }
        save(file)
    }

    /**
     * Writes the open project to [file] and holds the file afterwards.
     *
     * A project that cannot be written leaves the held file untouched; a file that already exists keeps its
     * previous content then.
     *
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the project must not be written.
     * @throws IOException if the file system fails.
     * @throws IllegalStateException if the caller is not on the FX thread.
     */
    fun save(file: Path) {
        checkThread()
        val project = checkNotNull(projectProperty.get()) { "The project holder is empty" }
        ProjectFileWriter().write(project, store(), file)
        projectFileWrapper.set(file)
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
