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

package org.pcsoft.app.hocal.app.ui

import javafx.application.Platform
import org.pcsoft.app.hocal.fx.model.ImportResult
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/**
 * Helper of the tests that need a result of the background operations of the [ProjectManager] before they go on: it
 * starts the operation on the FX thread and waits until its result has arrived. It works from the test thread and from
 * the FX thread itself, for instance in a `@Start` method, where it runs a nested event loop so the result can arrive.
 */
object ProjectManagerSupport {

    // Starts the operation on the FX thread and returns its result, thrown if it failed.
    private fun <T> run(start: ((Result<T>) -> Unit) -> Unit): T {
        if (Platform.isFxApplicationThread()) {
            val key = Any()
            var outcome: Result<T>? = null
            start {
                outcome = it
                Platform.exitNestedEventLoop(key, null)
            }
            if (outcome == null) Platform.enterNestedEventLoop(key)
            return outcome!!.getOrThrow()
        }
        val done = CompletableFuture<Result<T>>()
        Platform.runLater { start { done.complete(it) } }
        val result = done.get(30, TimeUnit.SECONDS).getOrThrow()
        WaitForAsyncUtils.waitForFxEvents()
        return result
    }

    /** Loads [file] and waits until the project is replaced. */
    fun load(file: Path, password: CharArray? = null) {
        run<Unit> { ProjectManager.load(file, password, it) }
    }

    /** Saves the project to [file] and waits until it is written. */
    fun save(file: Path, password: CharArray? = null) {
        run<Unit> { ProjectManager.save(file, password, it) }
    }

    /** Imports [files] into [target] and waits until the media are in the project. */
    fun import(target: ProjectContainerModel, files: List<Path>): ImportResult =
        run { ProjectManager.import(target, files, it) }
}
