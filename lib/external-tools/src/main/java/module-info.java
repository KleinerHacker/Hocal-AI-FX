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

/**
 * The external software Hocal AI uses: what it is, where it lies and how it is downloaded and installed.
 */
module org.pcsoft.app.hocal.externaltools {
    requires kotlin.stdlib;
    // The downloads.
    requires java.net.http;

    exports org.pcsoft.app.hocal.externaltools;
}
