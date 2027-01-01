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
import com.github.kokorin.jaffree.ffprobe.FFprobe
import com.github.kokorin.jaffree.ffprobe.FFprobeResult
import com.github.kokorin.jaffree.ffprobe.Stream
import com.github.kokorin.jaffree.process.JaffreeAbnormalExitException
import java.nio.file.Path
import java.time.Duration
import kotlin.math.roundToLong

/**
 * The calls to FFmpeg. Every call starts a process of its own and blocks until it has ended.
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
    fun probe(file: Path): VideoProbe = read {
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
    fun probe(content: ContentSource): VideoProbe = ContentServer(content).use { server ->
        read {
            prober()
                // The content must never pass a proxy the environment names; anything but an HTTP address disables it.
                .addArguments("-http_proxy", "none")
                .setInput(server.address)
                .execute()
        }.toProbe()
    }

    private fun prober(): FFprobe = FFprobe.atPath(programs).setShowStreams(true).setShowFormat(true)

    private fun read(call: () -> FFprobeResult): FFprobeResult = try {
        call()
    } catch (e: JaffreeAbnormalExitException) {
        val output = e.processErrorLogMessages.joinToString("\n") { it.message }
        throw VideoToolException("ffprobe cannot read the file", output, e)
    } catch (e: JaffreeException) {
        throw VideoToolException("ffprobe cannot be run", "", e)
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
}
