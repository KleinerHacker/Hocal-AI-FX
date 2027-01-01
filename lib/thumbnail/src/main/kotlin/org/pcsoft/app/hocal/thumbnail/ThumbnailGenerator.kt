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

package org.pcsoft.app.hocal.thumbnail

import org.pcsoft.app.hocal.video.ContentSource
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor

/**
 * Creates thumbnails in the background. Whoever needs one requests it and gets it later; when and on which thread the
 * work runs is up to the executor.
 *
 * Several threads may use a generator at once.
 *
 * @param executor runs the work, away from the thread that requests it.
 * @param interruptibleExecutor the executor of one medium for a creator that is [ThumbnailCreator.interruptible]: its
 * work may be interrupted and then run again, until it delivers its result once.
 */
class ThumbnailGenerator(
    private val executor: Executor,
    private val interruptibleExecutor: (UUID) -> Executor = { executor },
) {

    /** The creators that are asked for an extension, in their order. */
    @Volatile
    var creators: List<ThumbnailCreator> = ThumbnailCreator.standard()

    // What was requested since the last [cancelAll]; that one begins another round.
    @Volatile
    private var round: MutableSet<UUID> = newRound()

    /** Whether media of the type [extension], given without the dot, get a thumbnail. */
    fun supports(extension: String): Boolean = creatorFor(extension) != null

    /**
     * Requests the thumbnail of the medium [id], a file with [extension], given without the dot. A medium that was
     * requested before, whatever came of it, is ignored until the next [cancelAll], so nothing is created twice.
     *
     * @param read gives the content of the medium; called on a thread of the executor, when it is the turn of this
     * medium.
     * @param onResult called once on a thread of the executor with the thumbnail or with the
     * failure: a [ThumbnailException] if the content cannot be decoded or no creator knows the type, or what [read] threw.
     */
    fun request(id: UUID, extension: String, read: () -> ContentSource, onResult: (Result<Thumbnail>) -> Unit) {
        val current = round
        if (!current.add(id)) return
        val creator = creatorFor(extension)
        var delivered = false
        val work = Runnable {
            if (!delivered && current === round) {
                val result = runCatching { create(creator, extension, read) }
                // An interrupted creation is no result; the executor drops it or runs it again.
                if (result.exceptionOrNull() !is InterruptedException && current === round) {
                    delivered = true
                    onResult(result)
                }
            }
        }
        (if (creator?.interruptible == true) interruptibleExecutor(id) else executor).execute(work)
    }

    /**
     * Forgets every request: what waits is never begun, and what is being created is dropped. Only a result that is being
     * handed over at this very moment may still arrive.
     */
    fun cancelAll() {
        round = newRound()
    }

    private fun creatorFor(extension: String): ThumbnailCreator? = creators.firstOrNull { it.supports(extension) }

    private fun create(creator: ThumbnailCreator?, extension: String, read: () -> ContentSource): Thumbnail {
        if (creator == null) throw ThumbnailException("Media of the type '$extension' get no thumbnail")
        return creator.create(read())
    }

    private companion object {
        fun newRound(): MutableSet<UUID> = ConcurrentHashMap.newKeySet()
    }
}
