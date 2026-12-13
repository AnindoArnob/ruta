package com.omersusin.ruta.di

import android.content.Context
import androidx.room.Room
import com.omersusin.ruta.data.StepRepository
import com.omersusin.ruta.data.db.RutaDatabase

/** Manual dependency container; created once in [com.omersusin.ruta.RutaApp]. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: RutaDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            RutaDatabase::class.java,
            "ruta.db",
        ).build()
    }

    val stepRepository: StepRepository by lazy {
        StepRepository(database)
    }
}
