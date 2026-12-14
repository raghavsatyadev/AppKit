package io.github.raghavsatyadev.appkit.core

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** A value being loaded: [Loading], then [Success] or [Error]. */
sealed interface Resource<out T> {
  /** Loading; [previous] is the last value shown, if any (for refreshes). */
  data class Loading<out T>(val previous: T? = null) : Resource<T>

  data class Success<out T>(val data: T) : Resource<T>

  /** Failed; [message] is for the user, [cause] for logs. */
  data class Error<out T>(val message: String?, val cause: Throwable? = null, val previous: T? = null) :
    Resource<T>

  companion object {
    fun <T> loading(previous: T? = null): Resource<T> = Loading(previous)

    fun <T> success(data: T): Resource<T> = Success(data)

    fun <T> error(cause: Throwable, previous: T? = null): Resource<T> = Error(cause.message, cause, previous)
  }
}

val Resource<*>.isLoading: Boolean
  get() = this is Resource.Loading

/** The loaded value, or the previous one while loading or after an error. */
fun <T> Resource<T>.dataOrNull(): T? =
  when (this) {
    is Resource.Success -> data
    is Resource.Loading -> previous
    is Resource.Error -> previous
  }

inline fun <T, R> Resource<T>.map(transform: (T) -> R): Resource<R> =
  when (this) {
    is Resource.Success -> Resource.Success(transform(data))
    is Resource.Loading -> Resource.Loading(previous?.let(transform))
    is Resource.Error -> Resource.Error(message, cause, previous?.let(transform))
  }

inline fun <T> Resource<T>.onSuccess(action: (T) -> Unit): Resource<T> = also {
  if (it is Resource.Success) action(it.data)
}

inline fun <T> Resource<T>.onError(action: (String?, Throwable?) -> Unit): Resource<T> = also {
  if (it is Resource.Error) action(it.message, it.cause)
}

/** Runs [block]: [Resource.Success] with its value, or [Resource.Error]; cancellation passes through. */
suspend fun <T> resourceOf(block: suspend () -> T): Resource<T> =
  try {
    Resource.Success(block())
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    Resource.error(e)
  }

/** One-shot [block] as `Loading` then `Success` / `Error`. */
fun <T> resourceFlow(block: suspend () -> T): Flow<Resource<T>> = flow {
  emit(Resource.Loading())
  emit(resourceOf(block))
}

/** Wraps a data flow: `Loading` first, each value as `Success`, a failure as `Error`. */
fun <T> Flow<T>.asResource(): Flow<Resource<T>> =
  map<T, Resource<T>> { Resource.Success(it) }
    .onStart { emit(Resource.Loading()) }
    .catch { if (it is Exception) emit(Resource.error(it)) else throw it }
