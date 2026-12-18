package org.pcsoft.app.hocal.app.startup

/**
 * Orders [StartupStep]s against each other; lower runs earlier. A step without this annotation
 * runs at [DEFAULT].
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class StartupOrder(val value: Int) {
    companion object {
        const val DEFAULT = 0
    }
}
