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

import org.pcsoft.app.hocal.fx.model.TaskKinds
import org.pcsoft.app.hocal.model.project.history.TrimEntryData
import org.pcsoft.app.hocal.video.VideoRange
import org.pcsoft.app.hocal.video.VideoTools

/**
 * Controller of [TrimVideoTool]: it builds the edit that keeps only a range of a video.
 *
 * @param tools cuts the video
 */
internal class TrimVideoController(private val tools: VideoTools) {

    /**
     * The edit that keeps [range] of the video.
     *
     * @param name the name of the history entry
     */
    fun request(range: VideoRange, name: String): VideoEditRequest =
        VideoEditRequest(TaskKinds.TRIM, name) { source ->
            asyncStep {
                val data = TrimEntryData(range.start.toMillis(), range.end.toMillis())
                VideoEdit(name, data, EXTENSION) { consume -> tools.trim(source, range, consume) }
            }
        }

    private companion object {
        const val EXTENSION = "mp4"
    }
}
