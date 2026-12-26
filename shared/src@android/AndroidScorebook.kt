package com.hal2000pd.gamepoints

import android.app.Application
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AndroidScorebook(
    backHandler: @Composable (Boolean, () -> Unit) -> Unit,
) {
    val model: ScorebookViewModel = viewModel()
    val book = model.book
    val systemLocale = LocalConfiguration.current.locales[0] ?: Locale.ENGLISH
    val language = (book?.language ?: AppLanguage.System).resolve(systemLocale.toLanguageTag())
    val locale = when {
        language == AppLanguage.German && systemLocale.language == "de" -> systemLocale
        language == AppLanguage.English && systemLocale.language == "en" -> systemLocale
        language == AppLanguage.German -> Locale.GERMAN
        else -> Locale.ENGLISH
    }

    val nameComparator = remember(locale) {
        val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
        Comparator<String> { first, second -> collator.compare(first, second) }
    }
    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalNameComparator provides nameComparator,
    ) {
        if (book == null) {
            ScorebookLoading(model.busy, model::load)
        } else {
            val formatGameDate = remember(locale) {
                val day = DateFormat.getDateInstance(DateFormat.SHORT, locale)
                val time = DateFormat.getTimeInstance(DateFormat.SHORT, locale)
                val format: (Long) -> String = { timestamp ->
                    val date = Date(timestamp)
                    "${day.format(date)} · ${time.format(date)}"
                }
                format
            }
            App(book, model.busy, model.error, model::save, formatGameDate, backHandler)
        }
    }
}

internal class ScorebookViewModel(application: Application) : AndroidViewModel(application) {
    private val store = ScorebookStore(application.filesDir)
    var book by mutableStateOf<Scorebook?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<AppString?>(null)
        private set

    init {
        load()
    }

    fun load() {
        viewModelScope.launch { execute(AppString.LoadFailed, store::load) }
    }

    suspend fun save(change: (Scorebook) -> Scorebook): Boolean = viewModelScope.async {
        execute(AppString.SaveFailed) { store.update(change) }
    }.await()

    private suspend fun execute(message: AppString, operation: () -> Scorebook): Boolean {
        if (busy) return false
        busy = true
        error = null
        return try {
            book = withContext(Dispatchers.IO) { operation() }
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.e("RoundMate", message.name, failure)
            error = message
            false
        } finally {
            busy = false
        }
    }
}
