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
 */
class ThumbnailGenerator(private val executor: Executor) {

    // What was requested since the last [cancelAll]; that one begins another round.
    @Volatile
    private var round: MutableSet<UUID> = newRound()

    /**
     * Requests the thumbnail of the medium [id], a file with [extension], given without the dot. A medium that was
     * requested before, whatever came of it, is ignored until the next [cancelAll], so nothing is created twice.
     *
     * @param read the content of the medium; called on a thread of the executor, when it is the turn of this medium.
     * @param onResult called once on a thread of the executor with the thumbnail or with the
     * failure: a [ThumbnailException] if the content cannot be decoded or no creator knows the type, or what [read] threw.
     */
    fun request(id: UUID, extension: String, read: () -> ByteArray, onResult: (Result<Thumbnail>) -> Unit) {
        val current = round
        if (!current.add(id)) return
        executor.execute {
            if (current === round) {
                val result = runCatching { create(extension, read) }
                if (current === round) onResult(result)
            }
        }
    }

    /**
     * Forgets every request: what waits is never begun, and what is being created is dropped. Only a result that is being
     * handed over at this very moment may still arrive.
     */
    fun cancelAll() {
        round = newRound()
    }

    private fun create(extension: String, read: () -> ByteArray): Thumbnail {
        val creator = ThumbnailCreator.forExtension(extension)
            ?: throw ThumbnailException("Media of the type '$extension' get no thumbnail")
        return creator.create(read().inputStream())
    }

    private companion object {
        fun newRound(): MutableSet<UUID> = ConcurrentHashMap.newKeySet()
    }
}
