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

import org.pcsoft.app.hocal.async.AsyncScope
import org.pcsoft.app.hocal.video.ContentSource

/**
 * What a [VideoOperation] asks for: the computation of a changed video. It is not computed yet.
 *
 * The computation reads the content of the video and writes a new one. It runs in a task of its own, so it cuts its work
 * into steps of the [AsyncScope] - for instance one per picture or per section -, which lets a more important task go
 * first and the user cancel it.
 *
 * @param kind the kind of the task that computes it, see `TaskKinds`
 * @param name what the operation is called, as the user reads it
 * @param computation the computation of the edit from the content of the video
 */
class VideoEditRequest(
    val kind: String,
    val name: String,
    private val computation: AsyncScope.(source: ContentSource) -> VideoEdit,
) {
    /** Computes the edit of the video [source] with the steps of [scope]. */
    fun asyncApply(scope: AsyncScope, source: ContentSource): VideoEdit = scope.computation(source)
}
