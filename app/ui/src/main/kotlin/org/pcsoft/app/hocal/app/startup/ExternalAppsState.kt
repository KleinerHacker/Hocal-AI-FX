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

package org.pcsoft.app.hocal.app.startup

import org.pcsoft.app.hocal.apps.AppResult
import org.pcsoft.app.hocal.apps.ExternalApp
import org.pcsoft.app.hocal.apps.ExternalApps
import java.nio.file.Path

/**
 * What became of the downloaded software at the start.
 *
 * @property results the result of every piece of software
 */
data class ExternalAppsState(val results: Map<ExternalApp, AppResult>) {
    /**
     * The folder [app] is installed in, or `null` if it cannot be used. It is only told if the programs have reported
     * the pinned version, so nothing is ever run with another one.
     */
    fun directoryOf(app: ExternalApp): Path? =
        (results[app] as? AppResult.Ready)?.takeIf { it.version == app.version }?.directory

    /** Whether there is an FFmpeg of the pinned version for the video functions. */
    val videoAvailable: Boolean
        get() = directoryOf(ExternalApps.FFMPEG) != null
}
