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

package org.pcsoft.app.hocal.video

import com.github.kokorin.jaffree.JaffreeException
import com.github.kokorin.jaffree.StreamType
import com.github.kokorin.jaffree.ffmpeg.FFmpeg
import com.github.kokorin.jaffree.ffmpeg.PipeInput
import com.github.kokorin.jaffree.ffmpeg.PipeOutput
import com.github.kokorin.jaffree.ffmpeg.UrlInput
import com.github.kokorin.jaffree.ffprobe.FFprobe
import com.github.kokorin.jaffree.ffprobe.FFprobeResult
import com.github.kokorin.jaffree.ffprobe.Stream
import com.github.kokorin.jaffree.process.JaffreeAbnormalExitException
import org.pcsoft.app.hocal.video.player.AudioOutput
import org.pcsoft.app.hocal.video.player.JavaSoundOutput
import org.pcsoft.app.hocal.video.player.PlayerProcesses
import org.pcsoft.app.hocal.video.player.VideoFrameSink
import org.pcsoft.app.hocal.video.player.VideoPlayer
import org.pcsoft.app.hocal.video.player.VideoPlayerListener
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Path
import java.time.Duration
import java.util.Locale
import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.ceil
import kotlin.math.roundToLong

/**
 * The calls to FFmpeg. Every call starts one or more processes of its own and blocks until they have ended.
 *
 * @param programs the folder that holds the programs `ffmpeg` and `ffprobe`
 */
class VideoTools(private val programs: Path) {

    /**
     * Looks into [file].
     *
     * @return what the file holds
     * @throws VideoToolException if ffprobe cannot be started or cannot read the file
     */
    fun probe(file: Path): VideoProbe = call("ffprobe") {
        // An absolute path cannot be mistaken for a protocol of FFmpeg.
        prober().setInput(file.toAbsolutePath()).execute()
    }.toProbe()

    /**
     * Looks into [content], which is not written to disk: ffprobe reads it from a server of the local machine that
     * exists only for this call.
     *
     * @return what the content holds
     * @throws VideoToolException if ffprobe cannot be started or cannot read the content
     */
    fun probe(content: ContentSource): VideoProbe = ContentServer(content).use { probeServed(it) }

    /**
     * A player of the video in [content], which is not written to disk. It does nothing before [VideoPlayer.open].
     *
     * @param box the largest size of the pictures; they keep their ratio, are turned as the video says and are never
     * enlarged
     * @param sink takes the pictures
     * @param listener hears what the player does
     * @param audioOutputs opens the device the sound goes to, `null` if there is none; by default that of the machine
     */
    fun player(
        content: ContentSource,
        box: VideoResolution,
        sink: VideoFrameSink,
        listener: VideoPlayerListener,
        audioOutputs: () -> AudioOutput? = { JavaSoundOutput.open() },
    ): VideoPlayer = VideoPlayer(programs, content, box, sink, listener, audioOutputs)

    /**
     * Cuts [range] out of the video in [content]. The cut is exact to the picture, so the video is encoded again: an MP4
     * with H.264 pictures and, if the video has sound, AAC sound. A width or height that is odd loses one pixel. The
     * result holds at least two pictures, because a single one would be no video. Nothing is written to disk: the new
     * video is fragmented and comes through a private pipe while FFmpeg writes it.
     *
     * @param consume reads the new video; it is called on a thread of its own and its failure is thrown here
     * @throws VideoToolException if FFmpeg cannot be started or cannot cut the content; what [consume] has read is
     * incomplete then
     * @throws InterruptedException if the calling thread is interrupted; FFmpeg is stopped then
     */
    fun trim(content: ContentSource, range: VideoRange, consume: (InputStream) -> Unit) {
        ContentServer(content).use { server ->
            val probe = interruptible { probeServed(server) }
            if (probe.pictureKind != VideoPictureKind.MOVING) throw VideoToolException("The content is no video", "")
            cut(trimCommand(server.address, range, probe, content.size), consume)
        }
    }

