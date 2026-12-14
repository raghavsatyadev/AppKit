package io.github.raghavsatyadev.appkit.desktop.window

import java.util.logging.Level
import java.util.logging.Logger

/** A tiny java.util.logging wrapper, so the desktop modules need no logging library. */
class DesktopLog(name: String) {
  private val logger: Logger = Logger.getLogger(name)

  constructor(owner: Class<*>) : this(owner.name)

  fun info(message: String) = logger.info(message)

  fun warn(message: String, error: Throwable? = null) =
    if (error == null) logger.warning(message) else logger.log(Level.WARNING, message, error)
}
