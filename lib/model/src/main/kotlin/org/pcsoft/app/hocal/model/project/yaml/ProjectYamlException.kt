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

package org.pcsoft.app.hocal.model.project.yaml

/**
 * Reports a structural fault of `project.yaml`: a wrong type, a missing required field, a malformed
 * UUID or timestamp, an unknown field outside of `change`, or any other violation the YAML codec
 * detects while reading or writing it.
 *
 * @property position Line and column of the fault inside the document, or `null` if none could be determined.
 */
class ProjectYamlException(
    message: String,
    val position: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause)