    private fun trimCommand(address: String, range: VideoRange, probe: VideoProbe, size: Long): List<String> {
        val rate = probe.frameRate ?: DEFAULT_FRAME_RATE
        val shortest = Duration.ofMillis(ceil(MINIMUM_PICTURES * MILLIS / rate).toLong())
        var length = maxOf(Duration.between(range.start, range.end), shortest)
        var start = range.start
        // A range at the very end is moved back, so it still holds pictures.
        probe.duration?.let { duration ->
            start = maxOf(Duration.ZERO, minOf(start, duration.minus(shortest)))
            length = minOf(length, maxOf(shortest, duration.minus(start)))
        }
        return listOf(
            programs.resolve("ffmpeg").toString(), "-nostdin", "-hide_banner", "-nostats", "-v", "error",
            // The content must never pass a proxy the environment names; anything but an HTTP address disables it.
            "-http_proxy", "none",
            // In front of the input, FFmpeg seeks and still begins with exactly this picture, as it encodes anew.
            "-ss", seconds(start), "-i", address, "-t", seconds(length),
            "-map", "0:V:0", "-map", "0:a:0?",
            // The encoder needs an even size and takes nothing below 16 pixels.
            "-vf", "scale=w='max(16,trunc(iw/2)*2)':h='max(16,trunc(ih/2)*2)',format=yuv420p",
            "-c:v", "libopenh264", "-b:v", bitRate(size, probe).toString(), "-g", KEY_FRAME_DISTANCE.toString(),
            "-c:a", "aac",
            // A pipe cannot be rewound, so the index is written in fragments instead of at the end.
            "-movflags", "+frag_keyframe+empty_moov+default_base_moof", "-f", "mp4", "pipe:1",
        )
    }

    private fun seconds(time: Duration): String = String.format(Locale.ROOT, "%.3f", time.toMillis() / MILLIS)

    // The average of the source, but never less than the size of the pictures asks for.
    private fun bitRate(size: Long, probe: VideoProbe): Long {
        val average = probe.duration?.toMillis()?.takeIf { it > 0 }?.let { (size * BITS_PER_BYTE * MILLIS / it).toLong() }
        val resolution = checkNotNull(probe.resolution)
        val needed = resolution.width.toDouble() * resolution.height * (probe.frameRate ?: DEFAULT_FRAME_RATE)
        return maxOf(average ?: 0L, (needed * BITS_PER_PIXEL).toLong()).coerceIn(MINIMUM_BIT_RATE, MAXIMUM_BIT_RATE)
    }

    // Runs [command] and hands what it writes to [consume]; an interrupt of the caller ends the process.
    private fun cut(command: List<String>, consume: (InputStream) -> Unit) {
        if (Thread.interrupted()) throw InterruptedException()
        val process = try {
            PlayerProcesses.start(command)
        } catch (e: IOException) {
            throw VideoToolException("ffmpeg cannot be run", "", e)
        }
        try {
            val errors = ArrayDeque<String>()
            val errorReader = thread(isDaemon = true, name = "hocal-video-trim-errors") {
                try {
                    process.errorStream.bufferedReader().forEachLine { line ->
                        synchronized(errors) {
                            errors.addLast(line)
                            if (errors.size > ERROR_LINES) errors.removeFirst()
                        }
                    }
                } catch (_: IOException) {
                    // The process has been stopped.
                }
            }
            val task = FutureTask<Unit> {
                consume(process.inputStream)
                // What nobody reads would keep FFmpeg waiting.
                process.inputStream.transferTo(OutputStream.nullOutputStream())
                if (process.waitFor() != 0) {
                    errorReader.join(STOP_TIMEOUT)
                    val output = synchronized(errors) { errors.joinToString("\n") }
                    throw VideoToolException("ffmpeg cannot cut the video", output)
                }
            }
            val worker = thread(isDaemon = true, name = "hocal-video-trim") { task.run() }
            try {
                task.get()
            } catch (e: InterruptedException) {
                PlayerProcesses.stop(process)
                worker.join(STOP_TIMEOUT)
                throw e
            } catch (e: ExecutionException) {
                throw e.cause ?: e
            }
        } finally {
            PlayerProcesses.stop(process)
        }
    }

    // Like [probe], but an interrupt of the calling thread stops ffprobe.
    internal fun probeInterruptibly(content: ContentSource): VideoProbe =
        ContentServer(content).use { server -> interruptible { probeServed(server) } }

    /**
     * Creates the animated preview of the video in [content]: a WebP without sound that loops forever and plays
     * [PREVIEW_FRAME_RATE] pictures per second. It holds [PREVIEW_FRAMES] pictures spread evenly over the whole video,
     * or every picture of a video that has fewer. The pictures are scaled into [box] keeping their ratio, turned as the
     * video says, and never enlarged. Nothing is written to disk.
     *
     * @param maxSize the largest size of the preview in bytes; one that is larger is created again in lower quality
     * @return the bytes of the WebP
     * @throws VideoToolException if FFmpeg cannot be started, the content holds no video it can read or the preview does
     * not fit into [maxSize] even in the lowest quality
     * @throws InterruptedException if the calling thread is interrupted; the running process is stopped then
     */
    fun preview(content: ContentSource, box: VideoResolution, maxSize: Int): ByteArray =
        ContentServer(content).use { server ->
            val probe = interruptible { probeServed(server) }
            if (probe.pictureKind != VideoPictureKind.MOVING) throw VideoToolException("The content is no video", "")
            encode(pictures(server.address, box, probe), maxSize)
        }

