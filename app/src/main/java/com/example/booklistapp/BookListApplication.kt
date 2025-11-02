package com.example.booklistapp

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import io.reactivex.rxjava3.exceptions.UndeliverableException
import io.reactivex.rxjava3.plugins.RxJavaPlugins
import java.io.IOException
import java.net.SocketException

@HiltAndroidApp
class BookListApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // Set up RxJava error handler to prevent crashes from undeliverable exceptions
        RxJavaPlugins.setErrorHandler { throwable ->
            val actualThrowable = if (throwable is UndeliverableException) {
                throwable.cause ?: throwable
            } else {
                throwable
            }
            
            when (actualThrowable) {
                is IOException, is SocketException, is InterruptedException -> {
                    // Network or thread interruption errors - expected in async operations
                    Log.d("RxJava", "Ignoring network/thread interruption error", actualThrowable)
                }
                is IllegalStateException -> {
                    // Likely a bug in the application
                    Log.e("RxJava", "IllegalStateException in RxJava stream", actualThrowable)
                    Thread.currentThread().uncaughtExceptionHandler?.uncaughtException(
                        Thread.currentThread(),
                        actualThrowable
                    )
                }
                is NullPointerException -> {
                    // Likely a bug in the application
                    Log.e("RxJava", "NullPointerException in RxJava stream", actualThrowable)
                    Thread.currentThread().uncaughtExceptionHandler?.uncaughtException(
                        Thread.currentThread(),
                        actualThrowable
                    )
                }
                else -> {
                    // Log unexpected errors
                    Log.e("RxJava", "Undeliverable RxJava error", actualThrowable)
                }
            }
        }
    }
}

