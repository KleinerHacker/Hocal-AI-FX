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

package org.pcsoft.app.hocal.app.ui.window

/** Why a video could not be edited. */
internal sealed interface VideoEditFailure {

    /** The medium holds as many versions as it can. */
    data object Full : VideoEditFailure

    /** The changed video is larger than one version can be. */
    data object TooLarge : VideoEditFailure

    /**
     * The video could not be computed or stored.
     *
     * @property reason what went wrong
     */
    data class Failed(val reason: String) : VideoEditFailure
}
