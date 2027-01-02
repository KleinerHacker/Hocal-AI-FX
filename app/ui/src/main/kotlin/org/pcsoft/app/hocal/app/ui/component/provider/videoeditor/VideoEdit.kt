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
import java.io.InputStream

/**
 * The changed video a [VideoOperation] has prepared, ready to become a version of its medium.
 *
 * Its content is not held in memory as a whole: a video can be large, and like every content of the project it is never
 * on disk in the clear. It is a stream that [write] makes while it is read.
 *
 * @property name what the version is called
 * @property data what the history keeps about the operation
 * @property extension the kind of file the content is, for instance `mp4`
 * @property write computes the content and hands it to the reader it gets; it takes as long as the computation and is
 * stopped by an interrupt of the calling thread
 */
class VideoEdit(
    val name: String,
    val data: HistoryEntryData,
    val extension: String,
    val write: (consume: (InputStream) -> Unit) -> Unit,
)
