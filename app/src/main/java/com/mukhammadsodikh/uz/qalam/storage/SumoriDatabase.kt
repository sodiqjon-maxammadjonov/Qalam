package com.mukhammadsodikh.uz.qalam.storage

import android.content.Context
import androidx.room.*
import com.mukhammadsodikh.uz.qalam.data.serialization.json
import com.mukhammadsodikh.uz.qalam.domain.model.Account
import com.mukhammadsodikh.uz.qalam.domain.model.Attachment
import com.mukhammadsodikh.uz.qalam.domain.model.Bill
import com.mukhammadsodikh.uz.qalam.domain.model.Budget
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Goal
import com.mukhammadsodikh.uz.qalam.domain.model.Item
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.domain.model.Prefs
import com.mukhammadsodikh.uz.qalam.domain.model.ReceiptLine

@Entity(tableName = "settings")
internal data class SettingsRow(
    @PrimaryKey val id: Int = 1,
    val schema: Int,
    val importedQalam: Boolean,
    val ready: Boolean,
    val prefs: Prefs,
    val custom: List<String>,
    val rates: Map<String, String>,
    val ratesDate: String,
) {
    fun ledger(): Ledger {
        check(schema == 1) { "Unsupported ledger version" }
        return Ledger(
            schema = schema, importedQalam = importedQalam, ready = ready,
            prefs = prefs, custom = custom, rates = rates, ratesDate = ratesDate,
        )
    }
}

internal fun Ledger.settingsRow() = SettingsRow(
    schema = schema, importedQalam = importedQalam, ready = ready, prefs = prefs,
    custom = custom, rates = rates, ratesDate = ratesDate,
)

// Sort keys belong to local persistence, never to exported data or UI models.
internal interface Ranked<T> {
    val value: T
    val position: Long
}

@Entity(tableName = "notes", primaryKeys = ["id"],
    indices = [Index("position"), Index("reminder")])
internal data class NoteRow(
    @Embedded override val value: Note, override val position: Long,
) : Ranked<Note>

@Entity(tableName = "entries", primaryKeys = ["id"], indices = [Index("position")])
internal data class EntryRow(
    @Embedded override val value: Entry, override val position: Long,
) : Ranked<Entry>

@Entity(tableName = "bills", primaryKeys = ["id"], indices = [Index("date")])
internal data class BillRow(
    @Embedded override val value: Bill, override val position: Long,
) : Ranked<Bill>

@Entity(tableName = "accounts", primaryKeys = ["id"])
internal data class AccountRow(
    @Embedded override val value: Account, override val position: Long,
) : Ranked<Account>

@Entity(tableName = "budgets", primaryKeys = ["id"])
internal data class BudgetRow(
    @Embedded override val value: Budget, override val position: Long,
) : Ranked<Budget>

@Entity(tableName = "goals", primaryKeys = ["id"])
internal data class GoalRow(
    @Embedded override val value: Goal, override val position: Long,
) : Ranked<Goal>

// Only nested values owned by one record use JSON. Money stays in the original decimal strings.
internal class Converters {
    @TypeConverter fun preferences(raw: String): Prefs = json.decodeFromString(raw)
    @TypeConverter fun preferences(value: Prefs): String = json.encodeToString(value)
    @TypeConverter fun categories(raw: String): List<String> = json.decodeFromString(raw)
    @TypeConverter fun categories(value: List<String>): String = json.encodeToString(value)
    @TypeConverter fun rates(raw: String): Map<String, String> = json.decodeFromString(raw)
    @TypeConverter fun rates(value: Map<String, String>): String = json.encodeToString(value)
    @TypeConverter fun tasks(raw: String): List<Item> = json.decodeFromString(raw)
    @TypeConverter fun tasks(value: List<Item>): String = json.encodeToString(value)
    @TypeConverter fun files(raw: String): List<Attachment> = json.decodeFromString(raw)
    @TypeConverter fun files(value: List<Attachment>): String = json.encodeToString(value)
    @TypeConverter fun receipt(raw: String): Attachment = json.decodeFromString(raw)
    @TypeConverter fun receipt(value: Attachment): String = json.encodeToString(value)
    @TypeConverter fun lines(raw: String): List<ReceiptLine> = json.decodeFromString(raw)
    @TypeConverter fun lines(value: List<ReceiptLine>): String = json.encodeToString(value)
}

@Dao
internal interface LedgerDao {
    @Query("SELECT * FROM settings WHERE id = 1") fun settings(): SettingsRow?
    @Upsert fun saveSettings(row: SettingsRow)

    @Query("SELECT * FROM notes ORDER BY position DESC") fun notes(): List<NoteRow>
    @Upsert fun saveNotes(rows: List<NoteRow>)
    @Delete fun deleteNotes(rows: List<NoteRow>)

    @Query("SELECT * FROM entries ORDER BY position DESC") fun entries(): List<EntryRow>
    @Upsert fun saveEntries(rows: List<EntryRow>)
    @Delete fun deleteEntries(rows: List<EntryRow>)

    @Query("SELECT * FROM accounts ORDER BY position DESC") fun accounts(): List<AccountRow>
    @Upsert fun saveAccounts(rows: List<AccountRow>)
    @Delete fun deleteAccounts(rows: List<AccountRow>)

    @Query("SELECT * FROM budgets ORDER BY position DESC") fun budgets(): List<BudgetRow>
    @Upsert fun saveBudgets(rows: List<BudgetRow>)
    @Delete fun deleteBudgets(rows: List<BudgetRow>)

    @Query("SELECT * FROM goals ORDER BY position DESC") fun goals(): List<GoalRow>
    @Upsert fun saveGoals(rows: List<GoalRow>)
    @Delete fun deleteGoals(rows: List<GoalRow>)

    @Query("SELECT * FROM bills ORDER BY position DESC") fun bills(): List<BillRow>
    @Upsert fun saveBills(rows: List<BillRow>)
    @Delete fun deleteBills(rows: List<BillRow>)

    // Boot and alarm broadcasts do not need the expense history or unrelated notes.
    @Query("SELECT * FROM notes WHERE reminder > 0 AND archived = 0 AND trash = 0 ORDER BY position DESC")
    fun reminderNotes(): List<NoteRow>
    @Query("SELECT * FROM bills WHERE date > 0 ORDER BY position DESC")
    fun reminderBills(): List<BillRow>
}

@Database(
    entities = [SettingsRow::class, NoteRow::class, EntryRow::class, AccountRow::class,
        BudgetRow::class, GoalRow::class, BillRow::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
internal abstract class SumoriDatabase : RoomDatabase() {
    abstract fun ledger(): LedgerDao

    companion object {
        fun open(context: Context): SumoriDatabase =
            Room.databaseBuilder(context.applicationContext, SumoriDatabase::class.java, "sumori.db")
                .build()
    }
}
