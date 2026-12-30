package io.github.raghavsatyadev.appkit.tinyasr

import io.github.raghavsatyadev.appkit.tinyasr.internal.FileTinyAsrModelStore
import java.io.File

/** Models in [directory], a folder of the app's own, for example in `%LOCALAPPDATA%\<app>-data`. */
class JvmTinyAsrModelStore(directory: File) :
  TinyAsrModelStore by FileTinyAsrModelStore(directory)
