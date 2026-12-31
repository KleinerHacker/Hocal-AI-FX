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

package org.pcsoft.app.hocal.model.project.history

import com.fasterxml.jackson.annotation.JsonCreator

/**
 * The data of a history entry that was not derived from any other version - the first entry of a
 * medium's history. It carries no properties of its own.
 */
object OriginalEntryData : HistoryEntryData {

    /**
     * Resolves deserialized `original` data to this singleton. Jackson needs a public creator to
     * bind through; a Kotlin `object` has no accessible constructor of its own, so this static factory
     * stands in for one.
     */
    @JvmStatic
    @JsonCreator
    fun create(): OriginalEntryData = this
}
