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

package org.pcsoft.app.hocal.app.startup

/**
 * Names one value that a [StartupStep] hands over through the [StartupContext], and says of which type it is. The step
 * that produces the value defines its key. Two keys are different even with the same name: a value is read with the very
 * key it was written with.
 *
 * @param T the type of the value
 * @property name what the value is, seen in the message of a missing value
 */
class StartupKey<T : Any>(val name: String) {
    override fun toString() = "StartupKey($name)"
}
