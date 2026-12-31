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

package org.pcsoft.app.hocal.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.module.ModuleDescriptor

/**
 * Checks the compiled module descriptor of `lib/model`, which protects the operations on the project.
 */
class ModuleEncapsulationTest {

    private val descriptor: ModuleDescriptor =
        javaClass.classLoader.getResources("module-info.class").asSequence()
            .map { url -> url.openStream().use(ModuleDescriptor::read) }
            .first { it.name() == "org.pcsoft.app.hocal.model" }

    private fun export(name: String) = descriptor.exports().single { it.source() == name }

    /**
     * Use case: the plain objects and errors of the storage are public.
     */
    @Test
    fun `storage is exported to everybody`() {
        assertTrue(export("org.pcsoft.app.hocal.model.storage").targets().isEmpty())
    }

    /**
     * Use case: the storage operations are reachable for the property model library only.
     */
    @Test
    fun `storage internals are exported to the property models only`() {
        assertEquals(
            setOf("org.pcsoft.app.hocal.fx.model"),
            export("org.pcsoft.app.hocal.model.storage.internal").targets(),
        )
    }

    /**
     * Use case: the folder operations of the project are reachable for the property model library only.
     */
    @Test
    fun `project internals are exported to the property models only`() {
        assertEquals(
            setOf("org.pcsoft.app.hocal.fx.model"),
            export("org.pcsoft.app.hocal.model.project.internal").targets(),
        )
    }
}
