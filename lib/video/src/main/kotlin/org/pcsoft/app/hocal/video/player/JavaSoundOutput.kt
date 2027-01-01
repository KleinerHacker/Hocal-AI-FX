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

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.SourceDataLine

/** The sound device of the machine, through `javax.sound`. */
internal class JavaSoundOutput private constructor(private val line: SourceDataLine) : AudioOutput {

    // The position of the line at the last flush; the line itself never goes back.
    private var flushed = 0L

    override val position: Long get() = maxOf(0, line.longFramePosition - flushed)

    override fun write(samples: ByteArray, offset: Int, length: Int): Int {
        val count = minOf(length, line.available()) / AudioOutput.FRAME_BYTES * AudioOutput.FRAME_BYTES
        return if (count > 0) line.write(samples, offset, count) else 0
    }

    override fun start() = line.start()

    override fun stop() = line.stop()

    override fun flush() {
        line.flush()
        flushed = line.longFramePosition
    }

    override fun close() = line.close()

    companion object {
        // 100 ms; the delay after which a change of the volume is heard.
        private const val BUFFER_BYTES = AudioOutput.SAMPLE_RATE / 10 * AudioOutput.FRAME_BYTES

        /** The default device, or `null` if the machine has none that can be used. */
        fun open(): AudioOutput? {
            val format = AudioFormat(AudioOutput.SAMPLE_RATE.toFloat(), 16, 2, true, false)
            return try {
                val line = AudioSystem.getSourceDataLine(format)
                line.open(format, BUFFER_BYTES)
                JavaSoundOutput(line)
            } catch (_: LineUnavailableException) {
                null
            } catch (_: IllegalArgumentException) {
                // No mixer of the machine offers such a line.
                null
            } catch (_: SecurityException) {
                null
            }
        }
    }
}
