package io.github.raghavsatyadev.appkit.updater.android

import android.content.Context
import androidx.core.content.FileProvider
import java.io.File

/**
 * The updater's own FileProvider (authority `<applicationId>.appkit.updateprovider`), a subclass so
 * it never collides with an app's `androidx.core.content.FileProvider` declaration.
 */
class AppKitUpdateFileProvider : FileProvider() {
  companion object {
    fun authority(context: Context): String = "${context.packageName}.appkit.updateprovider"

    fun uriFor(context: Context, file: File) =
      getUriForFile(context, authority(context), file)
  }
}
