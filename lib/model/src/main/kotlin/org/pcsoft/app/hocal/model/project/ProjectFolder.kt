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
import java.util.UUID

/**
 * One folder of the project tree, nested to any depth. The project root is no folder of its own;
 * [Project] carries the folders and media files of the ZIP root directly. Both are a
 * [ProjectContainer]; unlike the project, a folder additionally carries an id and a display name.
 *
 * @property id UUID of the folder; mapped in the ZIP to a directory named by this UUID, without extension.
 * @property name Display name of the folder; exists only in the YAML, never as part of the ZIP path.
 * @property folders Subfolders nested directly in this folder.
 * @property media Media files directly in this folder.
 */
@JsonPropertyOrder("id", "name", "folders", "media")
data class ProjectFolder @JsonCreator constructor(
    @JsonProperty("id", required = true) var id: UUID = UUID.randomUUID(),
    @JsonProperty("name", required = true) var name: String = "",
    @JsonProperty("folders", required = true) override var folders: MutableList<ProjectFolder> = mutableListOf(),
    @JsonProperty("media", required = true) override var media: MutableList<ProjectMedia> = mutableListOf(),
) : ProjectContainer
