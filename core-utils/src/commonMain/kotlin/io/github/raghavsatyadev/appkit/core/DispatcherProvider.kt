package io.github.raghavsatyadev.appkit.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/** Coroutine dispatchers behind an interface, so tests and previews can swap them. */
interface DispatcherProvider {
  /** UI thread. On desktop it needs `kotlinx-coroutines-swing` on the classpath. */
  val main: CoroutineDispatcher
  val io: CoroutineDispatcher
  val default: CoroutineDispatcher
  val unconfined: CoroutineDispatcher
}

/** The real [Dispatchers]. [main] is looked up lazily, so code without a UI never touches it. */
object DefaultDispatcherProvider : DispatcherProvider {
  override val main: CoroutineDispatcher
    get() = Dispatchers.Main

  override val io: CoroutineDispatcher
    get() = Dispatchers.IO

  override val default: CoroutineDispatcher
    get() = Dispatchers.Default

  override val unconfined: CoroutineDispatcher
    get() = Dispatchers.Unconfined
}

/** Every dispatcher is [dispatcher]; pass a test dispatcher in tests and previews. */
class SingleDispatcherProvider(dispatcher: CoroutineDispatcher) : DispatcherProvider {
  override val main = dispatcher
  override val io = dispatcher
  override val default = dispatcher
  override val unconfined = dispatcher
}
