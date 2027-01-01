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

package org.pcsoft.app.hocal.app.startup.step

import org.pcsoft.app.hocal.app.startup.ExternalAppsState
import org.pcsoft.app.hocal.app.startup.StartupContext
import org.pcsoft.app.hocal.app.startup.StartupStep
import org.pcsoft.app.hocal.apps.AppInstaller
import org.pcsoft.app.hocal.apps.AppResult
import org.pcsoft.app.hocal.apps.AppStage
import org.pcsoft.app.hocal.apps.AppUnavailableReason
import org.pcsoft.app.hocal.apps.ExternalApp
import org.pcsoft.app.hocal.apps.ExternalApps
import org.slf4j.LoggerFactory

/**
 * Checks the downloaded software and installs what is missing, outdated or broken. It never ends the start: software that
 * cannot be prepared is reported in the [ExternalAppsState], and the application runs without what needs it.
 *
 * @param installer installs the software; tests give one with a folder of their own
 * @param apps the software to prepare
 * @param download whether something may be downloaded; the system property [DOWNLOAD_PROPERTY] switches it off
 */
class PrepareExternalAppsStep(
    private val installer: AppInstaller = AppInstaller(),
    private val apps: List<ExternalApp> = ExternalApps.all,
    private val download: Boolean = System.getProperty(DOWNLOAD_PROPERTY) != "false",
) : StartupStep {
    override val messageKey = "window.splash.step.apps"

    override fun run(context: StartupContext) {
        context.put(ExternalAppsState(apps.associateWith { prepare(context, it) }))
    }

    private fun prepare(context: StartupContext, app: ExternalApp): AppResult {
        val result = runCatching {
            installer.prepare(app, download) { stage, fraction ->
                context.report(fraction, keyOf(stage), app.name)
            }
        }.getOrElse { AppResult.Unavailable(AppUnavailableReason.CHECK_FAILED, it) }
        if (result is AppResult.Unavailable) {
            logger.warn("{} cannot be used: {}", app.name, result.reason, result.cause)
        }
        return result
    }

    private fun keyOf(stage: AppStage): String = when (stage) {
        AppStage.CHECK -> "window.splash.step.apps.check"
        AppStage.DOWNLOAD -> "window.splash.step.apps.download"
        AppStage.UNPACK -> "window.splash.step.apps.unpack"
    }

    companion object {
        /** The system property that switches every download off with the value `false`. */
        const val DOWNLOAD_PROPERTY = "org.pcsoft.app.hocal.downloads"

        private val logger = LoggerFactory.getLogger(PrepareExternalAppsStep::class.java)
    }
}
