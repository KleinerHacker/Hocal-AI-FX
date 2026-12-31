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

package org.pcsoft.app.hocal.app.ui.component.provider.editor

import javafx.scene.image.Image
import org.pcsoft.app.hocal.async.AsyncScheduler
import org.pcsoft.app.hocal.async.TaskPriority
import org.pcsoft.app.hocal.async.asyncTask
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Computes this request from [input], with its steps in a scheduler of its own as the application runs them, and waits
 * for the edit; a failure of a step is thrown.
 */
fun ImageEditRequest.compute(input: Image): ImageEdit {
    var edit: ImageEdit? = null
    var failure: Throwable? = null
    val done = CountDownLatch(1)
    AsyncScheduler { it() }.submit(
        asyncTask(kind, TaskPriority.LOW) {
            addTo(this, { input }) { edit = it }
            asyncDone {
                failure = it
                done.countDown()
            }
        },
    )
    check(done.await(30, TimeUnit.SECONDS)) { "The edit was not computed in time" }
    failure?.let { throw it }
    return checkNotNull(edit)
}
