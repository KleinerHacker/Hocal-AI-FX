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

import com.fasterxml.jackson.annotation.JsonIgnore

/**
 * The settings of one filter. EVERY filter has a settings class of its own, a filter without settings an empty
 * `data object`. An implementation is an immutable value object: the kernels of the filter compute with it and the
 * history entry keeps it, so it needs no FX model.
 *
 * A new implementation is read by [FilterSettingsDocument] and described by `manifest.schema.json`.
 */
sealed interface FilterSettings {
    /** Id of the filter these settings belong to. */
    @get:JsonIgnore
    val filterId: String

    /** Whether the filter has no settings at all, so that there is nothing to write into the manifest. */
    fun hasNoValues(): Boolean = false
}
