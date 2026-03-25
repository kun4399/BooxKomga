package com.gaoyukun.booxkomga.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.gaoyukun.booxkomga.data.KomgaRepository
import com.gaoyukun.booxkomga.data.SessionStore

class AppViewModelFactory(context: Context) : ViewModelProvider.Factory {
    private val appContext = context.applicationContext

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val sessionStore = SessionStore(appContext)
        val repository = KomgaRepository()
        return AppViewModel(
            context = appContext,
            sessionStore = sessionStore,
            repository = repository
        ) as T
    }
}
