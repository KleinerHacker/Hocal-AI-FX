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

/** One way to run a filter, on the processor or on the GPU. */
internal fun interface FilterExecutor {
    /** The result of [filter] for the pixels [input], laid out as [ImageFilter] describes them. */
    fun run(filter: ImageFilter, input: FloatArray, width: Int, height: Int, settings: Map<String, String>): FloatArray
}
