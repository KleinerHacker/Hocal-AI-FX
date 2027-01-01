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
 * An operation the image editor offers to change an image, whatever it is operated with. Every kind of operation - a
 * tool used with the mouse for instance - adds how it is used; all of them end in an [ImageEditRequest], whose computation gives an [ImageEdit].
 */
interface ImageOperation {
    /** Identifies the operation, unique among all operations of its kind. */
    val id: String

    /** The key of the name in the message bundle. */
    val textKey: String

    /** The name of the icon, see `HocalIcons`. */
    val icon: String

    /** The group the operation is shown in. */
    val group: ImageOperationGroup
}

/**
 * A group of image operations; an operation panel shows one pane per group.
 */
interface ImageOperationGroup {
    /** Identifies the group, unique among all groups. */
    val id: String

    /** The key of the title in the message bundle. */
    val titleKey: String
}

/** The group "Color Filters", that of the filters which change the colours of a picture. */
data object ColorFilterOperationGroup : ImageOperationGroup {
    override val id: String = "color"
    override val titleKey: String = "component.imageOperation.group.color"
}

/** The group "General" of the tools. */
data object GeneralOperationGroup : ImageOperationGroup {
    override val id: String = "general"
    override val titleKey: String = "component.imageOperation.group.general"
}
