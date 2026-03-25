package io.github.booxkomga.app

import android.content.Context
import android.content.res.Configuration
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.booxkomga.core.data.KomgaRepository
import io.github.booxkomga.core.data.SessionStore
import io.github.booxkomga.core.data.AppLanguage
import java.util.Locale

class AppViewModelFactory(context: Context) : ViewModelProvider.Factory {
    private val appContext = context.applicationContext

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val sessionStore = SessionStore(appContext)
        val repository = KomgaRepository()
        return AppViewModel(
            sessionStore = sessionStore,
            repository = repository,
            localizedStringProvider = { resId, language ->
                localizedString(
                    context = appContext,
                    resId = resId,
                    language = language
                )
            }
        ) as T
    }

    private fun localizedString(
        context: Context,
        resId: Int,
        language: AppLanguage
    ): String {
        val locale = Locale.forLanguageTag(language.tag)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration).resources.getString(resId)
    }
}
