package com.example.aulamobile

import android.app.Application
import com.example.aulamobile.firebase.AppDatabase

/**
 * Classe de aplicação global do CineLista.
 * Fornece a instância Singleton do banco de dados Room para todo o projeto.
 */
class CineListaApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: CineListaApplication
            private set
    }
}
