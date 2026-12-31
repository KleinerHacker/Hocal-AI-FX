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

package org.pcsoft.app.hocal.model.project

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder

/**
 * The whole content of a Hocal AI project: its metadata and the tree of folders and media files.
 * The project is the root of that tree itself - it carries the folders and media files of the ZIP
 * root directly, so there is no separate root object, and the root has neither an id nor a display
 * name of its own. As the root of the tree it is a [ProjectContainer], like every [ProjectFolder]
 * below it.
 *
 * @property info Metadata of the project, independent of its tree.
 * @property folders Folders directly in the project root.
 * @property media Media files directly in the project root.
 */
@JsonPropertyOrder("info", "folders", "media")
data class Project @JsonCreator constructor(
    @JsonProperty("info", required = true) var info: ProjectInfo = ProjectInfo(),
    @JsonProperty("folders", required = true) override var folders: MutableList<ProjectFolder> = mutableListOf(),
    @JsonProperty("media", required = true) override var media: MutableList<ProjectMedia> = mutableListOf(),
) : ProjectContainer
