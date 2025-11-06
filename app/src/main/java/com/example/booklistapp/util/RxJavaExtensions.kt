package com.example.booklistapp.util

import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow

/**
 * Extension functions to convert RxJava reactive types to Kotlin Flow.
 * 
 * This allows seamless integration between RxJava reactive streams and
 * Jetpack Compose which uses Flow for reactive UI updates.
 */

/**
 * Converts RxJava Flowable to Kotlin Flow.
 * 
 * @return Flow that emits values from the Flowable
 */
fun <T : Any> Flowable<T>.toFlow(): Flow<T> = callbackFlow {
    val disposable = subscribe(
        { value -> trySend(value) },
        { error -> close(error) },
        { close() }
    )
    awaitClose { disposable.dispose() }
}

/**
 * Converts RxJava Single to Kotlin Flow.
 * 
 * @return Flow that emits a single value and completes
 */
fun <T : Any> Single<T>.toFlow(): Flow<T> = callbackFlow {
    val disposable = subscribe(
        { value ->
            trySend(value)
            close()
        },
        { error -> close(error) }
    )
    awaitClose { disposable.dispose() }
}

/**
 * Converts RxJava Maybe to Kotlin Flow.
 * 
 * @return Flow that emits a value if present, or completes empty
 */
fun <T : Any> Maybe<T>.toFlow(): Flow<T> = callbackFlow {
    val disposable = subscribe(
        { value ->
            trySend(value)
            close()
        },
        { error -> close(error) },
        { close() }
    )
    awaitClose { disposable.dispose() }
}

/**
 * Converts RxJava Completable to Kotlin Flow.
 * 
 * @return Flow that emits Unit on completion
 */
fun Completable.toFlow(): Flow<Unit> = callbackFlow {
    val disposable = subscribe(
        { close() },
        { error -> close(error) }
    )
    awaitClose { disposable.dispose() }
}

/**
 * Converts RxJava Single to Flow, emitting the value or default if error.
 */
fun <T : Any> Single<T>.toFlow(defaultValue: T): Flow<T> = callbackFlow {
    val disposable = subscribe(
        { value ->
            trySend(value)
            close()
        },
        { error ->
            trySend(defaultValue)
            close(error)
        }
    )
    awaitClose { disposable.dispose() }
}

