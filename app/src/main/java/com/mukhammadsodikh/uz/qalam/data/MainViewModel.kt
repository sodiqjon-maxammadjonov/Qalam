package com.mukhammadsodikh.uz.qalam.data

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val prefs = app.getSharedPreferences("qalam_prefs", Context.MODE_PRIVATE)
    private val saveLock = Mutex()

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val (n, e) = store.load()
            _notes.value = n
            _expenses.value = e
        }
    }

    private fun readSettings(): Settings {
        val sysLang = when (Locale.getDefault().language) {
            "ru" -> "ru"
            "en" -> "en"
            else -> "uz"
        }
        return Settings(
            lang = prefs.getString("lang", sysLang) ?: sysLang,
            theme = prefs.getInt("theme", 0),
            dynamic = prefs.getBoolean("dynamic", false),
            accent = prefs.getInt("accent", 0),
            haptics = prefs.getBoolean("haptics", true),
            currency = prefs.getString("currency", "USD") ?: "USD",
            recents = (prefs.getString("recents", "") ?: "").split(",").filter { it.isNotBlank() },
            budgets = (prefs.getString("budgets", "") ?: "").split(";").mapNotNull { part ->
                val kv = part.split(":")
                val v = kv.getOrNull(1)?.toDoubleOrNull()
                if (kv.size == 2 && v != null) kv[0] to v else null
            }.toMap()
        )
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        _settings.update(transform)
        val s = _settings.value
        prefs.edit()
            .putString("lang", s.lang).putInt("theme", s.theme).putBoolean("dynamic", s.dynamic)
            .putInt("accent", s.accent).putBoolean("haptics", s.haptics)
            .putString("currency", s.currency).putString("recents", s.recents.joinToString(","))
            .putString("budgets", s.budgets.entries.joinToString(";") { it.key + ":" + it.value })
            .apply()
    }

    /** Marks a currency as just used: it becomes the current one and goes first in recents. */
    fun touchCurrency(code: String) = updateSettings {
        it.copy(currency = code, recents = (listOf(code) + it.recents).distinct().take(12))
    }

    fun setBudget(code: String, value: Double?) = updateSettings {
        it.copy(budgets = if (value == null || value <= 0.0) it.budgets - code else it.budgets + (code to value))
    }

    private fun persist() {
        viewModelScope.launch(Dispatchers.IO) {
            saveLock.withLock { store.save(_notes.value, _expenses.value) }
        }
    }

    fun saveNote(note: Note) {
        _notes.update { list -> if (list.any { it.id == note.id }) list.map { if (it.id == note.id) note else it } else list + note }
        persist()
    }

    fun deleteNote(id: Long) {
        _notes.update { list -> list.filterNot { it.id == id } }
        persist()
    }

    fun togglePin(id: Long) {
        _notes.update { list -> list.map { if (it.id == id) it.copy(pinned = !it.pinned) else it } }
        persist()
    }

    fun saveExpense(e: Expense) {
        _expenses.update { list -> if (list.any { it.id == e.id }) list.map { if (it.id == e.id) e else it } else list + e }
        persist()
    }

    fun deleteExpense(id: Long) {
        _expenses.update { list -> list.filterNot { it.id == id } }
        persist()
    }
}
