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

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.resources.AppClock
import org.pcsoft.app.hocal.video.ContentSource
import org.pcsoft.app.hocal.video.VideoRange
import org.pcsoft.app.hocal.video.VideoResolution
import org.pcsoft.app.hocal.video.VideoToolException
import org.pcsoft.app.hocal.video.VideoTools
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Tests of [VideoPlayer] with a real FFmpeg, which also makes the videos, and without a sound card: the sound device is
 * replaced and the clock only moves when a test moves it. The environment variable `HOCAL_FFMPEG_DIRECTORY` names the
 * folder of the programs; without it the tests are skipped, unless `HOCAL_FFMPEG_REQUIRED` is `true`.
 */
class VideoPlayerTest {

    /** Directory of the test; the videos live below it. */
    @TempDir
    lateinit var folder: Path

    // A clock that stands still until it is moved.
    private class StepClock : Clock() {
        @Volatile
        var now: Instant = Instant.parse("2026-01-01T10:00:00Z")

        fun advance(millis: Long) {
            now = now.plusMillis(millis)
        }

        override fun instant(): Instant = now

        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this
    }

    // A sound device that has heard as much as the test says.
    private class FakeOutput : AudioOutput {
        private val samples = ByteArrayOutputStream()

        @Volatile
        var written = 0L

        @Volatile
        var heard = 0L

        @Volatile
        var started = false

        @Volatile
        var closed = false

        override val position: Long get() = minOf(heard, written)

        override fun write(samples: ByteArray, offset: Int, length: Int): Int {
            synchronized(this.samples) { this.samples.write(samples, offset, length) }
            written += length / AudioOutput.FRAME_BYTES
            return length
        }

        override fun start() {
            started = true
        }

        override fun stop() {
            started = false
        }

        override fun flush() {
            written = 0
            heard = 0
            synchronized(samples) { samples.reset() }
        }

        override fun close() {
            closed = true
        }

        fun hear(millis: Long) {
            heard = millis * AudioOutput.SAMPLE_RATE / 1000
        }

        // The loudest sample written so far.
        fun peak(): Int {
            val bytes = synchronized(samples) { samples.toByteArray() }
            val values = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            var peak = 0
            for (index in 0 until values.limit()) peak = maxOf(peak, abs(values.get(index).toInt()))
            return peak
        }
    }

    private class Picture(val position: Duration, val size: VideoResolution, val blue: Int, val red: Int)

    // Takes the pictures and hears the player; holds the newest [held] frames, as a screen does.
    private class Recorder(private val held: Int = 0) : VideoFrameSink, VideoPlayerListener {
        val pictures = CopyOnWriteArrayList<Picture>()
        val states = CopyOnWriteArrayList<VideoPlayerState>()
        val positions = CopyOnWriteArrayList<Duration>()
        private val frames = ArrayDeque<VideoFrame>()

        @Volatile
        var failure: VideoToolException? = null

        @Volatile
        var duration: Duration? = null

        @Volatile
        var hasSound: Boolean? = null

        @Volatile
        var resolution: VideoResolution? = null

        @Volatile
        var frameRate: Double? = null

        val position: Duration? get() = pictures.lastOrNull()?.position
        val state: VideoPlayerState? get() = states.lastOrNull()

        override fun show(frame: VideoFrame) {
            val middle = (frame.size.height / 2 * frame.size.width + frame.size.width / 2) * 4
            val blue = frame.pixels.get(middle).toInt() and 0xFF
            val red = frame.pixels.get(middle + 2).toInt() and 0xFF
            assertEquals(frame.size.width * frame.size.height * 4, frame.pixels.limit())
            pictures.add(Picture(frame.position, frame.size, blue, red))
            frames.addLast(frame)
            while (frames.size > held) frames.removeFirst().release()
        }

        override fun opened(duration: Duration?, hasSound: Boolean, frameRate: Double?) {
            this.duration = duration
            this.hasSound = hasSound
            this.frameRate = frameRate
        }

        override fun resolutionKnown(resolution: VideoResolution) {
            this.resolution = resolution
        }

        override fun stateChanged(state: VideoPlayerState) {
            states.add(state)
        }

        override fun positionChanged(position: Duration) {
            positions.add(position)
        }

        override fun failed(failure: VideoToolException) {
            this.failure = failure
        }
    }

    private val clock = StepClock()
    private var previousClock: Clock = Clock.systemUTC()
    private val players = ArrayList<VideoPlayer>()

