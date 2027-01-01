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

package org.pcsoft.app.hocal.video.player

import java.nio.ByteBuffer
import java.util.concurrent.LinkedBlockingQueue

/** The buffers of the pictures: never more than [capacity], made when first needed and used again afterwards. */
internal class FramePool(private val capacity: Int) {
    private val free = LinkedBlockingQueue<ByteBuffer>()
    private var made = 0

    /** A buffer of [bytes], the size of every picture of the video; waits until one is given back if all are lent. */
    @Throws(InterruptedException::class)
    fun take(bytes: Int): ByteBuffer {
        free.poll()?.let { return it.clear() }
        synchronized(this) {
            if (made < capacity) {
                made++
                return ByteBuffer.allocateDirect(bytes)
            }
        }
        return free.take().clear()
    }

    /** Takes a buffer back. */
    fun give(buffer: ByteBuffer) {
        free.add(buffer)
    }
}
