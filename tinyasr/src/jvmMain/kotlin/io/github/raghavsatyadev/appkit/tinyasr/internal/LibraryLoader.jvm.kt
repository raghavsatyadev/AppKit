package io.github.raghavsatyadev.appkit.tinyasr.internal

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.MessageDigest

private const val LIBRARY = "tinyasr_jni.dll"

internal val isWindowsX64: Boolean =
  System.getProperty("os.name").orEmpty().startsWith("Windows") &&
    System.getProperty("os.arch") in setOf("amd64", "x86_64")

/**
 * Extracts the DLL to `%LOCALAPPDATA%\AppKit\tinyasr\<hash>` (or the temp folder) and loads it. The
 * folder is named after the DLL's content, so apps with different versions don't replace each
 * other's file and an outdated one is never loaded.
 */
internal actual fun loadTinyAsrLibrary() {
  if (!isWindowsX64) throw UnsatisfiedLinkError("TinyASR needs Windows x64")
  val bytes =
    TinyAsrNative::class.java.getResourceAsStream("/native/win-x64/$LIBRARY")?.use {
      it.readBytes()
    } ?: throw UnsatisfiedLinkError("$LIBRARY is missing from the app")
  val roots = listOfNotNull(System.getenv("LOCALAPPDATA"), System.getProperty("java.io.tmpdir"))
  var failure: IOException? = null
  for (root in roots) {
    try {
      System.load(extract(bytes, File(root, "AppKit/tinyasr/${sha256(bytes)}")).absolutePath)
      return
    } catch (e: IOException) {
      failure = e
    }
  }
  throw UnsatisfiedLinkError("Could not extract $LIBRARY: ${failure?.message}")
}

private fun extract(bytes: ByteArray, directory: File): File {
  val library = File(directory, LIBRARY)
  if (library.hasContent(bytes)) return library
  Files.createDirectories(directory.toPath())
  val part = Files.createTempFile(directory.toPath(), "tinyasr", ".part")
  try {
    Files.write(part, bytes)
    Files.move(part, library.toPath(), REPLACE_EXISTING)
  } catch (e: IOException) {
    // Another app may have extracted and locked the same file in the meantime.
    if (!library.hasContent(bytes)) throw e
  } finally {
    Files.deleteIfExists(part)
  }
  return library
}

private fun File.hasContent(bytes: ByteArray) =
  length() == bytes.size.toLong() && readBytes().contentEquals(bytes)

private fun sha256(bytes: ByteArray): String =
  MessageDigest.getInstance("SHA-256").digest(bytes).take(8).joinToString("") { "%02x".format(it) }
