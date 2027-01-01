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

/**
 * Where the sound of a video goes. The samples are 16 bit signed little endian values of two channels, [SAMPLE_RATE] per
 * second, so one sample frame has [FRAME_BYTES] bytes. Its [position] is the clock the pictures follow. Only one thread
 * uses an output.
 */
interface AudioOutput : AutoCloseable {

    /** Number of sample frames that have been played since the output was opened or last flushed. */
    val position: Long

    /**
     * Takes as many of the bytes as there is room for, without waiting.
     *
     * @return the number of bytes taken, a multiple of [FRAME_BYTES]
     */
    fun write(samples: ByteArray, offset: Int, length: Int): Int

    /** Plays what has been written. */
    fun start()

    /** Stops playing; what has been written is kept. */
    fun stop()

    /** Drops what has not been played and sets [position] back to zero. */
    fun flush()

    /** Gives the device back. */
    override fun close()

    /** The form of the samples. */
    companion object {
        /** Sample frames per second. */
        const val SAMPLE_RATE: Int = 48_000

        /** Bytes of one sample frame. */
        const val FRAME_BYTES: Int = 4
    }
}
