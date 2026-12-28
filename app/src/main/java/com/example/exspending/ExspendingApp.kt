package com.example.exspending

import android.app.Application
import com.example.exspending.data.ExspendingDatabase
import com.example.exspending.data.ExspendingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ExspendingApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var repository: ExspendingRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ExspendingRepository(ExspendingDatabase.getInstance(this))
        appScope.launch {
            repository.ensureSeeded()
        }
    }
}
