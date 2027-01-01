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

package org.pcsoft.app.hocal.tool.startup.step

import org.pcsoft.app.hocal.tool.startup.ExternalToolsState
import org.pcsoft.app.hocal.tool.startup.StartupContext
import org.pcsoft.app.hocal.tool.startup.StartupStep
import org.pcsoft.app.hocal.externaltools.ToolInstaller
import org.pcsoft.app.hocal.externaltools.ToolResult
import org.pcsoft.app.hocal.externaltools.ToolStage
import org.pcsoft.app.hocal.externaltools.ToolUnavailableReason
import org.pcsoft.app.hocal.externaltools.ExternalTool
import org.pcsoft.app.hocal.externaltools.ExternalTools
import org.slf4j.LoggerFactory

/**
 * Checks the downloaded software and installs what is missing, outdated or broken. It never ends the start: software that
 * cannot be prepared is reported in the [ExternalToolsState], and the application runs without what needs it.
 *
 * @param installer installs the software; tests give one with a folder of their own
 * @param tools the software to prepare
 * @param download whether something may be downloaded; the system property [DOWNLOAD_PROPERTY] switches it off
 */
class PrepareExternalToolsStep(
    private val installer: ToolInstaller = ToolInstaller(),
    private val tools: List<ExternalTool> = ExternalTools.all,
    private val download: Boolean = System.getProperty(DOWNLOAD_PROPERTY) != "false",
) : StartupStep {
    override val messageKey = "window.splash.step.tools"

    override fun run(context: StartupContext) {
        context.put(ExternalToolsState(tools.associateWith { prepare(context, it) }))
    }

    private fun prepare(context: StartupContext, tool: ExternalTool): ToolResult {
        val result = runCatching {
            installer.prepare(tool, download) { stage, fraction ->
                context.report(fraction, keyOf(stage), tool.name)
            }
        }.getOrElse { ToolResult.Unavailable(ToolUnavailableReason.CHECK_FAILED, it) }
        if (result is ToolResult.Unavailable) {
            logger.warn("{} cannot be used: {}", tool.name, result.reason, result.cause)
        }
        return result
    }

    private fun keyOf(stage: ToolStage): String = when (stage) {
        ToolStage.CHECK -> "window.splash.step.tools.check"
        ToolStage.DOWNLOAD -> "window.splash.step.tools.download"
        ToolStage.UNPACK -> "window.splash.step.tools.unpack"
    }

    companion object {
        /** The system property that switches every download off with the value `false`. */
        const val DOWNLOAD_PROPERTY = "org.pcsoft.app.hocal.downloads"

        private val logger = LoggerFactory.getLogger(PrepareExternalToolsStep::class.java)
    }
}
