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

import org.pcsoft.app.hocal.video.VideoResolution
import org.pcsoft.app.hocal.video.VideoToolException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.channels.Channels
import java.nio.file.Path
import java.time.Duration
import java.util.Locale
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.roundToLong

/**
 * The decoding of a video from one position to its end: one FFmpeg process for the pictures and, with [withSound], one
 * for the sound, both read over their own pipes. A seek ends a run and starts the next one.
 *
 * @param programs the folder of the programs of FFmpeg
 * @param address where FFmpeg reads the video
 * @property start the position of the video the run begins at
 * @param box the largest size of the pictures
 * @param pool the buffers the pictures are read into
 * @param withSound whether the sound is decoded too
 */
internal class PlaybackRun(
    programs: Path,
    address: String,
    val start: Duration,
    box: VideoResolution,
    private val pool: FramePool,
    withSound: Boolean,
) {
    /** The decoded pictures that are still to be shown, in their order. */
    val frames = LinkedBlockingQueue<VideoFrame>()

    /** The decoded sound that is still to be played, in pieces of 10 ms. */
    val sound = ArrayBlockingQueue<ByteArray>(SOUND_PIECES)

    /** No picture comes any more. */
    @Volatile
    var picturesEnded = false
        private set

    /** No sound comes any more; `true` from the start without sound. */
    @Volatile
    var soundEnded = !withSound
        private set

    @Volatile
    private var stopped = false

    // What the filter "showinfo" says about a picture; a width of zero says that no further one follows.
    private class Info(val time: Duration?, val width: Int, val height: Int)

    private val infos = LinkedBlockingQueue<Info>()
    private val errors = ArrayDeque<String>()

    private val pictureProcess = PlayerProcesses.start(
        command(programs, address, "info") + listOf(
            "-map", "0:V:0",
            // First square pixels, then into the box; FFmpeg has turned the picture before.
            "-vf",
            "scale=w=iw*sar:h=ih,setsar=1," +
                "scale=w='min(${box.width},iw)':h='min(${box.height},ih)':force_original_aspect_ratio=decrease," +
                "format=bgra,showinfo=checksum=0",
            // Every picture keeps its own time, also in a video with a changing rate.
            "-fps_mode", "passthrough", "-f", "rawvideo", "-pix_fmt", "bgra", "pipe:1",
        ),
    )

    private val soundProcess = if (!withSound) {
        null
    } else {
        PlayerProcesses.start(
            command(programs, address, "error") + listOf(
                // The sound begins at the position of the run, also where the track starts later.
                "-map", "0:a:0", "-af", "aresample=first_pts=0", "-f", "s16le", "-ac", "2",
                "-ar", AudioOutput.SAMPLE_RATE.toString(), "pipe:1",
            ),
        )
    }

    private val threads = buildList {
        add(reader("hocal-video-info") { readInfos(pictureProcess.errorStream) })
        add(reader("hocal-video-pictures") { readPictures() })
        soundProcess?.let { process ->
            add(reader("hocal-video-sound") { readSound(process.inputStream) })
            add(reader("hocal-video-sound-errors") { process.errorStream.transferTo(OutputStream.nullOutputStream()) })
        }
    }

    private fun command(programs: Path, address: String, level: String): List<String> = buildList {
        add(programs.resolve("ffmpeg").toString())
        addAll(listOf("-nostdin", "-hide_banner", "-nostats", "-v", level))
        // The content must never pass a proxy the environment names; anything but an HTTP address disables it.
        addAll(listOf("-http_proxy", "none"))
        if (!start.isZero) addAll(listOf("-ss", String.format(Locale.ROOT, "%.3f", start.toMillis() / MILLIS)))
        addAll(listOf("-i", address))
    }

    private fun reader(name: String, work: () -> Unit): Thread = thread(isDaemon = true, name = name) {
        try {
            work()
        } catch (_: IOException) {
            // The process has been stopped.
        } catch (_: InterruptedException) {
            // The run has been stopped.
        }
    }

    private fun readInfos(stream: InputStream) {
        try {
            stream.bufferedReader().forEachLine { line ->
                val match = FRAME_LINE.find(line)
                if (match != null) {
                    val (time, width, height) = match.destructured
                    val seconds = time.toDoubleOrNull()
                    infos.add(Info(seconds?.let { Duration.ofNanos((it * NANOS).roundToLong()) }, width.toInt(), height.toInt()))
                } else if ("showinfo" !in line) {
                    synchronized(errors) {
                        errors.addLast(line)
                        if (errors.size > ERROR_LINES) errors.removeFirst()
                    }
                }
            }
        } finally {
            infos.add(Info(null, 0, 0))
        }
    }

    private fun readPictures() {
        try {
            val channel = Channels.newChannel(pictureProcess.inputStream)
            while (!stopped) {
                val info = infos.take()
                if (info.width == 0) return
                val buffer = pool.take(info.width * info.height * BYTES_PER_PIXEL)
                while (buffer.hasRemaining()) {
                    if (channel.read(buffer) < 0) {
                        pool.give(buffer)
                        return
                    }
                }
                buffer.flip()
                val position = start.plus(info.time ?: Duration.ZERO)
                frames.add(VideoFrame(buffer, VideoResolution(info.width, info.height), position, pool::give))
            }
        } finally {
            picturesEnded = true
        }
    }

    private fun readSound(stream: InputStream) {
        try {
            while (!stopped) {
                val piece = stream.readNBytes(PIECE_BYTES)
                if (piece.size < AudioOutput.FRAME_BYTES) return
                sound.put(if (piece.size == PIECE_BYTES) piece else piece.copyOf(piece.size - piece.size % AudioOutput.FRAME_BYTES))
            }
        } finally {
            soundEnded = true
        }
    }

    /** The error of the pictures, or `null` while there is none. A sound that fails only ends early. */
    fun failure(): VideoToolException? {
        // The pictures end a moment before the process does.
        if (picturesEnded) pictureProcess.waitFor(EXIT_TIMEOUT, TimeUnit.MILLISECONDS)
        if (stopped || pictureProcess.isAlive || pictureProcess.exitValue() == 0) return null
        val output = synchronized(errors) { errors.joinToString("\n") }
        return VideoToolException("ffmpeg cannot play the video", output)
    }

    /** Ends the processes and the threads; the pictures that were not shown go back to the pool. */
    fun stop() {
        stopped = true
        PlayerProcesses.stop(pictureProcess)
        soundProcess?.let(PlayerProcesses::stop)
        threads.forEach { it.interrupt() }
        var interrupted = Thread.interrupted()
        threads.forEach {
            try {
                it.join(STOP_TIMEOUT)
            } catch (_: InterruptedException) {
                interrupted = true
            }
        }
        while (true) (frames.poll() ?: break).release()
        if (interrupted) Thread.currentThread().interrupt()
    }

    private companion object {
        const val BYTES_PER_PIXEL = 4
        const val SOUND_PIECES = 50
        const val PIECE_BYTES = AudioOutput.SAMPLE_RATE / 100 * AudioOutput.FRAME_BYTES
        const val ERROR_LINES = 20
        const val STOP_TIMEOUT = 5_000L
        const val EXIT_TIMEOUT = 1_000L
        const val MILLIS = 1_000.0
        const val NANOS = 1_000_000_000.0

        // The line of the filter "showinfo" about one picture.
        val FRAME_LINE = Regex("""Parsed_showinfo.* n:\s*\d+ .*pts_time:(\S+) .* s:(\d+)x(\d+) """)
    }
}
