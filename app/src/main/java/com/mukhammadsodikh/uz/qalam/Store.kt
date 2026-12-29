package com.mukhammadsodikh.uz.qalam

import android.app.Application
import android.content.Context
import android.util.AtomicFile
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.math.RoundingMode
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import org.json.JSONObject

val json = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true
}

fun JSONObject.getStringOrNumber(k: String) = get(k).toString().toBigDecimal().plain()

class Store(private val context: Context) {
    private val file = File(context.filesDir, "sumori-v1.json")
    private val atomic = AtomicFile(file)

    @Synchronized
    fun load(): Ledger {
        val existing = file.exists() || File(file.path + ".bak").exists()
        val current =
            if (existing) json.decodeFromString<Ledger>(atomic.readFully().decodeToString())
            else Ledger()
        require(current.schema == 1)
        val marker = context.getSharedPreferences("sumori_upgrades", Context.MODE_PRIVATE)
        val raw =
            if (current.importedQalam || marker.getBoolean("qalam_v1", false)) current
            else
                context.readQalam(SYSTEM_LANGUAGE)?.let { old ->
                    if (existing) current.mergeQalam(old) else old
                } ?: current
        val expired = now() - TimeUnit.DAYS.toMillis(30)
        val cleaned =
            raw.notes.filter { it.trash in 1..expired }.fold(raw) { acc, n -> acc.removeNote(n.id) }
        if (cleaned !== current) {
            save(cleaned)
            // AtomicFile.finishWrite() may only log a failed rename. Check before marking imports.
            if (cleaned.importedQalam && !current.importedQalam) {
                val verified = json.decodeFromString<Ledger>(atomic.readFully().decodeToString())
                check(verified == cleaned)
            }
        }
        if (cleaned.importedQalam && !marker.getBoolean("qalam_v1", false))
            marker.edit().putBoolean("qalam_v1", true).commit()
        val keys = cleaned.attachments().map { it.key }.toSet()
        File(context.filesDir, "sumori-media")
            .listFiles()
            ?.filter { it.name !in keys && it.lastModified() < now() - 86400000L }
            ?.forEach { it.delete() }
        return cleaned
    }

    @Synchronized
    fun save(value: Ledger) {
        val stream = atomic.startWrite()
        try {
            stream.write(json.encodeToString(value).encodeToByteArray())
            atomic.finishWrite(stream)
        } catch (e: Exception) {
            atomic.failWrite(stream)
            throw e
        }
    }
}

class SumoriApp : Application() {
    var launched = false
    val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val writes = Channel<Ledger>(Channel.CONFLATED)
    internal val inbox by lazy { Inbox(this) }
    val store by lazy { Store(this) }
    var writeError by mutableStateOf(false)

    fun refreshAlerts() {
        runCatching { synchronized(store) { scheduleSafely(store.load()) } }
            .onFailure { android.util.Log.w("Sumori", "Cannot refresh reminders", it) }
    }

    fun scheduleSafely(data: Ledger) {
        try {
            schedule(this, data)
        } catch (e: RuntimeException) {
            android.util.Log.w("Sumori", "Unable to schedule reminders", e)
        }
    }

    override fun onCreate() {
        super.onCreate()
        io.launch {
            for (data in writes) {
                val ok =
                    runCatching {
                            synchronized(store) {
                                store.save(data)
                                scheduleSafely(data)
                            }
                        }
                        .isSuccess
                withContext(Dispatchers.Main) { writeError = !ok }
            }
        }
    }
}

data class Page(
    val key: String,
    val ref: String = "",
    val seed: Entry? = null,
    val visit: String = "",
)

class Book(app: Application) : AndroidViewModel(app) {
    val context = app as SumoriApp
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
            runCatching {
                    withContext(Dispatchers.IO) {
                        val result = context.store.load()
                        val dark =
                            when (result.prefs.theme) {
                                "dark" -> true
                                "light" -> false
                                else ->
                                    context.resources.configuration.uiMode and
                                        android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                                        android.content.res.Configuration.UI_MODE_NIGHT_YES
                            }
                        coverArt(
                            context,
                            if (dark && result.ready) R.drawable.journal else R.drawable.day,
                        )
                        result
                    }
                }
                .onSuccess {
                    mutableLedger.value = it
                    unlocked = !it.prefs.lock
                    loaded = true
                    context.io.launch {
                        context.refreshAlerts()
                        coverArt(context, R.drawable.journal)
                        coverArt(context, R.drawable.day)
                        coverArt(context, R.drawable.paper)
                    }
                }
                .onFailure { error = true }
        }
    }

    fun commit(value: Ledger) {
        mutableLedger.value = value
        context.writes.trySend(value)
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
        val d = data
        work({
            val c = URL("https://api.frankfurter.dev/v1/latest?base=EUR").openConnection()
            c.connectTimeout = 10000
            c.readTimeout = 12000
            val obj = JSONObject(c.getInputStream().bufferedReader().use { it.readText() })
            require(obj.getString("base") == "EUR")
            val r = obj.getJSONObject("rates")
            val rates =
                r.keys().asSequence().associateWith {
                    one.divide(r.getStringOrNumber(it).num(), 12, RoundingMode.HALF_UP).plain()
                }
            rates to obj.getString("date")
        }) { (map, date) ->
            // Preserve manually supplied rates only with a common reference currency.
            val fresh = mapOf("EUR" to "1") + map
            val bridge = fresh.keys.firstOrNull { it in d.rates }
            val extra =
                if (bridge == null) emptyMap()
                else
                    d.rates
                        .filterKeys { it !in fresh }
                        .mapValues { (code, _) ->
                            (d.rate(code, bridge)!! * fresh.getValue(bridge).num()).plain()
                        }
            if (d.rates.isNotEmpty() && bridge == null) {
                notice = "noRates"
                return@work
            }
            commit(data.copy(rates = fresh + extra, ratesDate = date))
            notice = "saved"
        }
    }
}
