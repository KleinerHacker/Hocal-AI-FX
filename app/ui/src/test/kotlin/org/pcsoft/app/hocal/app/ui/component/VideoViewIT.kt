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

package org.pcsoft.app.hocal.app.ui.component

import javafx.scene.Scene
import javafx.scene.image.ImageView
import javafx.scene.image.PixelFormat
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.app.ui.VideoSupport
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.VideoViewTestData.content
import org.pcsoft.app.hocal.app.ui.component.VideoViewTestData.nothingRuns
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.video.ContentSource
import org.pcsoft.app.hocal.video.VideoRange
import org.pcsoft.app.hocal.video.VideoTools
import org.pcsoft.app.hocal.video.player.VideoPlayerState
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** Integration test of the video view, shown in a real stage, playing videos without sound with the real FFmpeg. */
@ExtendWith(ApplicationExtension::class)
class VideoViewIT {

    @TempDir
    private lateinit var directory: Path

    private lateinit var stage: Stage
    private lateinit var view: VideoView
    private lateinit var box: StackPane
    private var previous: VideoTools? = null

    /**
     * Shows an empty video view.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        view = VideoView()
        box = StackPane(view)
        stage.scene = Scene(box, 200.0, 150.0)
        stage.show()
    }

    /** Remembers the tools of the application. */
    @BeforeEach
    fun remember() {
        previous = onFx { ProjectManager.videoTools }
    }

    /** Closes the player and restores the tools of the application. */
    @AfterEach
    fun restore() {
        onFx {
            view.source = null
            ProjectManager.videoTools = previous
        }
    }

    private fun await(seconds: Long = 20, condition: () -> Boolean) {
        WaitForAsyncUtils.waitFor(seconds, TimeUnit.SECONDS) { onFx { condition() } }
    }

    private fun picture() = (view.lookup("#imgFrame") as ImageView).image

