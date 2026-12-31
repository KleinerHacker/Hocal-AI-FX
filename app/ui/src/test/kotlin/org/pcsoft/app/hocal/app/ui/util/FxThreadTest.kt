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

package org.pcsoft.app.hocal.app.ui.util

import javafx.application.Platform
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import org.testfx.util.WaitForAsyncUtils
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Tests of [runOnFxThread]: the action always ends up on the FX thread, at once when the caller already is on it.
 */
@ExtendWith(ApplicationExtension::class)
class FxThreadTest {

    /**
     * Starts the toolkit; the test framework needs a stage although the tests show none.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
    }

    /**
     * Use case: a caller on the FX thread sees the effect of the action when the call returns, because it was not
     * queued.
     */
    @Test
    fun onTheFxThreadTheActionRunsAtOnce() {
        var ranAtOnce = false
        Platform.runLater {
            var ran = false
            runOnFxThread { ran = true }
            ranAtOnce = ran
        }
        WaitForAsyncUtils.waitForFxEvents()

        assertTrue(ranAtOnce)
    }

    /**
     * Use case: a notification from another thread, such as a global registry, is moved to the FX thread, where the
     * properties of the components may be touched.
     */
    @Test
    fun fromAnotherThreadTheActionRunsOnTheFxThread() {
        val done = CountDownLatch(1)
        var onFxThread = false

        runOnFxThread {
            onFxThread = Platform.isFxApplicationThread()
            done.countDown()
        }

        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertTrue(onFxThread)
    }
}
