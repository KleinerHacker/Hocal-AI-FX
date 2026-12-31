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

import org.junit.jupiter.api.extension.BeforeAllCallback
import org.junit.jupiter.api.extension.ExtensionContext
import org.pcsoft.app.hocal.thumbnail.ThumbnailGenerator
import java.util.concurrent.Executor

/**
 * Keeps the [ProjectManager] from creating thumbnails in the background, for every test class of this library: without a
 * toolkit nothing brings the results to the FX thread, so they would change the project beside the running test. It is
 * registered through `META-INF/services`.
 */
class NoThumbnailCreation : BeforeAllCallback {

    override fun beforeAll(context: ExtensionContext) {
        ProjectManager.thumbnails.generator = ThumbnailGenerator(Executor { })
    }

    /** What the extension replaces. */
    companion object {
        /** The generator of the application, for the test that needs the real thread; read before it is replaced. */
        val original: ThumbnailGenerator = ProjectManager.thumbnails.generator
    }
}
