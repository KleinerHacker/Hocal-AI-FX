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

import org.pcsoft.app.hocal.model.project.history.HistoryEntryData
import org.pcsoft.app.hocal.video.ContentSource

/**
 * The changed video a [VideoOperation] has computed, ready to become a version of its medium.
 *
 * The content is not held in memory as a whole: a video can be large, and like every content of the project it is never
 * on disk in the clear.
 *
 * @property name what the version is called
 * @property data what the history keeps about the operation
 * @property content the content of the changed video
 */
class VideoEdit(
    val name: String,
    val data: HistoryEntryData,
    val content: ContentSource,
)
