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

package org.pcsoft.app.hocal.app.ui.component.provider.editor

/**
 * The tool of the video editor that trims a sequence out of a video. It is offered like the tools of the image editor,
 * but has no function yet.
 */
data object TrimVideoTool : ImageOperation {
    override val id: String = "trim"
    override val textKey: String = "component.videoToolPanel.tool.trim"
    override val icon: String = "trim"
    override val group: ImageOperationGroup = GeneralOperationGroup
}