    private fun probeServed(server: ContentServer): VideoProbe = call("ffprobe") {
        prober()
            // The content must never pass a proxy the environment names; anything but an HTTP address disables it.
            .addArguments("-http_proxy", "none")
            .setInput(server.address)
            .execute()
    }.toProbe()

    private fun prober(): FFprobe = FFprobe.atPath(programs).setShowStreams(true).setShowFormat(true)

    // The pictures of the preview as PNG files, one behind the other.
    private fun pictures(address: String, box: VideoResolution, probe: VideoProbe): ByteArray {
        val duration = probe.duration
        val rate = probe.frameRate
        val short = duration == null || (rate != null && duration.toMillis() * rate / MILLIS <= PREVIEW_FRAMES)
        var pictures = if (short) ByteArray(0) else sampled(address, box, duration)
        // A short video, one of unknown length and one FFmpeg cannot seek in are read from their start.
        if (pictures.isEmpty()) pictures = extract(address, box, null, PREVIEW_FRAMES)
        if (pictures.isEmpty()) throw VideoToolException("The video has no picture", "")
        return pictures
    }

    // One picture per position, each reached by a seek, so a long video is not decoded as a whole.
    private fun sampled(address: String, box: VideoResolution, duration: Duration): ByteArray {
        val pictures = ByteArrayOutputStream()
        var failure: VideoToolException? = null
        for (index in 0 until PREVIEW_FRAMES) {
            val position = duration.multipliedBy(index.toLong()).dividedBy(PREVIEW_FRAMES.toLong())
            try {
                pictures.write(extract(address, box, position, 1))
            } catch (e: VideoToolException) {
                // A damaged part of a video costs its picture only.
                failure = e
            }
        }
        if (pictures.size() == 0) failure?.let { throw it }
        return pictures.toByteArray()
    }

    private fun extract(address: String, box: VideoResolution, position: Duration?, count: Int): ByteArray {
        val pictures = ByteArrayOutputStream()
        val input = UrlInput.fromUrl(address).addArguments("-http_proxy", "none")
        if (position != null) input.setPosition(position.toMillis(), TimeUnit.MILLISECONDS)
        // First square pixels, then into the box; FFmpeg has turned the picture before.
        val scale = "scale=w=iw*sar:h=ih,setsar=1," +
            "scale=w='min(${box.width},iw)':h='min(${box.height},ih)':force_original_aspect_ratio=decrease"
        interruptible {
            call("ffmpeg") {
                FFmpeg.atPath(programs)
                    .addInput(input)
                    .addOutput(
                        PipeOutput.pumpTo(pictures)
                            .setFormat("image2pipe")
                            // The first picture stream that is no cover picture.
                            .addArguments("-map", "0:V:0")
                            .addArguments("-frames:v", count.toString())
                            .addArguments("-fps_mode", "passthrough")
                            .addArguments("-vf", scale)
                            .addArguments("-c:v", "png"),
                    )
                    .execute()
            }
        }
        return pictures.toByteArray()
    }

    private fun encode(pictures: ByteArray, maxSize: Int): ByteArray {
        for (quality in QUALITIES) {
            var preview = webp(pictures, quality)
            // A single picture becomes a still WebP; twice the same one becomes an animation like any other preview.
            if (!isAnimated(preview)) preview = webp(pictures + pictures, quality)
            if (preview.size <= maxSize) return preview
        }
        throw VideoToolException("The preview does not fit into $maxSize bytes", "")
    }

