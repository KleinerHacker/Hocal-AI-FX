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

package org.pcsoft.app.hocal.fx.model.project

import javafx.beans.property.SimpleObjectProperty

/**
 * Base of the property model of a part of a project. The model wraps the part, it does not copy it.
 *
 * Every change of a field reports on the model. An [javafx.beans.InvalidationListener] receives it; a
 * [javafx.beans.value.ChangeListener] stays quiet, because the wrapped object itself is the same one.
 *
 * @param T type of the wrapped part.
 */
abstract class ProjectPartProperty<T : Any> internal constructor() : SimpleObjectProperty<T?>() {

    /**
     * Reads the wrapped object again after it was written past this model and reports once on this model.
     */
    open fun refresh() {
        fireValueChangedEvent()
    }
}
