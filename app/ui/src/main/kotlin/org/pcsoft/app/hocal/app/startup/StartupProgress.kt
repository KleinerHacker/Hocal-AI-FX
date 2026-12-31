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

package org.pcsoft.app.hocal.app.startup

/**
 * What the start is doing at the moment.
 *
 * @property fraction how much of the running step is done, from 0 to 1; `null` as long as the step cannot tell
 * @property messageKey the key of the text in the message bundle that says what runs
 * @property arguments what the placeholders of the text stand for
 */
data class StartupProgress(
    val fraction: Double?,
    val messageKey: String,
    val arguments: List<Any> = emptyList(),
)
