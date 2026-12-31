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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.module.ModuleDescriptor

/**
 * Checks the compiled module descriptor of `lib/fx-model`.
 */
class ModuleEncapsulationTest {

    private val descriptor: ModuleDescriptor =
        javaClass.classLoader.getResources("module-info.class").asSequence()
            .map { url -> url.openStream().use(ModuleDescriptor::read) }
            .first { it.name() == "org.pcsoft.app.hocal.fx.model" }

    /**
     * Use case: exactly the package of the project manager and the two packages of the models are exported, each
     * to everybody, so the internal package stays in the module.
     */
    @Test
    fun `only the manager and model packages are exported`() {
        assertEquals(
            setOf(
                "org.pcsoft.app.hocal.fx.model",
                "org.pcsoft.app.hocal.fx.model.project",
                "org.pcsoft.app.hocal.fx.model.project.history",
            ),
            descriptor.exports().map { it.source() }.toSet(),
        )
        assertTrue(descriptor.exports().all { it.targets().isEmpty() })
    }
}
