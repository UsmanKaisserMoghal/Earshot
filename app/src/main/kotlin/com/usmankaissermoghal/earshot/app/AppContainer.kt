package com.usmankaissermoghal.earshot.app

import android.content.Context

/**
 * The manual dependency container (spec section 2: no Hilt, no Koin).
 *
 * It is built exactly once, in [EarshotApp.onCreate], and every component reaches it through
 * [container]. That makes "one database connection pool per process" (spec section 8) a property of
 * the structure rather than a convention: a second container would be a second pool, and nothing
 * but [EarshotApp] constructs one.
 *
 * Application.onCreate runs on every process start, including a cold start for the notification
 * listener, which is inside the 400 ms budget (hard rule 10). Anything added here must therefore be
 * `by lazy`, so a component the current entry point does not use costs nothing to start.
 */
class AppContainer(val applicationContext: Context)

val Context.container: AppContainer
    get() = (applicationContext as EarshotApp).container
