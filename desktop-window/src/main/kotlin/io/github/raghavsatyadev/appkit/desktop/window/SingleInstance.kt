package io.github.raghavsatyadev.appkit.desktop.window

import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.StandardOpenOption
import kotlin.concurrent.thread

/**
 * Keeps an app to one running copy. The first copy holds a file lock in [dir] and listens on a
 * loopback port; a later launch finds the lock taken and coordinates with it:
 * - GUI launch when a GUI copy runs: forwards its arguments (deep links, files), asks it to raise
 *   its window, and exits ([acquire] returns `false`).
 * - GUI launch when a headless copy runs (an MCP server, a background service): asks it to hand
 *   off, waits for the lock, and becomes the owner.
 * - Headless launch when any copy runs: exits cleanly without disturbing it.
 * - [claim]: takes over from any running copy (after an update, say), which runs its `onHandoff`.
 *
 * @param dir the app's own folder, e.g. `~/.androidworld`.
 */
class SingleInstance(private val dir: File) {
  private val lockFile = File(dir, "instance.lock")
  private val portFile = File(dir, "instance.port")

  // Held for the life of the process; a dropped reference could let the lock be collected.
  private var channel: FileChannel? = null
  private var lock: FileLock? = null
  private var server: ServerSocket? = null

  /**
   * Returns `true` when this is the owning copy, or `false` when an existing copy remains owner (it
   * got [args] through its `onShow`). A [headless] owner runs [onHandoff] when a GUI launch asks
   * it to step aside, and must then exit or call [release].
   */
  fun acquire(
    args: List<String> = emptyList(),
    headless: Boolean = false,
    onShow: (args: List<String>) -> Unit = {},
    onHandoff: () -> Unit = {},
  ): Boolean {
    dir.mkdirs()
    repeat(2) { attempt ->
      if (tryLock()) {
        listen(headless, onShow, onHandoff)
        return true
      }
      if (headless) return false
      val reply = askRunningCopy(encode(SHOW, args))
      if (reply == REPLY_HANDING_OFF && attempt == 0) {
        if (waitForLockRelease()) return@repeat
      }
      // No answer: a stale lock holder that is not listening; run anyway.
      return reply == null
    }
    return false
  }

  /**
   * Becomes the owner even when another copy runs: asks it to hand off and waits up to
   * [timeoutMs] for its lock. `false` when it did not let go.
   */
  fun claim(
    timeoutMs: Long = 5_000,
    onShow: (args: List<String>) -> Unit = {},
    onHandoff: () -> Unit = {},
  ): Boolean {
    dir.mkdirs()
    if (!tryLock()) {
      askRunningCopy(HANDOFF)
      if (!waitForLockRelease(timeoutMs) || !tryLock()) return false
    }
    listen(headless = false, onShow, onHandoff)
    return true
  }

  fun release() {
    runCatching { server?.close() }
    runCatching { lock?.release() }
    runCatching { channel?.close() }
    server = null
    lock = null
    channel = null
  }

  private fun tryLock(): Boolean {
    val opened =
      FileChannel.open(lockFile.toPath(), StandardOpenOption.CREATE, StandardOpenOption.WRITE)
    val held = runCatching { opened.tryLock() }.getOrNull()
    if (held == null) {
      opened.close()
      return false
    }
    channel = opened
    lock = held
    return true
  }

  private fun listen(
    headless: Boolean,
    onShow: (List<String>) -> Unit,
    onHandoff: () -> Unit,
  ) {
    val bound =
      runCatching { ServerSocket(0, 10, InetAddress.getLoopbackAddress()) }.getOrNull() ?: return
    server = bound
    portFile.writeText(bound.localPort.toString())
    thread(isDaemon = true, name = "single-instance") {
      while (!bound.isClosed) {
        val client = runCatching { bound.accept() }.getOrNull() ?: break
        client.use {
          it.soTimeout = 2_000
          val line =
            runCatching { it.getInputStream().bufferedReader().readLine() }.getOrNull()
              ?: return@use
          val command = line.substringBefore(' ')
          val handOff = command == HANDOFF || (command == SHOW && headless)
          if (command != SHOW && command != HANDOFF) return@use
          val reply = if (handOff) REPLY_HANDING_OFF else REPLY_SHOWN
          runCatching {
            it.getOutputStream().write("$reply\n".toByteArray())
            it.getOutputStream().flush()
          }
          if (handOff) {
            onHandoff()
            return@thread
          }
          runCatching { onShow(decodeArgs(line)) }
            .onFailure { DesktopLog("appkit.single-instance").warn("Could not handle message", it) }
        }
      }
    }
  }

  private fun askRunningCopy(message: String): String? {
    repeat(30) {
      val port = runCatching { portFile.readText().trim().toInt() }.getOrNull()
      if (port != null) {
        val reply =
          runCatching {
              Socket(InetAddress.getLoopbackAddress(), port).use { socket ->
                socket.soTimeout = 2_000
                socket.getOutputStream().write("$message\n".toByteArray())
                socket.getOutputStream().flush()
                socket.getInputStream().bufferedReader().readLine() ?: REPLY_SHOWN
              }
            }
            .getOrNull()
        if (reply != null) return reply
      }
      Thread.sleep(100)
    }
    return null
  }

  private fun waitForLockRelease(timeoutMs: Long = 3_000): Boolean {
    val end = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < end) {
      val probe =
        runCatching {
            FileChannel.open(lockFile.toPath(), StandardOpenOption.CREATE, StandardOpenOption.WRITE)
          }
          .getOrNull() ?: return false
      val free =
        runCatching { probe.tryLock()?.also { it.release() } != null }.getOrDefault(false)
      runCatching { probe.close() }
      if (free) return true
      Thread.sleep(100)
    }
    return false
  }

  private companion object {
    const val SHOW = "show"
    const val HANDOFF = "handoff"
    const val REPLY_SHOWN = "shown"
    const val REPLY_HANDING_OFF = "handing_off"

    /** `show arg1 arg2`, each argument URL-encoded so spaces and newlines survive. */
    fun encode(command: String, args: List<String>): String =
      (listOf(command) + args.map { URLEncoder.encode(it, Charsets.UTF_8) }).joinToString(" ")

    fun decodeArgs(line: String): List<String> =
      line.split(' ').drop(1).filter { it.isNotEmpty() }.map { URLDecoder.decode(it, Charsets.UTF_8) }
  }
}