    private fun pixels(): IntArray {
        val image = picture()
        val width = image.width.toInt()
        val height = image.height.toInt()
        val result = IntArray(width * height)
        image.pixelReader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), result, 0, width)
        return result
    }

    // Lets FFmpeg be used and returns the content of a new video.
    private fun video(name: String = "clip.mp4", seconds: Int = 1, size: String = "64x48", rate: Int = 10): ContentSource {
        val programs = VideoSupport.programs()
        onFx { ProjectManager.videoTools = VideoTools(programs) }
        return content(VideoSupport.video(programs, directory, name, seconds, size, rate))
    }

    // Opens the video and waits for its first picture.
    private fun open(source: ContentSource) {
        onFx { view.source = source }
        await { view.state == VideoPlayerState.PAUSED && picture() != null }
    }

    private fun assertAt(expected: Duration) {
        val actual = onFx { view.position }
        assertTrue(actual.minus(expected).abs() <= TOLERANCE) { "Position $actual instead of $expected" }
    }

    private fun assertReleased() {
        await { view.state == null && picture() == null }
        await { nothingRuns() }
    }

    // Plays a little and pauses, so the video stands somewhere behind its start.
    private fun playAndPause(): Duration {
        onFx { view.play() }
        await { view.position >= Duration.ofMillis(500) }
        onFx { view.pause() }
        await { view.state == VideoPlayerState.PAUSED }
        return onFx { view.position }
    }

    // Takes the view off screen and back and checks what is released and restored.
    private fun assertReleasedAndRestored(leave: () -> Unit, comeBack: () -> Unit) {
        open(video(seconds = 3))
        val position = playAndPause()
        val duration = onFx { view.duration }

        onFx { leave() }

        assertReleased()
        assertEquals(position, onFx { view.position })
        assertEquals(duration, onFx { view.duration })

        onFx { comeBack() }

        await { view.state == VideoPlayerState.PAUSED && picture() != null }
        assertAt(position)
    }

    /** Use case: a video shows its first picture and stands still at its start, with its length known. */
    @Test
    fun showsTheFirstPicturePaused() {
        open(video())

        assertEquals(64.0, onFx { picture().width })
        assertEquals(48.0, onFx { picture().height })
        assertEquals(Duration.ZERO, onFx { view.position })
        val duration = checkNotNull(onFx { view.duration })
        assertTrue(duration.minus(Duration.ofSeconds(1)).abs() <= TOLERANCE) { "Duration $duration" }
    }

    /** Use case: with a range, the video is played from its start and stops at its end. */
    @Test
    fun playsTheRangeOnly() {
        open(video(seconds = 2))

        onFx {
            view.range = VideoRange(Duration.ofMillis(500), Duration.ofSeconds(1))
            view.play()
        }

        await { view.state == VideoPlayerState.PAUSED && view.position == Duration.ofSeconds(1) }
    }

    /** Use case: a played video runs to its end and stands there. */
    @Test
    fun playsToTheEnd() {
        open(video())

        onFx { view.play() }

        await { view.state == VideoPlayerState.ENDED }
        assertEquals(onFx { view.duration }, onFx { view.position })
    }

    /** Use case: a paused video keeps its position. */
    @Test
    fun pauseHoldsThePosition() {
        open(video(seconds = 3))

        val position = playAndPause()
        WaitForAsyncUtils.sleep(500, TimeUnit.MILLISECONDS)

        assertEquals(position, onFx { view.position })
    }

    /** Use case: a seek while paused shows the picture of that place and stays paused. */
    @Test
    fun seeksWhilePaused() {
        open(video())
        val first = onFx { pixels() }

        onFx { view.seek(Duration.ofMillis(500)) }

        await { view.position == Duration.ofMillis(500) && !pixels().contentEquals(first) }
        assertEquals(VideoPlayerState.PAUSED, onFx { view.state })
        val sought = onFx { pixels() }
        WaitForAsyncUtils.sleep(300, TimeUnit.MILLISECONDS)
        assertArrayEquals(sought, onFx { pixels() })
    }

    /** Use case: a video asked to loop starts again at its end and goes on playing. */
    @Test
    fun loopsWhenAskedBeforeItOpens() {
        onFx { view.loop = true }
        open(video())
        onFx { view.play() }

        assertStartsAgain()
    }

    /** Use case: the loop is switched on while the video is open. */
    @Test
    fun loopsWhenAskedWhileItIsOpen() {
        open(video())
        onFx {
            view.loop = true
            view.play()
        }

        assertStartsAgain()
    }

    // The position goes back while the video is still playing.
    private fun assertStartsAgain() {
        var last = Duration.ZERO
        await {
            val now = onFx { view.position }
            val back = now < last
            last = now
            back
        }
        assertEquals(VideoPlayerState.PLAYING, onFx { view.state })
    }

    /** Use case: the volume is the recorded one at first and stays between silent and that. */
    @Test
    fun keepsTheVolumeInItsRange() {
        assertEquals(1.0, onFx { view.volume })

        val values = onFx {
            listOf(0.5, 2.0, -1.0).map {
                view.volume = it
                view.volume
            }
        }

        assertEquals(listOf(0.5, 1.0, 0.0), values)
    }

    /** Use case: an invisible view releases player and picture; visible again it is where it was. */
    @Test
    fun invisibleViewReleasesThePlayer() {
        assertReleasedAndRestored({ view.isVisible = false }, { view.isVisible = true })
    }

    /** Use case: a view taken out of the scene releases player and picture; back in it is where it was. */
    @Test
    fun removedViewReleasesThePlayer() {
        assertReleasedAndRestored({ box.children.remove(view) }, { box.children.add(view) })
    }

    /** Use case: the view of a hidden window releases player and picture; shown again it is where it was. */
    @Test
    fun hiddenWindowReleasesThePlayer() {
        assertReleasedAndRestored({ stage.hide() }, { stage.show() })
    }

    /** Use case: a view whose video is taken away shows nothing and forgets where it was. */
    @Test
    fun removingTheSourceReleasesThePlayer() {
        open(video(seconds = 3))
        playAndPause()

        onFx { view.source = null }

        assertReleased()
        assertEquals(Duration.ZERO, onFx { view.position })
        assertNull(onFx { view.duration })
    }

    /** Use case: another video takes the place of the shown one and starts at its beginning. */
    @Test
    fun exchangingTheSourceShowsTheOtherVideo() {
        val other = video("other.mp4", size = "96x72")
        open(video(seconds = 3))
        playAndPause()

        onFx { view.source = other }

        await { view.state == VideoPlayerState.PAUSED && picture()?.width == 96.0 }
        assertEquals(72.0, onFx { picture().height })
        assertEquals(Duration.ZERO, onFx { view.position })
    }

    /** Use case: without a usable FFmpeg the view says that the video cannot be played. */
    @Test
    fun failsWithoutFfmpeg() {
        val file = Files.writeString(directory.resolve("clip.mp4"), "Not needed")

        onFx {
            ProjectManager.videoTools = null
            view.source = content(file)
        }

        assertEquals(VideoPlayerState.FAILED, onFx { view.state })
        assertNull(onFx { picture() })
    }

    /** Use case: a broken file cannot be played; the view says so and shows nothing. */
    @Test
    fun failsWithABrokenFile() {
        val programs = VideoSupport.programs()
        val file = Files.writeString(directory.resolve("broken.mp4"), "This is no video")

        onFx {
            ProjectManager.videoTools = VideoTools(programs)
            view.source = content(file)
        }

        await { view.state == VideoPlayerState.FAILED }
        assertNull(onFx { picture() })
    }

    /** Use case (load): a full HD video is shown without losing more than a few pictures, and a seek is quick. */
    @Test
    fun playsAndSeeksAFullHdVideo() {
        open(video(seconds = 3, size = "1920x1080", rate = 30))
        val positions = ConcurrentHashMap.newKeySet<Duration>()
        onFx {
            positions.add(view.position)
            view.positionProperty.addListener { _, _, position -> positions.add(position) }
            view.play()
        }

        await { view.state == VideoPlayerState.ENDED }
        assertTrue(positions.size >= 85) { "Only ${positions.size} positions" }

        val last = onFx { pixels() }
        onFx { view.seek(Duration.ofMillis(2500)) }

        await(1) {
            view.position.minus(Duration.ofMillis(2500)).abs() <= TOLERANCE && !pixels().contentEquals(last)
        }
    }

    private companion object {
        val TOLERANCE: Duration = Duration.ofMillis(100)
    }
}
