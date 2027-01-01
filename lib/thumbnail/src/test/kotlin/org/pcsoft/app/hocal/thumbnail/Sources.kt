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
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.SeekableByteChannel

/** The bytes of a test as a content that can be read from any position; it counts the channels that are still open. */
internal class BytesSource(private val bytes: ByteArray) : ContentSource {

    /** Number of channels that were opened and not closed. */
    var open = 0
        private set

    override val size: Long = bytes.size.toLong()

    override fun open(): SeekableByteChannel = BytesChannel().also { open++ }

    private inner class BytesChannel : SeekableByteChannel {
        private var position = 0
        private var closed = false

        override fun read(dst: ByteBuffer): Int {
            if (position >= bytes.size) return -1
            val count = minOf(dst.remaining(), bytes.size - position)
            dst.put(bytes, position, count)
            position += count
            return count
        }

        override fun write(src: ByteBuffer): Int = throw IOException("Read only")

        override fun position(): Long = position.toLong()

        override fun position(newPosition: Long): SeekableByteChannel = apply {
            position = minOf(newPosition, bytes.size.toLong()).toInt()
        }

        override fun size(): Long = bytes.size.toLong()

        override fun truncate(size: Long): SeekableByteChannel = throw IOException("Read only")

        override fun isOpen(): Boolean = !closed

        override fun close() {
            if (!closed) open--
            closed = true
        }
    }
}

internal fun ByteArray.asSource(): BytesSource = BytesSource(this)
