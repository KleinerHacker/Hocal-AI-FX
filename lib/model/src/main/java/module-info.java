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

module org.pcsoft.app.hocal.model {
    requires kotlin.stdlib;
    requires tools.jackson.databind;
    requires tools.jackson.dataformat.yaml;

    exports org.pcsoft.app.hocal.model.project;
    exports org.pcsoft.app.hocal.model.project.yaml;

    opens org.pcsoft.app.hocal.model.project to tools.jackson.databind;
    opens org.pcsoft.app.hocal.model.project.yaml to tools.jackson.databind;
}
