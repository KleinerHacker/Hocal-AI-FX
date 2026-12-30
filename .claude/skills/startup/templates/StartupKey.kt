package org.pcsoft.app.hocal.app.startup

/** Names one value a step hands over, and says of which type it is. The producing step defines its key. */
class StartupKey<T : Any>(val name: String)
