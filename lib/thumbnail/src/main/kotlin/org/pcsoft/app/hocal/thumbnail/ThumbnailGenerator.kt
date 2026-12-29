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

package org.pcsoft.app.hocal.thumbnail

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/**
 * Creates thumbnails in the background. Whoever needs one requests it and gets it later; how many threads work, and in
 * which order, is up to the generator.
 *
 * Several threads may use a generator at once.
 *
 * @param executor runs the work; anything but the default is for tests that want to run it themselves.
 */
class ThumbnailGenerator(private val executor: Executor) {

    /**
     * A generator with [threads] threads of its own. They are daemon threads, so they never keep the process alive. A
     * medium is decoded completely, so every further thread needs the memory of a whole picture.
     */
    constructor(threads: Int = DEFAULT_THREADS) : this(daemonThreads(threads))

    // What was requested since the last [cancelAll]; that one begins another round.
    @Volatile
    private var round: MutableSet<UUID> = newRound()

    /**
     * Requests the thumbnail of the medium [id], a file with [extension], given without the dot. A medium that was
     * requested before, whatever came of it, is ignored until the next [cancelAll], so nothing is created twice.
     *
     * @param read the content of the medium; called on a thread of the generator, when it is the turn of this medium.
     * @param onResult called once on a thread of the generator with the thumbnail as the bytes of a PNG or with the
     * failure: a [ThumbnailException] if the content cannot be decoded or no creator knows the type, or what [read] threw.
     */
    fun request(id: UUID, extension: String, read: () -> ByteArray, onResult: (Result<ByteArray>) -> Unit) {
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

    private fun create(extension: String, read: () -> ByteArray): ByteArray {
        val creator = ThumbnailCreator.forExtension(extension)
            ?: throw ThumbnailException("Media of the type '$extension' get no thumbnail")
        return creator.create(read().inputStream())
    }

    /** The default number of threads. */
    companion object {
        /** One thread: thumbnails are a minor matter that must not take memory and processor from the application. */
        const val DEFAULT_THREADS: Int = 1

        private fun newRound(): MutableSet<UUID> = ConcurrentHashMap.newKeySet()

        private fun daemonThreads(count: Int): Executor = Executors.newFixedThreadPool(count) { work ->
            Thread(work, "hocal-thumbnails").apply { isDaemon = true }
        }
    }
}
