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
import org.pcsoft.app.hocal.video.VideoResolution
import org.pcsoft.app.hocal.video.VideoToolException
import org.pcsoft.app.hocal.video.VideoTools
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Creates the animated previews of videos with [VideoTools]: a WebP without sound that loops forever, in the box of a
 * thumbnail. It takes every file that is no image, because FFmpeg decides by the content, not by the extension, whether
 * a file is a video.
 *
 * Nothing is written to disk, so the content of an encrypted project never reaches it in the clear.
 *
 * @param tools the calls to FFmpeg.
 */
class VideoThumbnailCreator(private val tools: VideoTools) : ThumbnailCreator {

    private val images = ImageThumbnailCreator()

    override val type: ThumbnailType = ThumbnailType.VIDEO

    override val interruptible: Boolean = true

    override fun supports(extension: String): Boolean = !images.supports(extension)

    override fun create(content: ContentSource): Thumbnail {
        val box = VideoResolution(ImageThumbnailCreator.MAX_WIDTH, ImageThumbnailCreator.MAX_HEIGHT)
        return try {
            Thumbnail(type, tools.preview(content, box, MAX_SIZE))
        } catch (e: VideoToolException) {
            throw ThumbnailException("The video cannot be previewed", e)
        }
    }

    override fun isUsable(thumbnail: Thumbnail): Boolean = isPreview(thumbnail.content)

    /** The size of a preview. */
    companion object {
        /** Largest size of a preview in bytes: 1 MiB, as much as a project file keeps. */
        const val MAX_SIZE: Int = 1024 * 1024

        // "RIFF", the size and "WEBP".
        private const val FILE_HEADER = 12
        private const val CHUNK_HEADER = 8

        // The extended header: flags, three bytes that are not used, width - 1 and height - 1 in three bytes each.
        private const val EXTENDED_HEADER = 10
        private const val ANIMATION = 0x02

        // Whether [content] is an animated WebP with complete chunks that fits into the box of a thumbnail. There is no
        // decoder here, so the pictures themselves are not looked into.
        internal fun isPreview(content: ByteArray): Boolean {
            if (content.size > MAX_SIZE || content.size < FILE_HEADER + CHUNK_HEADER + EXTENDED_HEADER) return false
            val bytes = ByteBuffer.wrap(content).order(ByteOrder.LITTLE_ENDIAN)
            if (name(content, 0) != "RIFF" || bytes.getInt(4) != content.size - CHUNK_HEADER) return false
            if (name(content, 8) != "WEBP" || name(content, FILE_HEADER) != "VP8X") return false
            val header = FILE_HEADER + CHUNK_HEADER
            if (content[header].toInt() and ANIMATION == 0) return false
            if (length(content, header + 4) > ImageThumbnailCreator.MAX_WIDTH) return false
            if (length(content, header + 7) > ImageThumbnailCreator.MAX_HEIGHT) return false
            var position = FILE_HEADER
            var pictures = 0
            while (position < content.size) {
                if (position + CHUNK_HEADER > content.size) return false
                val size = bytes.getInt(position + 4)
                if (size < 0 || size > content.size - position - CHUNK_HEADER) return false
                if (name(content, position) == "ANMF") pictures++
                // A chunk of an odd size is followed by a byte of padding.
                position += CHUNK_HEADER + size + (size and 1)
            }
            return pictures > 0
        }

        private fun name(content: ByteArray, position: Int): String = String(content, position, 4, Charsets.US_ASCII)

        private fun length(content: ByteArray, position: Int): Int =
            ((content[position].toInt() and 0xFF) or
                (content[position + 1].toInt() and 0xFF shl 8) or
                (content[position + 2].toInt() and 0xFF shl 16)) + 1
    }
}
