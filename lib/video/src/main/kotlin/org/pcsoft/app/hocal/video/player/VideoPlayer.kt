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

import org.pcsoft.app.hocal.resources.AppClock
import org.pcsoft.app.hocal.video.ContentServer
import org.pcsoft.app.hocal.video.ContentSource
import org.pcsoft.app.hocal.video.VideoPictureKind
import org.pcsoft.app.hocal.video.VideoRange
import org.pcsoft.app.hocal.video.VideoResolution
import org.pcsoft.app.hocal.video.VideoToolException
import org.pcsoft.app.hocal.video.VideoTools
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Plays one video with picture and sound. It is made by [VideoTools.player]; the video is read from a [ContentSource]
 * and is never written to disk.
 *
 * All work happens on a thread of the player: no call waits for the video, and what happens is told to the listener. The
 * pictures follow the position of the sound; without a sound track or a sound device they follow [AppClock]. The video
 * starts paused with its first picture and does not loop.
 *
 * [open] starts the player, [close] ends it with its processes, its server and its threads.
 */
class VideoPlayer internal constructor(
    private val programs: Path,
    private val content: ContentSource,
    private val box: VideoResolution,
    private val sink: VideoFrameSink,
    private val listener: VideoPlayerListener,
    private val audioOutputs: () -> AudioOutput?,
) : AutoCloseable {

    /** Whether the video starts again at its end. */
    @Volatile
    var loop: Boolean = false

    /**
     * The part of the video that is played, `null` for the whole video. Playing from outside of it begins at its start,
     * and playing stops at its end, or begins at its start again with [loop]. [seek] is not limited by it: a run that
     * begins behind its end plays to the end of the video.
     */
    @Volatile
    var range: VideoRange? = null
        set(value) {
            field = value
            command {
                val bounds = range ?: return@command
                if (playing && isOutside(bounds)) startRun(bounds.start)
            }
        }

    /** How loud the sound is, from `0.0` (silent) to `1.0` (as recorded). */
    @Volatile
    var volume: Double = 1.0
        set(value) {
            field = value.coerceIn(0.0, 1.0)
        }

    private val commands = LinkedBlockingQueue<() -> Unit>()
    private val worker = Thread(::work, "hocal-video-player").apply { isDaemon = true }

    @Volatile
    private var closed = false

    // Everything below belongs to the thread of the player.
    private val pool = FramePool(BUFFERS)
    private var address = ""
    private var duration: Duration? = null

    // The size the video names, until it has been told; it does not know of a rotation.
    private var codedSize: VideoResolution? = null
    private var pictureTime: Duration = DEFAULT_PICTURE_TIME
    private var output: AudioOutput? = null
    private var run: PlaybackRun? = null
    private var state = VideoPlayerState.OPENING
    private var playing = false

    // The first picture of a run is shown at once, playing or not; the clock starts with it.
    private var awaitsPicture = false
    private var lastPicture: Duration = Duration.ZERO

    // The clock of a run: the sound as long as there is one, else AppClock.
    private var followsSound = false
    private var elapsedBefore: Duration = Duration.ZERO
    private var runningSince: Instant? = null

    private var piece: ByteArray? = null
    private var pieceOffset = 0
    private var writtenFrames = 0L

    /** Starts the player: the video is looked into and its first picture is shown. Only the first call does anything. */
    @Synchronized
    fun open() {
        if (!closed && worker.state == Thread.State.NEW) worker.start()
    }

    /** Plays from the position; after the end from the start. With a [range], from outside of it from its start. */
    fun play() = command {
        if (playing) return@command
        val bounds = range
        when {
            bounds != null && (state == VideoPlayerState.ENDED || isOutside(bounds)) -> startRun(bounds.start)
            state == VideoPlayerState.ENDED -> startRun(Duration.ZERO)
            // Stopped at the end of a range that is gone by now.
            run == null -> startRun(lastPicture)
        }
        playing = true
        if (!awaitsPicture) startClock()
        report(VideoPlayerState.PLAYING)
    }

    /** Stops at the position. */
    fun pause() = command {
        if (!playing) return@command
        stopClock()
        playing = false
        report(VideoPlayerState.PAUSED)
    }

    /** Goes to [position], limited to the video; playing goes on from there. */
    fun seek(position: Duration) = command {
        val target = within(position)
        startRun(target)
        if (!closed) listener.positionChanged(target)
        if (state == VideoPlayerState.ENDED) report(VideoPlayerState.PAUSED)
    }

    /** Ends the player: processes, server, threads and the sound device are released when the call returns. */
    override fun close() {
        synchronized(this) {
            if (closed) return
            closed = true
        }
        if (Thread.currentThread() === worker) return
        worker.interrupt()
        worker.join(CLOSE_TIMEOUT)
    }

    private fun command(action: () -> Unit) {
        if (!closed) commands.add(action)
    }

    private fun work() {
        var server: ContentServer? = null
        try {
            report(VideoPlayerState.OPENING)
            val probe = VideoTools(programs).probeInterruptibly(content)
            if (probe.pictureKind != VideoPictureKind.MOVING) throw VideoToolException("The content is no video", "")
            duration = probe.duration
            codedSize = probe.resolution
            probe.frameRate?.let { pictureTime = Duration.ofNanos((NANOS / it).toLong()) }
            if (probe.hasSound) output = audioOutputs()
            if (!closed) listener.opened(probe.duration, probe.hasSound, probe.frameRate)
            server = ContentServer(content)
            address = server.address
            startRun(Duration.ZERO)
            report(VideoPlayerState.PAUSED)
            while (!closed) {
                val wait = if (playing || awaitsPicture) TICK else IDLE_TICK
                commands.poll(wait, TimeUnit.MILLISECONDS)?.invoke()
                if (!closed) tick()
            }
        } catch (_: InterruptedException) {
            // Closed.
        } catch (e: VideoToolException) {
            fail(e)
        } catch (e: IOException) {
            fail(VideoToolException("The video cannot be played", "", e))
        } catch (e: RuntimeException) {
            fail(VideoToolException("The video cannot be played", "", e))
        } finally {
            // The interrupt of [close] must not cut short the waiting for the processes.
            Thread.interrupted()
            run?.stop()
            run = null
            output?.close()
            output = null
            server?.close()
        }
    }

    private fun fail(failure: VideoToolException) {
        if (closed) return
        playing = false
        report(VideoPlayerState.FAILED)
        listener.failed(failure)
    }

    private fun report(new: VideoPlayerState) {
        state = new
        if (!closed) listener.stateChanged(new)
    }

    // [position], limited to the video; the very end has no picture any more.
    private fun within(position: Duration): Duration {
        val target = if (position.isNegative) Duration.ZERO else position
        return duration?.let { minOf(target, maxOf(Duration.ZERO, it.minus(pictureTime))) } ?: target
    }

    private fun isOutside(bounds: VideoRange): Boolean = lastPicture < bounds.start || lastPicture >= bounds.end

    private fun startRun(requested: Duration) {
        val position = within(requested)
        run?.stop()
        run = null
        output?.let {
            it.stop()
            it.flush()
        }
        followsSound = output != null
        elapsedBefore = Duration.ZERO
        runningSince = null
        piece = null
        writtenFrames = 0
        lastPicture = position
        awaitsPicture = true
        run = PlaybackRun(programs, address, position, box, pool, output != null)
    }

    private fun startClock() {
        if (followsSound) output?.start() else runningSince = AppClock.now()
    }

    private fun stopClock() {
        if (followsSound) {
            output?.stop()
        } else {
            elapsedBefore = elapsed()
            runningSince = null
        }
    }

    // How far the run has been played.
    private fun elapsed(): Duration {
        if (followsSound) return soundTime(output?.position ?: 0)
        val since = runningSince ?: return elapsedBefore
        return elapsedBefore.plus(Duration.between(since, AppClock.now()))
    }

    private fun soundTime(frames: Long): Duration = Duration.ofNanos(frames * NANOS.toLong() / AudioOutput.SAMPLE_RATE)

    private fun tick() {
        val current = run ?: return
        current.failure()?.let { throw it }
        // Read before the queue: a run that has ended adds nothing any more.
        val ended = current.picturesEnded
        writeSound(current)
        if (awaitsPicture) {
            val first = current.frames.poll()
            if (first != null) {
                awaitsPicture = false
                if (playing) startClock()
                show(first)
            } else if (ended) {
                // Nothing behind the position, or a process that has just failed.
                current.failure()?.let { throw it }
                if (current.start.isZero) throw VideoToolException("The video has no picture", "")
                awaitsPicture = false
                finish()
            }
            return
        }
        if (!playing) return
        followClockAfterSound(current)
        val now = current.start.plus(elapsed())
        // A run that began behind the range has no end to stop at.
        val bounds = range?.takeIf { current.start < it.end }
        if (bounds != null && now >= bounds.end) {
            finishRange(bounds)
            return
        }
        val next = current.frames.peek()
        if (next != null) {
            if (next.position <= now) show(newestDue(current, now))
        } else if (ended && !followsSound && now >= lastPicture.plus(pictureTime)) {
            current.failure()?.let { throw it }
            finish()
        }
    }

    // Only the newest of the pictures that are due is shown, the older ones come too late.
    private fun newestDue(current: PlaybackRun, now: Duration): VideoFrame {
        var frame = current.frames.remove()
        while (true) {
            val following = current.frames.peek()
            if (following == null || following.position > now) return frame
            frame.release()
            frame = current.frames.remove()
        }
    }

    // A sound that is over cannot be the clock of the rest of the pictures.
    private fun followClockAfterSound(current: PlaybackRun) {
        if (!followsSound || !current.soundEnded || current.sound.isNotEmpty() || piece != null) return
        val position = output?.position ?: 0
        if (position < writtenFrames - SOUND_TOLERANCE) return
        elapsedBefore = soundTime(writtenFrames)
        runningSince = AppClock.now()
        followsSound = false
    }

    private fun writeSound(current: PlaybackRun) {
        val device = output ?: return
        while (true) {
            val samples = piece ?: current.sound.poll()?.let(::withVolume)?.also {
                piece = it
                pieceOffset = 0
            } ?: return
            val count = device.write(samples, pieceOffset, samples.size - pieceOffset)
            pieceOffset += count
            writtenFrames += count / AudioOutput.FRAME_BYTES
            if (pieceOffset < samples.size) return
            piece = null
        }
    }

    private fun withVolume(samples: ByteArray): ByteArray {
        val factor = volume
        if (factor < 1.0) {
            val values = ByteBuffer.wrap(samples).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            for (index in 0 until values.limit()) values.put(index, (values.get(index) * factor).roundToInt().toShort())
        }
        return samples
    }

    private fun show(frame: VideoFrame) {
        lastPicture = frame.position
        if (closed) return frame.release()
        tellResolution(frame.size)
        sink.show(frame)
        listener.positionChanged(frame.position)
    }

    // A video turned by a quarter has pictures that lie the other way than the size it names.
    private fun tellResolution(picture: VideoResolution) {
        val coded = codedSize ?: return
        codedSize = null
        val turned = (coded.width > coded.height) != (picture.width > picture.height) && picture.width != picture.height
        listener.resolutionKnown(if (turned) VideoResolution(coded.height, coded.width) else coded)
    }

    // The end of the range has been reached.
    private fun finishRange(bounds: VideoRange) {
        if (loop) {
            startRun(bounds.start)
            return
        }
        playing = false
        run?.stop()
        run = null
        output?.stop()
        lastPicture = bounds.end
        if (!closed) listener.positionChanged(bounds.end)
        report(VideoPlayerState.PAUSED)
    }

    private fun finish() {
        if (loop && playing) {
            startRun(range?.start ?: Duration.ZERO)
            return
        }
        playing = false
        run?.stop()
        run = null
        output?.stop()
        if (!closed) listener.positionChanged(duration ?: lastPicture)
        report(VideoPlayerState.ENDED)
    }

    /** The limits of a player. */
    companion object {
        /** Number of frames a [VideoFrameSink] may hold at the same time without stopping the player. */
        const val HELD_FRAMES: Int = 3

        // Besides the frames of the sink a few that are decoded ahead.
        private const val BUFFERS = HELD_FRAMES + 3

        private val DEFAULT_PICTURE_TIME: Duration = Duration.ofMillis(40)

        private const val TICK = 5L
        private const val IDLE_TICK = 100L
        private const val CLOSE_TIMEOUT = 20_000L
        private const val NANOS = 1_000_000_000.0

        // 10 ms; a device may report the last samples a little late.
        private const val SOUND_TOLERANCE = AudioOutput.SAMPLE_RATE / 100
    }
}