    @BeforeEach
    fun fixTheClock() {
        previousClock = AppClock.clock
        AppClock.clock = clock
    }

    @AfterEach
    fun closeThePlayers() {
        players.forEach(VideoPlayer::close)
        AppClock.clock = previousClock
    }

    private fun programs(): Path {
        val directory = System.getenv("HOCAL_FFMPEG_DIRECTORY")?.takeIf { it.isNotBlank() }
        if (System.getenv("HOCAL_FFMPEG_REQUIRED") == "true") {
            checkNotNull(directory) { "HOCAL_FFMPEG_DIRECTORY is not set" }
        }
        assumeTrue(directory != null, "No FFmpeg")
        return Path.of(directory!!)
    }

    private fun make(name: String, vararg arguments: String): Path {
        val file = folder.resolve(name)
        val command = listOf(programs().resolve("ffmpeg").toString(), "-v", "error") + arguments + file.toString()
        val process = ProcessBuilder(command).inheritIO().start()
        check(process.waitFor(120, TimeUnit.SECONDS) && process.exitValue() == 0) { "ffmpeg cannot make $name" }
        return file
    }

    // Red, 10 pictures per second, without sound.
    private fun silentVideo(name: String = "silent.mp4", size: String = "64x48", seconds: Int = 2): Path =
        make(name, "-f", "lavfi", "-i", "color=c=red:size=$size:rate=10", "-t", "$seconds", "-c:v", "mpeg4")

    private fun soundVideo(): Path = make(
        "sound.mp4", "-f", "lavfi", "-i", "color=c=red:size=64x48:rate=10", "-f", "lavfi", "-i",
        "sine=sample_rate=44100", "-t", "2", "-c:v", "mpeg4", "-c:a", "aac",
    )

    private fun content(file: Path) = object : ContentSource {
        override val size: Long = Files.size(file)

        override fun open(): SeekableByteChannel = FileChannel.open(file, StandardOpenOption.READ)
    }

    private fun player(
        file: Path,
        recorder: Recorder,
        output: AudioOutput? = null,
        box: VideoResolution = VideoResolution(1920, 1080),
        programs: Path = programs(),
    ): VideoPlayer =
        VideoTools(programs).player(content(file), box, recorder, recorder) { output }.also { players.add(it) }

    // Waits for [condition] without reading the time.
    private fun await(what: String, condition: () -> Boolean) {
        repeat(ATTEMPTS) {
            if (condition()) return
            Thread.sleep(PAUSE)
        }
        fail<Unit>("Never happened: $what")
    }

    private fun opened(file: Path, recorder: Recorder, output: AudioOutput? = null): VideoPlayer {
        val player = player(file, recorder, output)
        player.open()
        await("the first picture") { recorder.pictures.isNotEmpty() }
        return player
    }

    private fun millis(value: Long): Duration = Duration.ofMillis(value)

    /** Use case: an opened video stands still with its first picture, in blue, green, red and alpha. */
    @Test
    fun `a video starts paused with its first picture`() {
        val recorder = Recorder()

        opened(silentVideo(), recorder)
        clock.advance(1000)
        Thread.sleep(PAUSE * 20)

        assertEquals(listOf(VideoPlayerState.OPENING, VideoPlayerState.PAUSED), recorder.states.toList())
        assertEquals(millis(2000), recorder.duration)
        assertEquals(false, recorder.hasSound)
        assertEquals(10.0, checkNotNull(recorder.frameRate), 0.01)
        val picture = recorder.pictures.single()
        assertEquals(Duration.ZERO, picture.position)
        assertEquals(VideoResolution(64, 48), picture.size)
        assertTrue(picture.red > 200 && picture.blue < 60)
    }

