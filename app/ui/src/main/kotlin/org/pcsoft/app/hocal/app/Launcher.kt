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

package org.pcsoft.app.hocal.app

import javafx.application.Application

/**
 * Entry point of the application.
 *
 * The main class must not extend [Application] itself: on the module path the Java FX launcher would then
 * look for the Java FX modules on its own and fail, so the start is handed over to [HocalApplication].
 */
fun main(args: Array<String>) {
    Application.launch(HocalApplication::class.java, *args)
}