    // The encoder of single pictures keeps every frame; the one of animations would merge equal ones.
    private fun webp(pictures: ByteArray, quality: Int): ByteArray {
        val preview = ByteArrayOutputStream()
        interruptible {
            call("ffmpeg") {
                FFmpeg.atPath(programs)
                    .addInput(
                        PipeInput.pumpFrom(pictures.inputStream())
                            .setFormat("image2pipe")
                            .addArguments("-framerate", PREVIEW_FRAME_RATE.toString())
                            .addArguments("-c:v", "png"),
                    )
                    .addOutput(
                        PipeOutput.pumpTo(preview)
                            .setFormat("webp")
                            .addArguments("-c:v", "libwebp")
                            .addArguments("-pix_fmt", "yuv420p")
                            .addArguments("-q:v", quality.toString())
                            .addArguments("-loop", "0"),
                    )
                    .execute()
            }
        }
        val bytes = preview.toByteArray()
        if (bytes.size < RIFF_HEADER) throw VideoToolException("ffmpeg has written no preview", "")
        // FFmpeg cannot go back in a stream, so the size in the header is still missing.
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).putInt(RIFF_SIZE_OFFSET, bytes.size - RIFF_HEADER)
        return bytes
    }

    // The first chunk of an animation is the extended header.
    private fun isAnimated(webp: ByteArray): Boolean =
        webp.size > CHUNK_TYPE_END && webp.copyOfRange(CHUNK_TYPE_START, CHUNK_TYPE_END).decodeToString() == "VP8X"

    // Runs [call] on a thread of its own: Jaffree stops its process if that thread is interrupted, and this method
    // passes on an interrupt of the caller to it.
    private fun <T> interruptible(call: () -> T): T {
        if (Thread.interrupted()) throw InterruptedException()
        val task = FutureTask(call)
        val worker = Thread(task, "hocal-video").apply {
            isDaemon = true
            start()
        }
        return try {
            task.get()
        } catch (e: InterruptedException) {
            worker.interrupt()
            worker.join(STOP_TIMEOUT)
            throw e
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        }
    }

    private fun <T> call(program: String, run: () -> T): T = try {
        run()
    } catch (e: JaffreeAbnormalExitException) {
        val output = e.processErrorLogMessages.joinToString("\n") { it.message }
        throw VideoToolException("$program cannot process the file", output, e)
    } catch (e: JaffreeException) {
        throw VideoToolException("$program cannot be run", "", e)
    }

    private fun FFprobeResult.toProbe(): VideoProbe {
        val pictures = streams.filter { it.codecType == StreamType.VIDEO && it.resolution() != null }
        val moving = pictures.firstOrNull { !it.isCover() }
        val picture = moving ?: pictures.firstOrNull()
        val kind = when {
            picture == null -> VideoPictureKind.NONE
            moving == null -> VideoPictureKind.COVER
            isStill(moving) -> VideoPictureKind.STILL
            else -> VideoPictureKind.MOVING
        }
        val seconds = format?.duration ?: picture?.duration
        return VideoProbe(
            pictureKind = kind,
            resolution = picture?.resolution(),
            duration = seconds?.let { Duration.ofMillis((it.toDouble() * 1000).roundToLong()) },
            frameRate = picture?.avgFrameRate?.toDouble()?.takeIf { it > 0 },
            hasSound = streams.any { it.codecType == StreamType.AUDIO },
        )
    }

    // The readers of single pictures are named after the format; a container tells the number of its pictures.
    private fun FFprobeResult.isStill(picture: Stream): Boolean {
        val name: String? = format?.formatName
        val frames: Int? = picture.nbFrames
        return name == "image2" || name?.endsWith("_pipe") == true || frames == 1
    }

    private fun Stream.resolution(): VideoResolution? {
        val width: Int = width ?: return null
        val height: Int = height ?: return null
        return if (width > 0 && height > 0) VideoResolution(width, height) else null
    }

    private fun Stream.isCover(): Boolean = disposition?.attachedPic == true

    /** The form of a preview. */
    companion object {
        /** Number of pictures of a preview of a video that has at least as many. */
        const val PREVIEW_FRAMES: Int = 40

        /** Number of pictures a preview shows per second. */
        const val PREVIEW_FRAME_RATE: Int = 8

        // What a cut assumes of a video that does not tell its rate.
        private const val DEFAULT_FRAME_RATE = 25.0
        private const val MINIMUM_PICTURES = 2
        private const val KEY_FRAME_DISTANCE = 60
        private const val BITS_PER_BYTE = 8
        private const val BITS_PER_PIXEL = 0.1
        private const val MINIMUM_BIT_RATE = 200_000L
        private const val MAXIMUM_BIT_RATE = 50_000_000L
        private const val ERROR_LINES = 20

        // Tried one after another until the preview is small enough.
        private val QUALITIES = listOf(75, 50, 25, 5)

        private const val MILLIS = 1000.0
        private const val STOP_TIMEOUT = 10_000L

        // "RIFF" and the size, which counts everything behind it.
        private const val RIFF_HEADER = 8
        private const val RIFF_SIZE_OFFSET = 4

        // Behind "RIFF", the size and "WEBP".
        private const val CHUNK_TYPE_START = 12
        private const val CHUNK_TYPE_END = 16
    }
}
