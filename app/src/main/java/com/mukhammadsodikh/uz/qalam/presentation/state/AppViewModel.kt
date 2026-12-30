package com.mukhammadsodikh.uz.qalam.presentation.state

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mukhammadsodikh.uz.qalam.domain.model.Account
import com.mukhammadsodikh.uz.qalam.domain.model.EXPENSE
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.Item
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.id
import com.mukhammadsodikh.uz.qalam.domain.quickentry.guessCategory
import com.mukhammadsodikh.uz.qalam.domain.rates.withRates
import com.mukhammadsodikh.uz.qalam.domain.repository.ExchangeRateRepository
import com.mukhammadsodikh.uz.qalam.domain.repository.LedgerRepository
import com.mukhammadsodikh.uz.qalam.domain.repository.ReminderInbox
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppViewModel internal constructor(
    private val repository: LedgerRepository,
    private val rates: ExchangeRateRepository,
    inboxProvider: Lazy<ReminderInbox>,
    private val prepareStartup: suspend (Ledger) -> Unit,
) : ViewModel() {
    internal val inbox by inboxProvider
    internal val writeError = repository.writeError
    internal fun dismissWriteError() = repository.dismissWriteError()
    private val mutableLedger = MutableStateFlow(Ledger())
    val ledger = mutableLedger.asStateFlow()
    val data: Ledger
        get() = ledger.value

    var loaded by mutableStateOf(false)
    var error by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var unlocked by mutableStateOf(false)
    var decoded by mutableStateOf("")
    var tab by mutableStateOf("today")
    val stack = mutableStateListOf<Page>()
    val page
        get() = stack.lastOrNull() ?: Page(tab)

    val p
        get() = data.prefs

    var notice by mutableStateOf("")
    var session by mutableIntStateOf(0)
    // Never put note text or receipts in the Activity's saved instance bundle.
    val editors = mutableMapOf<String, MutableState<*>>()
    var handoff = false
    var pendingAction = ""
    var pendingDelivery = ""
    var selectedAlert by mutableStateOf("")

    init {
        load()
    }

    fun load() {
        error = false
        viewModelScope.launch {
            try {
                val result = repository.load()
                prepareStartup(result)
                mutableLedger.value = result
                unlocked = !result.prefs.lock
                loaded = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = true
            }
        }
    }

    fun commit(value: Ledger) {
        mutableLedger.value = value
        repository.save(value)
    }

    fun pref(prefs: Prefs) = commit(data.copy(prefs = prefs))

    fun go(key: String, ref: String = "", seed: Entry? = null) {
        if (stack.lastOrNull()?.let { it.key == key && it.ref == ref } == true) return
        stack.add(Page(key, ref, seed, id()))
    }

    fun root(key: String = "today") {
        stack.clear()
        editors.clear()
        tab = key
        decoded = ""
        selectedAlert = ""
    }

    fun back() {
        if (stack.isNotEmpty()) {
            val old = stack.removeAt(stack.lastIndex)
            if (old.key == "alerts") selectedAlert = ""
            editors.keys.removeAll { it.startsWith(old.visit + ":") }
        } else tab = "today"
        if (stack.none { it.key == "read" || it.key == "write" }) decoded = ""
    }

    fun put(note: Note) =
        commit(data.copy(notes = listOf(note) + data.notes.filterNot { it.id == note.id }))

    fun begin(cashName: String) {
        if (data.ready) return
        val wallet = Account(name = cashName, currency = p.base)
        commit(
            if (p.mode == "full")
                data.copy(
                    ready = true,
                    accounts = listOf(wallet),
                    prefs = p.copy(defaultAccount = wallet.id),
                )
            else data.copy(ready = true)
        )
    }

    fun entry(type: String = EXPENSE, note: String = "", item: Item? = null): Entry {
        val a =
            data.account(p.defaultAccount).takeIf {
                p.mode == "full" && (item == null || it?.currency == data.note(note)?.currency)
            }
        val currency = a?.currency ?: data.note(note)?.currency ?: p.base
        return Entry(
            type = type,
            currency = currency,
            base = p.base,
            account = a?.id.orEmpty(),
            note = note,
            item = item?.id.orEmpty(),
            title = item?.text.orEmpty(),
            amount = item?.price.orEmpty(),
            category = if (type == INCOME) "salary" else guessCategory(item?.text.orEmpty()),
        )
    }

    fun <T> work(action: suspend () -> T, fail: String = "error", success: (T) -> Unit = {}) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { action() }
                success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                notice = fail
            } finally {
                busy = false
            }
        }
    }

    fun updateRates() {
        work({ rates.latest() }) { quote ->
            val updated = data.withRates(quote)
            if (updated == null) {
                notice = "noRates"
                return@work
            }
            commit(updated)
            notice = "saved"
        }
    }
}
