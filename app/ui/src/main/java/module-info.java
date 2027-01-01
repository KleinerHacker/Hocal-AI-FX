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
 * The Java FX user interface of Hocal AI.
 */
module org.pcsoft.app.hocal.ui {
    requires kotlin.stdlib;
    requires javafx.controls;
    requires javafx.fxml;
    // MVVM FX names itself in the manifest of its JAR; jlink merges it with typetools into one module.
    requires de.saxsys.mvvmfx;
    requires org.controlsfx.controls;
    // PaneliumFX: the window frame (ChromePane) and the ribbon (FXMenuPane) of the main window.
    requires org.pcsoft.framework.panelium.fx;
    requires org.slf4j;
    // The image filters run on the GPU.
    requires org.pcsoft.app.hocal.gpu;
    // The downloaded software and everything done with videos.
    requires org.pcsoft.app.hocal.externaltools;
    requires org.pcsoft.app.hocal.video;
    // The clock of the application.
    requires org.pcsoft.app.hocal.resources;
    // ImageIO reads the image types of the media previews.
    requires java.desktop;
    requires org.pcsoft.app.hocal.fx.model;
    // The asynchronous actions: the edits of the images are tasks of their own.
    requires org.pcsoft.app.hocal.async;
    // The YAML files of the application data.
    requires tools.jackson.databind;
    requires tools.jackson.dataformat.yaml;
    requires com.fasterxml.jackson.annotation;

    // The Java FX launcher creates the application class by reflection.
    opens org.pcsoft.app.hocal.app to javafx.graphics;

    // Jackson creates and fills the data classes of the YAML files and reads the getters of those it writes.
    opens org.pcsoft.app.hocal.app.data to tools.jackson.databind;

    // The FXML loader creates the icon node of the helper package.
    opens org.pcsoft.app.hocal.app.ui to javafx.fxml;

    // The FXML loader reaches the @FXML fields of the views, MVVM FX the @InjectViewModel fields.
    // Every package that holds a view or a view model is opened to both.
    opens org.pcsoft.app.hocal.app.ui.window to javafx.fxml, de.saxsys.mvvmfx;
    opens org.pcsoft.app.hocal.app.ui.component to javafx.fxml, de.saxsys.mvvmfx;
    opens org.pcsoft.app.hocal.app.ui.dialog to javafx.fxml, de.saxsys.mvvmfx;
}