    /** Use case: a playing video follows the clock; paused it stays where it is and goes on from there. */
    @Test
    fun `playing follows the clock and pause holds the position`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)

        player.play()
        await("playing") { recorder.state == VideoPlayerState.PLAYING }
        clock.advance(500)
        await("the picture at 0.5 s") { recorder.position == millis(500) }
        player.pause()
        await("paused") { recorder.state == VideoPlayerState.PAUSED }
        clock.advance(1000)
        Thread.sleep(PAUSE * 20)
        assertEquals(millis(500), recorder.position)

        player.play()
        await("playing again") { recorder.state == VideoPlayerState.PLAYING }
        clock.advance(300)
        await("the picture at 0.8 s") { recorder.position == millis(800) }
    }

    /** Use case: a seek shows the picture of the new position, paused as well as playing. */
    @Test
    fun `seeking goes to the position`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)

        player.seek(millis(1500))
        await("the picture at 1.5 s") { recorder.position == millis(1500) }
        assertEquals(VideoPlayerState.PAUSED, recorder.state)

        player.play()
        await("playing") { recorder.state == VideoPlayerState.PLAYING }
        player.seek(millis(300))
        await("the picture at 0.3 s") { recorder.position == millis(300) }
        clock.advance(200)
        await("the picture at 0.5 s") { recorder.position == millis(500) }
        assertEquals(VideoPlayerState.PLAYING, recorder.state)
    }

    /** Use case: a seek beyond the video goes to its last picture, one before it to the start. */
    @Test
    fun `seeking stays inside the video`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)

        player.seek(Duration.ofSeconds(60))
        await("the last picture") { recorder.position == millis(1900) }
        player.seek(Duration.ofSeconds(-5))
        await("the first picture again") { recorder.position == Duration.ZERO }
    }

    /** Use case: at its end the video stops; playing starts it again from the beginning. */
    @Test
    fun `the end of a video ends the playback`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)

        player.play()
        await("playing") { recorder.state == VideoPlayerState.PLAYING }
        clock.advance(5000)
        await("the end") { recorder.state == VideoPlayerState.ENDED }
        assertEquals(millis(2000), recorder.positions.last())

        val shown = recorder.pictures.size
        player.play()
        await("the first picture again") { recorder.pictures.size > shown }
        assertEquals(Duration.ZERO, recorder.pictures[shown].position)
        assertEquals(VideoPlayerState.PLAYING, recorder.state)
    }

    /** Use case: a looping video starts again at its end without stopping. */
    @Test
    fun `a looping video starts again`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)
        player.loop = true

        player.play()
        await("playing") { recorder.state == VideoPlayerState.PLAYING }
        clock.advance(5000)
        await("the start again") { recorder.pictures.size > 1 && recorder.position == Duration.ZERO }
        clock.advance(400)
        await("the second round") { recorder.position == millis(400) }
        assertTrue(VideoPlayerState.ENDED !in recorder.states)
    }

    private fun range(start: Long, end: Long) = VideoRange(millis(start), millis(end))

    /** Use case: with a range, playing begins at its start and stops at its end, and starts there again. */
    @Test
    fun `a range is played from its start to its end`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)
        player.range = range(500, 1000)

        player.play()
        await("the start of the range") { recorder.position == millis(500) }
        clock.advance(5000)
        await("the end of the range") { recorder.state == VideoPlayerState.PAUSED }
        assertEquals(millis(1000), recorder.positions.last())
        assertTrue(recorder.pictures.all { it.position < millis(1000) })

        val shown = recorder.pictures.size
        player.play()
        await("the start again") { recorder.pictures.size > shown }
        assertEquals(millis(500), recorder.pictures[shown].position)
    }

    /** Use case: a looping video with a range starts again at the start of the range. */
    @Test
    fun `a looping range starts again`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)
        player.loop = true
        player.range = range(500, 1000)

        player.play()
        await("the start of the range") { recorder.position == millis(500) }
        val shown = recorder.pictures.size
        clock.advance(600)
        await("the start again") { recorder.pictures.size > shown && recorder.position == millis(500) }
        clock.advance(200)
        await("the second round") { recorder.position == millis(700) }
        assertEquals(VideoPlayerState.PLAYING, recorder.state)
    }

    /** Use case: a seek may leave the range; a run that began behind it plays to the end of the video. */
    @Test
    fun `seeking leaves the range`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)
        player.range = range(500, 1000)
        player.seek(millis(1500))
        await("the picture at 1.5 s") { recorder.position == millis(1500) }

        player.play()
        await("the start of the range") { recorder.position == millis(500) }
        player.seek(millis(1500))
        await("behind the range again") { recorder.position == millis(1500) }
        clock.advance(5000)
        await("the end of the video") { recorder.state == VideoPlayerState.ENDED }

        val shown = recorder.pictures.size
        player.play()
        await("the start of the range again") { recorder.pictures.size > shown }
        assertEquals(millis(500), recorder.pictures[shown].position)
    }

    /** Use case: a range set while playing outside of it takes the playback to its start. */
    @Test
    fun `a range set while playing takes the playback there`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)
        player.play()
        await("playing") { recorder.state == VideoPlayerState.PLAYING }

        player.range = range(1000, 1500)

        await("the start of the range") { recorder.position == millis(1000) }
    }

    /** Use case: after the stop at the end of a range, the range is removed; playing goes on from there. */
    @Test
    fun `without the range playing goes on`() {
        val recorder = Recorder()
        val player = opened(silentVideo(), recorder)
        player.range = range(500, 1000)
        player.play()
        await("the start of the range") { recorder.position == millis(500) }
        clock.advance(5000)
        await("the end of the range") { recorder.state == VideoPlayerState.PAUSED }

        player.range = null
        player.play()
        await("the picture at 1 s") { recorder.position == millis(1000) }
        clock.advance(200)
        await("the picture at 1.2 s") { recorder.position == millis(1200) }
    }

    /** Use case: a screen keeps as many frames as it may, and the video still goes on to its end. */
    @Test
    fun `held frames do not stop the video`() {
        val recorder = Recorder(VideoPlayer.HELD_FRAMES)
        val player = opened(silentVideo(), recorder)

        player.play()
        await("playing") { recorder.state == VideoPlayerState.PLAYING }
        clock.advance(5000)

        await("the end") { recorder.state == VideoPlayerState.ENDED }
    }

    /** Use case: a video with sound follows what the device has played, not the clock. */
    @Test
    fun `the sound is the clock of the pictures`() {
        val recorder = Recorder()
        val output = FakeOutput()
        val player = opened(soundVideo(), recorder, output)
        assertEquals(true, recorder.hasSound)

        player.play()
        await("the device to play") { output.started }
        clock.advance(1000)
        Thread.sleep(PAUSE * 20)
        assertEquals(Duration.ZERO, recorder.position)

        output.hear(500)
        await("the picture at 0.5 s") { recorder.position == millis(500) }
        await("the whole sound") { output.written > AudioOutput.SAMPLE_RATE * 19L / 10 }
        player.pause()
        await("the device to stop") { !output.started }

        player.seek(millis(1000))
        await("the picture at 1 s") { recorder.position == millis(1000) }
        assertEquals(0L, output.heard)
    }

    /** Use case: after the last sound the pictures follow the clock, so the video reaches its end. */
    @Test
    fun `a video with sound ends`() {
        val recorder = Recorder()
        val output = FakeOutput()
        val player = opened(soundVideo(), recorder, output)

        player.play()
        await("the device to play") { output.started }
        output.hear(10_000)
        await("the end") {
            clock.advance(100)
            recorder.state == VideoPlayerState.ENDED
        }

        player.close()
        assertTrue(output.closed)
    }

    /** Use case: the volume scales the samples that go to the device, down to silence. */
    @Test
    fun `the volume scales the sound`() {
        val video = soundVideo()
        fun peak(volume: Double): Int {
            val recorder = Recorder()
            val output = FakeOutput()
            val player = player(video, recorder, output)
            player.volume = volume
            player.open()
            await("half a second of sound") { output.written > AudioOutput.SAMPLE_RATE / 2 }
            return output.peak()
        }

        val full = peak(1.0)

        assertTrue(full > 2000)
        assertTrue(peak(0.5) in full * 4 / 10..full * 6 / 10)
        assertEquals(0, peak(0.0))
    }

    /** Use case: a machine without sound device plays a video with sound by the clock. */
    @Test
    fun `without a sound device the clock paces the video`() {
        val recorder = Recorder()
        val player = opened(soundVideo(), recorder)

        player.play()
        await("playing") { recorder.state == VideoPlayerState.PLAYING }
        clock.advance(500)

        await("the picture at 0.5 s") { recorder.position == millis(500) }
    }

    /** Use case: a video whose pictures do not follow a fixed rate is shown by their times. */
    @Test
    fun `a changing frame rate follows the times of the pictures`() {
        val video = make(
            "vfr.mp4", "-f", "lavfi", "-i", "testsrc=size=64x48:rate=10", "-vf",
            "setpts='if(lt(N,5),N*0.1,0.5+(N-5)*0.4)/TB'", "-fps_mode", "vfr", "-frames:v", "9", "-c:v", "mpeg4",
        )
        val recorder = Recorder()
        val player = opened(video, recorder)

        player.play()
        await("playing") { recorder.state == VideoPlayerState.PLAYING }
        clock.advance(900)
        await("the picture at 0.9 s") { recorder.position == millis(900) }
        clock.advance(300)
        Thread.sleep(PAUSE * 20)
        assertEquals(millis(900), recorder.position)
        clock.advance(100)
        await("the picture at 1.3 s") { recorder.position == millis(1300) }
    }

    /** Use case: a video recorded upright is shown upright. */
    @Test
    fun `a rotated video is turned`() {
        val plain = silentVideo("plain.mp4")
        val rotated = make("rotated.mp4", "-display_rotation", "90", "-i", plain.toString(), "-c", "copy")
        val recorder = Recorder()

        opened(rotated, recorder)

        assertEquals(VideoResolution(48, 64), recorder.pictures.first().size)
        await("the resolution") { recorder.resolution == VideoResolution(48, 64) }
    }

    /** Use case: the pictures fit into the box with square pixels, keep their ratio and are never enlarged. */
    @Test
    fun `pictures are scaled into the box`() {
        fun size(file: Path, box: VideoResolution): VideoResolution {
            val recorder = Recorder()
            player(file, recorder, box = box).open()
            await("the first picture") { recorder.pictures.isNotEmpty() }
            return recorder.pictures.first().size
        }
        val wide = make(
            "wide.mp4", "-f", "lavfi", "-i", "color=c=red:size=64x48:rate=10", "-t", "1", "-vf", "setsar=2",
            "-c:v", "mpeg4",
        )

        val large = silentVideo("large.mp4", "640x360", 1)

        assertEquals(VideoResolution(320, 180), size(large, VideoResolution(320, 320)))
        // The size of the video is not that of the scaled pictures.
        val scaled = Recorder()
        player(large, scaled, box = VideoResolution(320, 320)).open()
        await("the resolution") { scaled.resolution == VideoResolution(640, 360) }
        assertEquals(VideoResolution(640, 360), size(large, VideoResolution(1920, 1080)))
        assertEquals(VideoResolution(128, 48), size(wide, VideoResolution(256, 144)))
    }

    private fun assertFails(recorder: Recorder) {
        await("the failure") { recorder.failure != null }
        assertEquals(VideoPlayerState.FAILED, recorder.state)
    }

    /** Use case: a file that is no video fails with the reason, a still picture as well. */
    @Test
    fun `a file that is no video fails`() {
        val broken = Files.write(folder.resolve("broken.mp4"), ByteArray(4000) { (it % 251).toByte() })
        val picture = make("picture.png", "-f", "lavfi", "-i", "color=c=red:size=64x48", "-frames:v", "1")

        listOf(broken, picture).forEach { file ->
            val recorder = Recorder()
            player(file, recorder).open()
            assertFails(recorder)
            assertTrue(recorder.pictures.isEmpty())
        }
    }

    /** Use case: without FFmpeg the player fails instead of doing nothing. */
    @Test
    fun `a missing FFmpeg fails`() {
        val file = Files.write(folder.resolve("any.mp4"), ByteArray(100))
        val recorder = Recorder()

        player(file, recorder, programs = folder.resolve("nowhere")).open()

        assertFails(recorder)
    }

    private fun processes(): List<ProcessHandle> = ProcessHandle.current().descendants()
        .filter { handle -> handle.isAlive && handle.info().command().orElse("").contains("ff") }
        .toList()

    /** Use case: the process that decodes is killed from outside; the player says so. */
    @Test
    fun `a killed process fails`() {
        val recorder = Recorder()
        opened(silentVideo("long.mp4", "640x360", 30), recorder)
        await("a running process") { processes().isNotEmpty() }

        processes().forEach { it.destroyForcibly() }

        assertFails(recorder)
    }

    /** Use case: closing ends processes and threads and releases the device; nothing is heard of the player any more. */
    @Test
    fun `closing releases everything`() {
        val recorder = Recorder()
        val output = FakeOutput()
        val video = soundVideo()
        val player = opened(video, recorder, output)
        player.play()
        await("playing") { recorder.state == VideoPlayerState.PLAYING }

        player.close()
        val states = recorder.states.size
        val pictures = recorder.pictures.size
        player.play()
        player.seek(millis(1000))
        clock.advance(1000)
        Thread.sleep(PAUSE * 20)

        assertEquals(states, recorder.states.size)
        assertEquals(pictures, recorder.pictures.size)
        assertTrue(output.closed)
        await("no process") { processes().isEmpty() }
        await("no thread of the player or the server") {
            Thread.getAllStackTraces().keys.none {
                it.isAlive && (it.name.startsWith("hocal-video") || it.name == "hocal-content-server")
            }
        }
    }

    /** Use case: the sound device of the machine can be asked for, also where there is none. */
    @Test
    fun `the device of the machine can be opened`() {
        JavaSoundOutput.open()?.use { assertEquals(0L, it.position) }
    }

    private companion object {
        const val PAUSE = 10L
        const val ATTEMPTS = 3000
    }
}
