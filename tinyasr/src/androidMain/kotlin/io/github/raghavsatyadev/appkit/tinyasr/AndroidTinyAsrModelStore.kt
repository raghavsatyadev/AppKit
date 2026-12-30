package io.github.raghavsatyadev.appkit.tinyasr

import android.content.Context
import io.github.raghavsatyadev.appkit.tinyasr.internal.FileTinyAsrModelStore
import java.io.File

/** Models in the app's private storage, left out of cloud backups. */
class AndroidTinyAsrModelStore(context: Context) :
  TinyAsrModelStore by FileTinyAsrModelStore(File(context.noBackupFilesDir, "tinyasr"))
