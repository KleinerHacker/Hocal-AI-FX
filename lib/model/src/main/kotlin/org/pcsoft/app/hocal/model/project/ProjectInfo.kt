/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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
import org.pcsoft.app.hocal.model.internal.AppClock
import java.time.Instant

/**
 * Metadata of a project, independent of its tree of folders and media files.
 *
 * @property name Display name of the whole project.
 * @property created Point in time the project was first created.
 * @property modified Point in time the project was last saved.
 */
@JsonPropertyOrder("name", "created", "modified")
data class ProjectInfo @JsonCreator constructor(
    @JsonProperty("name", required = true) var name: String = "",
    @JsonProperty("created", required = true) var created: Instant = AppClock.now(),
    @JsonProperty("modified", required = true) var modified: Instant = AppClock.now(),
)
