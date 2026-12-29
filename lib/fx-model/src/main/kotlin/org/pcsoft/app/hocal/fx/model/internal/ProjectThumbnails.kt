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

package org.pcsoft.app.hocal.fx.model.internal

import javafx.collections.ListChangeListener
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.storage.internal.MediaStore
import org.pcsoft.app.hocal.model.storage.internal.StoredThumbnail
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailCreator
import org.pcsoft.app.hocal.thumbnail.ThumbnailGenerator
import org.pcsoft.app.hocal.thumbnail.ThumbnailType
import java.util.UUID

/**
 * The thumbnails of the open project: it finds the versions that have none, has them created by a [ThumbnailGenerator]
 * and puts the results into the media store. Everything here but [isUsable] belongs to the FX thread.
 *
 * @param project the holder of the open project.
 * @param mediaStore the media store of the open project, `null` as long as it has none.
 * @param dispatch hands an action over to the FX thread.
 */
internal class ProjectThumbnails(
    project: ProjectProperty,
    private val mediaStore: () -> MediaStore?,
    private val dispatch: (() -> Unit) -> Unit,
) {

    private val logger = System.getLogger(ProjectThumbnails::class.java.name)

    /** Creates the thumbnails. Only the tests of this library replace it, most of them to have none created at all. */
    var generator: ThumbnailGenerator = ThumbnailGenerator()

    // The versions of the open project that need no further try: the result is there, or there will never be one.
    private val finished = HashSet<UUID>()

    // Stands for the open project; a result that was requested for another one is dropped.
    private var run = Any()

    /** The versions of the project that have no thumbnail. The media store reports nothing, so [store] invalidates it. */
    val missing = HistoryEntryList(project) {
        val store = mediaStore()
        project.mediaBelow().flatMap { it.historyModels }.filter { store == null || !store.hasThumbnail(it.pojo.id) }
    }

    /** Those of [missing] whose thumbnail is still to come. */
    val pending = HistoryEntryList(missing) {
        val store = mediaStore()
        missing.filter {
            val id = it.pojo.id
            store != null && id in store && id !in finished && isSupported(it)
        }
    }

    init {
        // A list change listener: it reads the list on every change, so the next change is reported as well.
        pending.addListener(ListChangeListener<HistoryEntryModel> { requestPending() })
    }

    /** Whether [stored], read from a project file, can be shown; may be called on any thread. */
    fun isUsable(stored: StoredThumbnail): Boolean = ThumbnailCreator.restore(stored.format, stored.content) != null

    /** The thumbnail of [entry], `null` if there is none. */
    // Whatever is in the store was created here or checked when it was loaded.
    fun read(entry: HistoryEntryModel): Thumbnail? = mediaStore()?.readThumbnail(entry.pojo.id)?.let { stored ->
        ThumbnailType.forFormat(stored.format)?.let { Thumbnail(it, stored.format, stored.content) }
    }

    /**
     * Stores [thumbnail] as the one of [entry], which leaves [missing]. The entry is found by its id, so its medium may
     * have been moved since the caller got the model.
     *
     * @throws NoSuchElementException if the open project holds no content for the entry.
     */
    fun store(entry: HistoryEntryModel, thumbnail: Thumbnail) {
        val id = entry.pojo.id
        val store = mediaStore() ?: throw NoSuchElementException("No media content for $id")
        store.writeThumbnail(id, StoredThumbnail(thumbnail.format, thumbnail.content))
        missing.invalidate()
    }

    /**
     * Drops everything that is still being created and forgets what has failed. Called before another project is set, when
     * its media store is there already, and at the end of the application.
     */
    fun cancel() {
        run = Any()
        finished.clear()
        generator.cancelAll()
    }

    // Every change requests all of them; the generator ignores what it knows already.
    private fun requestPending() {
        val store = mediaStore() ?: return
        val current = run
        for (entry in pending.toList()) {
            val id = entry.pojo.id
            generator.request(id, entry.pojo.extension, { store.read(id) }) { result ->
                dispatch { if (run === current) finish(entry, result) }
            }
        }
    }

    private fun finish(entry: HistoryEntryModel, result: Result<Thumbnail>) {
        val id = entry.pojo.id
        finished.add(id)
        // A version that was deleted meanwhile needs no thumbnail any more, and its failure is none.
        if (mediaStore()?.contains(id) != true) return
        result.mapCatching { store(entry, it) }.onFailure {
            logger.log(System.Logger.Level.WARNING, "The thumbnail of $id cannot be created", it)
            pending.invalidate()
        }
    }

    private fun isSupported(entry: HistoryEntryModel): Boolean {
        val extension = entry.pojo.extension
        if (ThumbnailCreator.forExtension(extension) != null) return true
        finished.add(entry.pojo.id)
        logger.log(System.Logger.Level.INFO, "No thumbnail for ${entry.pojo.id}: media of the type '$extension' get none")
        return false
    }
}
