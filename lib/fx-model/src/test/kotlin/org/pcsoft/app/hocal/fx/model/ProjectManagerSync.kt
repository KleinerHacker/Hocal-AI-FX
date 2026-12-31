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

package org.pcsoft.app.hocal.fx.model

import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectFolderModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Helpers of the tests that run an asynchronous operation of the [ProjectManager] and wait for its end, so a test that is
 * not about the background work reads like the former synchronous call. The result is applied directly on the thread
 * that ended the work, because these tests run without a toolkit; a failure of the operation is thrown here, as the
 * synchronous call threw it, and a refused start is thrown at once.
 */
private fun <T> ProjectManager.runAndWait(start: ((Result<T>) -> Unit) -> Unit): T {
    val original = fxDispatcher
    fxDispatcher = { it() }
    try {
        val done = CountDownLatch(1)
        var outcome: Result<T>? = null
        start {
            outcome = it
            done.countDown()
        }
        check(done.await(30, TimeUnit.SECONDS)) { "The operation did not end in time" }
        return outcome!!.getOrThrow()
    } finally {
        fxDispatcher = original
    }
}

/** Loads [file] and waits until the loading has ended. */
internal fun ProjectManager.loadAndWait(file: Path, password: CharArray? = null) {
    runAndWait<Unit> { load(file, password, it) }
}

/** Saves to the held file and waits until the saving has ended. */
internal fun ProjectManager.saveAndWait() {
    runAndWait<Unit> { save(it) }
}

/** Saves to [file] and waits until the saving has ended. */
internal fun ProjectManager.saveAndWait(file: Path, password: CharArray? = null) {
    runAndWait<Unit> { save(file, password, it) }
}

/** Imports [files] into [target] and waits until the import has ended. */
internal fun ProjectManager.importAndWait(target: ProjectContainerModel, files: List<Path>): ImportResult =
    runAndWait { import(target, files, it) }

/** Exports [items] and waits until the export has ended. */
internal fun ProjectManager.exportAndWait(items: List<ExportItem>): List<ExportFailure> =
    runAndWait { export(items, it) }

/** Moves [folder] into [target] and waits until the move has ended. */
internal fun ProjectManager.moveFolderAndWait(
    folder: ProjectFolderModel,
    target: ProjectContainerModel,
    conflict: FolderConflict? = null,
): ProjectFolderModel = runAndWait { moveFolder(folder, target, conflict, it) }

/** Moves [media] into [target] and waits until the move has ended. */
internal fun ProjectManager.moveMediaAndWait(
    media: List<ProjectMediaModel>,
    target: ProjectContainerModel,
    conflict: MediaConflict? = null,
): List<ProjectMediaModel> = runAndWait { moveMedia(media, target, conflict, it) }

/** Pastes the copied media into [target] and waits until the pasting has ended. */
internal fun ProjectManager.pasteMediaAndWait(
    target: ProjectContainerModel,
    conflict: MediaConflict? = null,
): List<ProjectMediaModel> = runAndWait { pasteMedia(target, conflict, it) }
