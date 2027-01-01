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

package org.pcsoft.app.hocal.app.ui.util

import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.fx.model.MediaCategory
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel

/**
 * Whether the current version of this medium is an image, decided by its extension like its tile does; `false` without a
 * version.
 */
internal val ProjectMediaModel.isImage: Boolean
    get() = ImageFiles.isImageExtension(currentExtension)

/** Whether the current version of this medium is a video, decided by its extension; `false` without a version. */
internal val ProjectMediaModel.isVideo: Boolean
    get() = !isImage && MediaCategory.ofExtension(currentExtension) == MediaCategory.VIDEO

private val ProjectMediaModel.currentExtension: String
    get() = historyModels.lastOrNull()?.extension.orEmpty()

/** Every medium of this container and of all folders below it, the own media first. */
internal fun ProjectContainerModel.mediaBelow(): List<ProjectMediaModel> =
    mediaModels + folderModels.flatMap { it.mediaBelow() }
