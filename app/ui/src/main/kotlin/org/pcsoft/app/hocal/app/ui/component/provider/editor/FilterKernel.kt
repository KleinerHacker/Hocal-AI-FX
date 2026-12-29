/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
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

/**
 * The GPU version of an [ImageFilter]: an OpenCL C program and the name of its kernel function.
 *
 * The function takes `__global const float* input`, `__global float* output`, `const int width`, `const int height` and
 * then one `const float` per value of [parameters]. It runs once per pixel, with `get_global_id(0)` as the column and
 * `get_global_id(1)` as the row.
 *
 * @property name The name of the kernel function.
 * @property source The program.
 * @property parameters The arguments of the function that follow from the settings, in their order.
 */
class FilterKernel(
    val name: String,
    val source: String,
    val parameters: (settings: Map<String, String>) -> FloatArray = { floatArrayOf() },
)
