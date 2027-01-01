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

package org.pcsoft.app.hocal.app.data

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * The category "Appearance" of the settings.
 *
 * @property tileScale scale factor of a tile of the gallery
 * @property hoverZoom zoom factor of the tile under the mouse, relative to the size of the tile
 * @property historyRefreshSeconds how often, in seconds, the age of the versions in a history is brought up to date
 * @property galleryVideoPreview when the previews of videos in the gallery move
 * @property historyVideoPreview when the previews of videos in a history move
 */
@JsonPropertyOrder("tileScale", "hoverZoom", "historyRefreshSeconds", "galleryVideoPreview", "historyVideoPreview")
data class AppearanceSettings(
    @get:JsonProperty("tileScale") val tileScale: Double = DEFAULT_TILE_SCALE,
    @get:JsonProperty("hoverZoom") val hoverZoom: Double = DEFAULT_HOVER_ZOOM,
    @get:JsonProperty("historyRefreshSeconds") val historyRefreshSeconds: Int = DEFAULT_HISTORY_REFRESH_SECONDS,
    @get:JsonProperty("galleryVideoPreview") val galleryVideoPreview: VideoPreviewMode = DEFAULT_VIDEO_PREVIEW,
    @get:JsonProperty("historyVideoPreview") val historyVideoPreview: VideoPreviewMode = DEFAULT_VIDEO_PREVIEW,
) {

    companion object {
        /** Default scale factor of a tile. */
        const val DEFAULT_TILE_SCALE = 1.0

        /** Smallest scale factor of a tile. */
        const val MIN_TILE_SCALE = 0.75

        /** Largest scale factor of a tile. */
        const val MAX_TILE_SCALE = 1.25

        /** Default zoom factor of the tile under the mouse. */
        const val DEFAULT_HOVER_ZOOM = 1.25

        /** Smallest zoom factor of the tile under the mouse. */
        const val MIN_HOVER_ZOOM = 1.0

        /** Largest zoom factor of the tile under the mouse. */
        const val MAX_HOVER_ZOOM = 1.5

        /** Default interval of the age in a history, in seconds. */
        const val DEFAULT_HISTORY_REFRESH_SECONDS = 30

        /** Shortest interval of the age in a history, in seconds. */
        const val MIN_HISTORY_REFRESH_SECONDS = 10

        /** Longest interval of the age in a history, in seconds. */
        const val MAX_HISTORY_REFRESH_SECONDS = 60

        /** Default of when the preview of a video moves. */
        val DEFAULT_VIDEO_PREVIEW = VideoPreviewMode.HOVER

        /** Reads the category; every missing or unusable value has its default, every other is kept within its limits. */
        internal fun of(document: AppearanceDocument?, problems: MutableList<String>) = AppearanceSettings(
            tileScale = document?.tileScale
                ?.limited("appearance.tileScale", problems, MIN_TILE_SCALE, MAX_TILE_SCALE) ?: DEFAULT_TILE_SCALE,
            hoverZoom = document?.hoverZoom
                ?.limited("appearance.hoverZoom", problems, MIN_HOVER_ZOOM, MAX_HOVER_ZOOM) ?: DEFAULT_HOVER_ZOOM,
            historyRefreshSeconds = document?.historyRefreshSeconds?.limited(
                "appearance.historyRefreshSeconds",
                problems,
                MIN_HISTORY_REFRESH_SECONDS,
                MAX_HISTORY_REFRESH_SECONDS,
            ) ?: DEFAULT_HISTORY_REFRESH_SECONDS,
            galleryVideoPreview = mode(document?.galleryVideoPreview, "appearance.galleryVideoPreview", problems),
            historyVideoPreview = mode(document?.historyVideoPreview, "appearance.historyVideoPreview", problems),
        )

        private fun mode(text: String?, key: String, problems: MutableList<String>): VideoPreviewMode {
            if (text == null) return DEFAULT_VIDEO_PREVIEW
            return VideoPreviewMode.entries.firstOrNull { it.key == text } ?: DEFAULT_VIDEO_PREVIEW.also {
                problems += "Value $text of key '$key' is unknown and is replaced by ${it.key}"
            }
        }
    }
}
