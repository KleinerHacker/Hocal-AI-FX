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

package org.pcsoft.app.hocal.app.startup

/**
 * One job the application has to do before its first window.
 *
 * Implementations live in the package `org.pcsoft.app.hocal.app.startup.step` and are listed in [Startup.steps].
 */
interface StartupStep {
    /**
     * The key of the text in the message bundle the splash shows while the step runs. Every step names one; how far it
     * is it tells only if it can, see [StartupContext.report].
     */
    val messageKey: String

    /**
     * Does the job. It runs on the startup background thread and must finish on its own: no endless wait, no waiting
     * for the user. Work on the toolkit or on state of the FX thread does not belong here.
     *
     * @param context takes what the step hands over, under a [StartupKey] of its own
     */
    fun run(context: StartupContext)
}
