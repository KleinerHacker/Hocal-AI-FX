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

import org.pcsoft.app.hocal.model.storage.internal.EncryptedTempMediaStore
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.UUID

/**
 * Content on its way into a new version of a medium: it is stored in the media store of the open project, encrypted like
 * all content and never held in memory as a whole, but it belongs to no version yet. It is made by
 * [ProjectManager.stageContent]; [ProjectManager.addHistoryEntry] makes a version of it, otherwise it is dropped with
 * [discard]. [write] and [discard] may be called on any thread, but not both at once.
 */
class StagedContent internal constructor(
    internal val store: EncryptedTempMediaStore,
    private val maxSize: Int,
) {
    internal val id: UUID = UUID.randomUUID()

    /** Whether [write] has stored content completely. */
    @Volatile
    var written: Boolean = false
        private set

    // A version holds the content; it is not to be dropped any more.
    @Volatile
    internal var committed: Boolean = false

    /**
     * Stores what [content] still holds, replacing what was written before. The stream is read to its end and left open.
     *
     * @throws ContentTooLargeException if it holds more than a version can take; nothing is stored then.
     * @throws IOException if the content cannot be read or stored, or is empty; nothing is stored then.
     * @throws IllegalStateException if a version holds the content already.
     */
    fun write(content: InputStream) {
        check(!committed) { "A version holds the content already" }
        written = false
        val limited = LimitedContent(content, maxSize)
        store.write(id, limited)
        if (limited.total == 0L) {
            store.remove(id)
            throw IOException("The content is empty")
        }
        written = true
    }

    /** Removes the content, unless a version holds it by now. */
    fun discard() {
        if (committed) return
        written = false
        // A store that cannot drop it, or is closed by now, only leaves an encrypted file nobody can read.
        runCatching { store.remove(id) }
    }

    private class LimitedContent(content: InputStream, private val maxSize: Int) : FilterInputStream(content) {
        var total = 0L
            private set

        override fun read(): Int = super.read().also { if (it >= 0) count(1) }

        override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { if (it > 0) count(it) }

        private fun count(bytes: Int) {
            total += bytes
            if (total > maxSize) throw ContentTooLargeException(maxSize)
        }
    }
}

/** The content holds more than the [maxSize] bytes one version of a medium can take. */
class ContentTooLargeException(val maxSize: Int) : IOException("The content is larger than $maxSize bytes")
