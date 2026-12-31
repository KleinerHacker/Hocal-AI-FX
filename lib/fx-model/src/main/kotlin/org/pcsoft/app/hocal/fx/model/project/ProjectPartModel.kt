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

package org.pcsoft.app.hocal.fx.model.project

import javafx.beans.InvalidationListener
import javafx.beans.Observable
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Base of the model of a part of a project: the fixed wrapper of exactly one plain object. The model wraps the
 * part, it does not copy it, and it is never exchanged - another object gets another model.
 *
 * It is an [Observable], not an observable value, because it has no value to change. Every change of a field
 * anywhere below reports on the model to every [InvalidationListener]; a change listener does not exist for it.
 *
 * @param T type of the wrapped part.
 * @property pojo the wrapped object, for the module only.
 */
abstract class ProjectPartModel<T : Any> internal constructor(internal val pojo: T) : Observable {

    private val listeners = CopyOnWriteArrayList<InvalidationListener>()

    override fun addListener(listener: InvalidationListener) {
        listeners.add(listener)
    }

    override fun removeListener(listener: InvalidationListener) {
        listeners.remove(listener)
    }

    /** Reports a change on this model to its listeners. */
    protected fun fireChanged() {
        listeners.forEach { it.invalidated(this) }
    }

    /**
     * Reads the wrapped object again after it was written past this model and reports once on this model.
     */
    open fun refresh() {
        fireChanged()
    }
}
