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

package org.pcsoft.app.hocal.app.data

import com.fasterxml.jackson.annotation.JsonValue

/**
 * When the preview of a video moves; at rest it shows its first picture.
 *
 * @property key the name of the value in `settings.yaml`
 */
enum class VideoPreviewMode(@get:JsonValue val key: String) {
    /** It never moves. */
    NEVER("never"),

    /** It moves while the mouse is over its tile or row. */
    HOVER("hover"),

    /** It moves as long as it can be seen. */
    ALWAYS("always"),
}
