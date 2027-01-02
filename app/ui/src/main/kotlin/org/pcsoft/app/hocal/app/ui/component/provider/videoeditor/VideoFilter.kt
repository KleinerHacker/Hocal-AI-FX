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

package org.pcsoft.app.hocal.app.ui.component.provider.videoeditor

/**
 * A [VideoOperation] that computes every picture of a video anew. It is chosen in the filter panel.
 */
interface VideoFilter : VideoOperation {
    /** The registration place of the filters. */
    companion object {
        /**
         * All filters of the application, in the order they are shown; the groups follow the order of their first
         * filter. A further filter is added here only.
         */
        fun standard(): List<VideoFilter> = listOf(NegativeVideoFilter, BlackWhiteVideoFilter, GrayscaleVideoFilter)
    }
}
