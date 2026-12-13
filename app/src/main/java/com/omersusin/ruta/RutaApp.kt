package com.omersusin.ruta

import android.app.Application
import com.omersusin.ruta.di.AppContainer

/**
 * Manual DI root (no Hilt, by project decision). Services and activities
 * reach repositories through `container`.
 */
class RutaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
