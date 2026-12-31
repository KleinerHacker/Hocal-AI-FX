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

import javafx.application.Application

/**
 * Entry point of the demo of the alert that asks what happens when the window is closed during an operation; start it with
 * `gradlew :app:hocal-ui:runDemoCloseBusyDialog`.
 *
 * The Java FX application itself is [CloseBusyDialogDemoApplication], because the launcher must not be a subclass of it
 * when the demo runs on the class path.
 */
fun main(args: Array<String>) {
    Application.launch(CloseBusyDialogDemoApplication::class.java, *args)
}
