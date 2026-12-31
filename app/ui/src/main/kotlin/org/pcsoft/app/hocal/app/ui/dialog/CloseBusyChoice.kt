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

package org.pcsoft.app.hocal.app.ui.dialog

/**
 * What the user chooses when the main window is closed while a save, an import or an export runs.
 */
enum class CloseBusyChoice {
    /** Wait for the operation to end, then exit; the window is blocked meanwhile. */
    WAIT,

    /** Abort the operations and exit now; a project file that is just being replaced is completed in the background. */
    EXIT_NOW,

    /** Do nothing; the window stays open and the operations run on. */
    CANCEL,
}
