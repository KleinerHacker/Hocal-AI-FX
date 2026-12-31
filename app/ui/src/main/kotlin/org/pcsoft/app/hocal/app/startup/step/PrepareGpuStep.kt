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

import org.pcsoft.app.hocal.app.startup.StartupContext
import org.pcsoft.app.hocal.app.startup.StartupStep
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime

/**
 * Looks for the GPU device of the image filters, which takes a moment and would otherwise delay the main window. The
 * device is not thread safe; it is only created here and used on the FX thread afterwards, never by both at once.
 */
class PrepareGpuStep : StartupStep {
    override val messageKey = "window.splash.step.gpu"

    override fun run(context: StartupContext) {
        FilterRuntime.shared
    }
}
