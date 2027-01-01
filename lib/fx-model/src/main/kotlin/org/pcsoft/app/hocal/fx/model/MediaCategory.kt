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

package org.pcsoft.app.hocal.fx.model

/**
 * The kind of a media file, taken from its MIME type: the part before the slash. A project stores the extension of a
 * file only, so the MIME type follows from the extension through a fixed table, the same on every system.
 */
enum class MediaCategory {
    /** A still image, MIME type `image/...`. */
    IMAGE,

    /** A video, MIME type `video/...`. */
    VIDEO,

    /** A sound, MIME type `audio/...`. */
    AUDIO,

    /** Every other MIME type, and a file whose type is not known. */
    OTHER;

    /** Finds the category of a MIME type or of a file extension. */
    companion object {
        private val MIME_TYPES: Map<String, String> = mapOf(
            "avif" to "image/avif",
            "bmp" to "image/bmp",
            "gif" to "image/gif",
            "heic" to "image/heic",
            "jpeg" to "image/jpeg",
            "jpg" to "image/jpeg",
            "png" to "image/png",
            "svg" to "image/svg+xml",
            "tif" to "image/tiff",
            "tiff" to "image/tiff",
            "wbmp" to "image/vnd.wap.wbmp",
            "webp" to "image/webp",
            "avi" to "video/x-msvideo",
            "m4v" to "video/mp4",
            "mkv" to "video/x-matroska",
            "mov" to "video/quicktime",
            "mp4" to "video/mp4",
            "mpeg" to "video/mpeg",
            "mpg" to "video/mpeg",
            "webm" to "video/webm",
            "wmv" to "video/x-ms-wmv",
            "flv" to "video/x-flv",
            "ts" to "video/mp2t",
            "m2ts" to "video/mp2t",
            "3gp" to "video/3gpp",
            "ogv" to "video/ogg",
            "aac" to "audio/aac",
            "aif" to "audio/aiff",
            "aiff" to "audio/aiff",
            "flac" to "audio/flac",
            "m4a" to "audio/mp4",
            "mp3" to "audio/mpeg",
            "ogg" to "audio/ogg",
            "opus" to "audio/opus",
            "wav" to "audio/wav",
            "wma" to "audio/x-ms-wma",
        )

        /** The extensions of all videos, in lower case and without the dot. */
        val videoExtensions: Set<String> = MIME_TYPES.filterValues { it.startsWith("video/") }.keys

        /** The category of the MIME type [mimeType], for instance `image/png`; [OTHER] for `null`. */
        fun ofMimeType(mimeType: String?): MediaCategory = when (mimeType?.substringBefore('/')?.lowercase()) {
            "image" -> IMAGE
            "video" -> VIDEO
            "audio" -> AUDIO
            else -> OTHER
        }

        /** The category of a file with the extension [extension], without the dot; capitals do not matter. */
        fun ofExtension(extension: String): MediaCategory = ofMimeType(MIME_TYPES[extension.lowercase()])
    }
}
