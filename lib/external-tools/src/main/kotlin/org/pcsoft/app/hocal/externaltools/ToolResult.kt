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

package org.pcsoft.app.hocal.externaltools

import java.nio.file.Path

/** What became of the preparation of a piece of software. */
sealed interface ToolResult {
    /**
     * The software is installed, runs and reports the pinned version.
     *
     * @property directory its folder
     * @property version the version its programs have reported
     */
    data class Ready(val directory: Path, val version: String) : ToolResult

    /**
     * The software cannot be used.
     *
     * @property reason why
     * @property cause the failure behind it, if there is one
     */
    data class Unavailable(val reason: ToolUnavailableReason, val cause: Throwable? = null) : ToolResult
}
