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

import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleIntegerProperty
import javafx.collections.ListChangeListener
import org.pcsoft.app.hocal.fx.model.ThumbnailState
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.storage.internal.MediaStore
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailCache
import org.pcsoft.app.hocal.thumbnail.ThumbnailCreator
import org.pcsoft.app.hocal.thumbnail.ThumbnailGenerator
import java.util.UUID
import java.util.WeakHashMap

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

    /** The thumbnails read last, so that one is not read from the media store again and again; emptied by [cancel]. */
    val cache = ThumbnailCache()

    // The versions of the open project that need no further try: the result is there, or there will never be one.
    private val finished = HashSet<UUID>()

    // Stands for the open project; a result that was requested for another one is dropped.
    private var run = Any()

    // Counts the results. The media store and [finished] report nothing themselves, so the lists depend on this count.
    private val results = SimpleIntegerProperty()

    /** The versions of the project that have no thumbnail. */
    val missing = HistoryEntryList(project, results) {
        val store = mediaStore()
        project.mediaBelow().flatMap { it.historyModels }.filter { store == null || !store.hasThumbnail(it.pojo.id) }
    }

    /** Those of [missing] whose thumbnail is still to come. */
    val pending = HistoryEntryList(missing, results) {
        val store = mediaStore()
        missing.filter {
            val id = it.pojo.id
            store != null && id in store && id !in finished && ThumbnailCreator.forExtension(it.pojo.extension) != null
        }
    }

    // The states somebody asked for; a version that is gone takes its state with it.
    private val states = WeakHashMap<HistoryEntryModel, ReadOnlyObjectWrapper<ThumbnailState>>()

    init {
        // List change listeners: they read the list on every change, so the next change is reported as well.
        missing.addListener(ListChangeListener<HistoryEntryModel> { refreshStates() })
        pending.addListener(ListChangeListener<HistoryEntryModel> {
            refreshStates()
            requestPending()
        })
    }

    /** Whether [thumbnail], read from a project file, can be shown; may be called on any thread. */
    fun isUsable(thumbnail: Thumbnail): Boolean = ThumbnailCreator.canShow(thumbnail)

    /** The thumbnail of [entry], `null` if there is none. */
    // Whatever is in the store was created here or checked when it was loaded.
    fun read(entry: HistoryEntryModel): Thumbnail? {
        val store = mediaStore() ?: return null
        val id = entry.pojo.id
        if (!store.hasThumbnail(id)) return null
        return cache.getOrCreate(id) { requireNotNull(store.readThumbnail(id)) }
    }

    /** Where the thumbnail of [entry] stands; the property follows until the version is gone. */
    fun state(entry: HistoryEntryModel): ReadOnlyObjectProperty<ThumbnailState> {
        val state = states.getOrPut(entry) { ReadOnlyObjectWrapper<ThumbnailState>() }
        state.set(stateOf(entry, pending))
        return state.readOnlyProperty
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
        store.writeThumbnail(id, thumbnail)
        cache.remove(id)
        countResult()
    }

    /**
     * Drops everything that is still being created and forgets what has failed. Called before another project is set, when
     * its media store is there already, and at the end of the application.
     */
    fun cancel() {
        run = Any()
        finished.clear()
        cache.clear()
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
            countResult()
        }
    }

    private fun countResult() = results.set(results.get() + 1)

    private fun stateOf(entry: HistoryEntryModel, waiting: Collection<HistoryEntryModel>): ThumbnailState = when {
        mediaStore()?.hasThumbnail(entry.pojo.id) == true -> ThumbnailState.AVAILABLE
        entry in waiting -> ThumbnailState.PENDING
        else -> ThumbnailState.MISSING
    }

    // Only the states asked for are brought up to date, with one set of the waiting versions for all of them.
    private fun refreshStates() {
        if (states.isEmpty()) return
        val waiting = pending.toHashSet()
        for (entry in states.keys.toList()) states[entry]?.set(stateOf(entry, waiting))
    }
}
