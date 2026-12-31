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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.binding.ObjectBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import javafx.event.EventHandler
import javafx.scene.image.Image
import org.pcsoft.app.hocal.app.ui.component.ImageEditEvent
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageEditRequest
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.PreviewScaler
import org.pcsoft.app.hocal.model.project.history.FilterSettings
import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * View model of [ImageFilterWindow]: the filter, the picture, the chosen settings and the preview made of them.
 */
class ImageFilterWindowViewModel : ViewModel {

    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /** Computes the preview and applies the filter; set by the window right after loading. */
    lateinit var runtime: FilterRuntime

    /** The filter of the window. */
    val filter: ObjectProperty<ImageFilter<*>?> = SimpleObjectProperty(this, "filter")

    /** The picture the filter is meant for. */
    val image: ObjectProperty<Image?> = SimpleObjectProperty(this, "image")

    /** Whether the picture must not be changed at the moment. */
    val editingLocked: BooleanProperty = SimpleBooleanProperty(this, "editingLocked", false)

    /** What happens with the request of "Apply". */
    val onApply: ObjectProperty<EventHandler<ImageEditEvent>?> = SimpleObjectProperty(this, "onApply")

    // The settings chosen in the controls of the filter; `null` without controls.
    private val settings: ObjectProperty<FilterSettings?> = SimpleObjectProperty(this, "settings")

    // The small copy of the picture, made once per picture and not once per setting.
    private val small: ObjectBinding<Image?> = Bindings.createObjectBinding(
        { image.get()?.takeUnless(Image::isError)?.let(PreviewScaler::scale) },
        image,
    )

    /** The small picture with the filter and the chosen settings; `null` without a picture or a filter. */
    val preview: ObjectBinding<Image?> = Bindings.createObjectBinding(
        {
            val picture = small.get()
            val chosen = filter.get()
            if (picture == null || chosen == null) null else previewOf(chosen, picture)
        },
        small,
        filter,
        settings,
    )

    /** Whether "Apply" has nothing to work with or must not work. */
    val applyDisabled: BooleanBinding = small.isNull.or(filter.isNull).or(editingLocked)

    /** The title of the window: the name of the filter and of the application. */
    val title: StringBinding by lazy {
        Bindings.createStringBinding(
            {
                filter.get()?.let {
                    MessageFormat.format(resources.getString("window.imageFilter.title"), resources.getString(it.textKey))
                }.orEmpty()
            },
            filter,
        )
    }

    /** Takes the settings from [values] from now on; `null` for a filter without settings. */
    fun follow(values: ObservableValue<out FilterSettings>?) {
        settings.unbind()
        if (values == null) settings.set(null) else settings.bind(values)
    }

    /**
     * Asks for the filter to be applied to the whole picture with the settings chosen now. It is called on the FX thread.
     *
     * @param name The name of the history entry, in the language of the user interface.
     */
    fun apply(name: String) {
        val chosen = checkNotNull(filter.get()) { "The window has no filter" }
        onApply.get()?.handle(ImageEditEvent(requestOf(chosen, name)))
    }

    // While the filter is exchanged, the controls of the old one are still followed; its settings are not taken then.
    private fun <S : FilterSettings> previewOf(chosen: ImageFilter<S>, picture: Image): Image =
        runtime.preview(chosen, picture, chosen.settingsOrDefault(settings.get()))

    private fun <S : FilterSettings> requestOf(chosen: ImageFilter<S>, name: String): ImageEditRequest =
        runtime.request(chosen, name, chosen.settingsOrDefault(settings.get()))
}
