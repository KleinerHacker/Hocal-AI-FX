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
import org.pcsoft.app.hocal.video.VideoTools

/**
 * Creates the thumbnails of one kind of media and tells which stored ones are usable. A new kind needs an implementation
 * of this interface, its [ThumbnailType] if there is none yet, and an entry in [standard] and [canShow].
 *
 * All creators of the same [type] accept the same thumbnails. A creator holds no state, so several threads may use it at
 * once.
 */
interface ThumbnailCreator {

    /** The kind of the thumbnails this creator makes. */
    val type: ThumbnailType

    /**
     * Whether [create] stops at an interrupt of its thread with an [InterruptedException], so it can be ended at any
     * time and run again later. It is `false` for a creator that is done quickly and is not to be interrupted.
     */
    val interruptible: Boolean get() = false

    /**
     * Whether this creator reads files with [extension], given without the dot; capitals do not matter.
     */
    fun supports(extension: String): Boolean

    /**
     * Creates the thumbnail of the media file in [content], which is read from any position and as often as needed.
     *
     * @throws ThumbnailException if [content] cannot be decoded.
     * @throws java.io.IOException if [content] cannot be read.
     * @throws InterruptedException if the creator is [interruptible] and its thread is interrupted.
     */
    fun create(content: ContentSource): Thumbnail

    /**
     * Whether [thumbnail], of the kind of this creator and read from somewhere, can be shown. One that cannot has to be
     * created again.
     */
    fun isUsable(thumbnail: Thumbnail): Boolean

    /** The known creators. */
    companion object {
        /**
         * The creators in the order they are asked for an extension. Videos get previews only with [videoTools], that
         * is with a usable FFmpeg.
         */
        fun standard(videoTools: VideoTools? = null): List<ThumbnailCreator> =
            listOfNotNull(ImageThumbnailCreator(), videoTools?.let(::VideoThumbnailCreator))

        /**
         * Whether [thumbnail], read from somewhere, can be shown; one that cannot has to be created again. A stored
         * preview of a video stays usable without FFmpeg.
         */
        fun canShow(thumbnail: Thumbnail): Boolean = when (thumbnail.type) {
            ThumbnailType.IMAGE -> ImageThumbnailCreator().isUsable(thumbnail)
            ThumbnailType.VIDEO -> VideoThumbnailCreator.isPreview(thumbnail.content)
        }
    }
}
