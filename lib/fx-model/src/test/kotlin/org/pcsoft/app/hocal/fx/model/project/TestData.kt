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

package org.pcsoft.app.hocal.fx.model.project

import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import java.time.Instant
import java.util.UUID

/** Fixed point in time of the test data. */
val CREATED: Instant = Instant.parse("2026-01-01T10:00:00Z")

/** A later fixed point in time. */
val LATER: Instant = Instant.parse("2026-02-01T10:00:00Z")

/** An even later fixed point in time. */
val LATEST: Instant = Instant.parse("2026-03-01T10:00:00Z")

/** Creates a fixed UUID from [number]. */
fun uuid(number: Int): UUID = UUID(0L, number.toLong())

/** The first history entry of a medium, the original, with fixed values. */
fun entry(number: Int = 1) = HistoryEntry(uuid(number), "png", CREATED)

/** A later history entry with fixed values: the result of a filter. */
fun edit(number: Int) = HistoryEntry(uuid(number), "png", CREATED, FilterEntryData(NegativeFilterSettings))

/** A media file with one history entry. */
fun media(number: Int = 2) = ProjectMedia(uuid(number), "Portrait", mutableListOf(entry(number + 100)))

/** A folder with a media file and a subfolder holding another one. */
fun folder(number: Int = 3) = ProjectFolder(
    uuid(number),
    "Characters",
    mutableListOf(ProjectFolder(uuid(number + 1), "Heroes", mutableListOf(), mutableListOf(media(number + 2)))),
    mutableListOf(media(number + 3)),
)

/** A whole project tree with fixed values; two calls give equal but distinct trees. */
fun project() = Project(ProjectInfo(CREATED, CREATED), mutableListOf(folder()), mutableListOf(media(20)))
