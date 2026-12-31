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

package org.pcsoft.app.hocal.app.ui.component.provider.preview

/**
 * How a picture is laid into the space of its preview.
 */
enum class PreviewFit {

    /** The picture fills the whole space; what does not fit the proportions is cut off at the edges, centered. */
    COVER,

    /** The picture is shown completely, with its proportions kept; the space it does not need stays empty. */
    CONTAIN,
}
