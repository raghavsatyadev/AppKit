package io.github.raghavsatyadev.appkit.crypto

import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Secrets in this macOS user's login Keychain, one generic password each under [service] (the
 * app's id), through Apple's `security` tool. Another user or another Mac can't read them, and
 * they are never part of a backup.
 *
 * Values are written through `security -i` on standard input, so a secret never shows in the
 * process list, and stored as Base64, so no character needs quoting.
 */
class KeychainSecretStore(private val service: String, private val label: String = service) : SecretStore {
  private val log = Logger.getLogger("appkit.crypto")

  override val available = true

  override fun has(name: String): Boolean {
    val result = run(listOf("find-generic-password", "-s", service, "-a", SecretStore.checkName(name)))
    // A timeout or a locked keychain is not a missing item.
    return result == null || result.first != ITEM_NOT_FOUND
  }

  override fun get(name: String): String? {
    val result = run(listOf("find-generic-password", "-s", service, "-a", SecretStore.checkName(name), "-w"))
    if (result == null || result.first != 0) return null
    return runCatching { String(Base64.getDecoder().decode(result.second.trim()), Charsets.UTF_8) }.getOrNull()
  }

  override fun put(name: String, value: String) {
    val encoded = Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))
    val command =
      "add-generic-password -U -s \"$service\" -a \"${SecretStore.checkName(name)}\" " +
        "-l \"$label\" -w \"$encoded\"\n"
    val result = run(listOf("-i"), input = command)
    check(result != null && result.first == 0) { "The Keychain did not save the secret" }
  }

  override fun remove(name: String) {
    run(listOf("delete-generic-password", "-s", service, "-a", SecretStore.checkName(name)))
  }

  /** Exit code and standard output of `security` [args], or `null` when it did not run. */
  private fun run(args: List<String>, input: String? = null): Pair<Int, String>? =
    try {
      val process = ProcessBuilder(listOf(SECURITY) + args).redirectError(ProcessBuilder.Redirect.DISCARD).start()
      process.outputStream.use { out -> input?.let { out.write(it.toByteArray(Charsets.UTF_8)) } }
      var output = ""
      val reader =
        Thread(
            { output = runCatching { process.inputStream.bufferedReader().readText() }.getOrDefault("") },
            "keychain-read",
          )
          .apply {
            isDaemon = true
            start()
          }
      if (!process.waitFor(TIMEOUT_S, TimeUnit.SECONDS)) {
        process.destroyForcibly()
        reader.join(1_000)
        null
      } else {
        reader.join(1_000)
        process.exitValue() to output
      }
    } catch (e: Exception) {
      log.log(Level.WARNING, "security ${args.firstOrNull()} failed", e)
      null
    }

  private companion object {
    /** Exit code of `security` for errSecItemNotFound. */
    const val ITEM_NOT_FOUND = 44
    const val SECURITY = "/usr/bin/security"
    const val TIMEOUT_S = 15L
  }
}

/** The system secret store for this desktop. */
object SecretStores {
  /**
   * DPAPI files in [dir] on Windows, the login Keychain under [appId] on macOS, [NoSecretStore]
   * elsewhere.
   */
  fun forThisComputer(dir: java.nio.file.Path, appId: String, label: String = appId): SecretStore {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    return when {
      os.startsWith("windows") -> DpapiSecretStore(dir, entropy = appId)
      os.startsWith("mac") -> KeychainSecretStore(appId, label)
      else -> NoSecretStore
    }
  }
}
