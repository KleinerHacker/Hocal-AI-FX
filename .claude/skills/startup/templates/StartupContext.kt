package org.pcsoft.app.hocal.app.startup

import java.nio.file.Path

/** What the steps of one start work with: the files they read and the results they hand to the first window. */
class StartupContext(val templateFile: Path) {
    /** The result of a step; written on the startup thread, read after `Startup.run` has reported the end. */
    lateinit var templateResult: String
}
