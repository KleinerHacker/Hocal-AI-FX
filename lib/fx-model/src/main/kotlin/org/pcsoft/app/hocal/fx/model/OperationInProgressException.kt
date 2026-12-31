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

/**
 * Thrown by the [ProjectManager] when an operation is started that the running operations forbid. The user interface
 * keeps the entry of such an operation disabled, so this means a programming error and is the second line of defence;
 * nothing was started and nothing was changed. See the lock matrix of the `ui-async` skill.
 *
 * @param operation the operation that was refused, for instance `save`
 */
class OperationInProgressException(operation: String) :
    IllegalStateException("The operation '$operation' is not possible while another operation of the project runs")
