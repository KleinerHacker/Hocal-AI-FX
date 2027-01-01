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

package org.pcsoft.app.hocal.video

/**
 * FFmpeg cannot do what it was asked for: it cannot be started, or it ends with an error, for a file it cannot read
 * for instance, or what it delivers cannot be used.
 *
 * @property processOutput the errors the process has written; empty if it wrote none
 */
class VideoToolException(message: String, val processOutput: String, cause: Throwable? = null) :
    RuntimeException(if (processOutput.isEmpty()) message else "$message\n$processOutput", cause)
