package com.mukhammadsodikh.uz.qalam.storage

import com.mukhammadsodikh.uz.qalam.domain.model.Account
import com.mukhammadsodikh.uz.qalam.domain.model.Bill
import com.mukhammadsodikh.uz.qalam.domain.model.Budget
import com.mukhammadsodikh.uz.qalam.domain.model.Entry
import com.mukhammadsodikh.uz.qalam.domain.model.Goal
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note

// One durable snapshot. A conflated write may skip several UI states, so compare against the
// last successful transaction, not against the last state offered by the editor.
internal class Snapshot(
    val data: Ledger,
    private val notes: LongArray,
    private val entries: LongArray,
    private val accounts: LongArray,
    private val budgets: LongArray,
    private val goals: LongArray,
    private val bills: LongArray,
) {
    companion object {
        fun read(dao: LedgerDao, header: SettingsRow): Snapshot {
            val notes = dao.notes()
            val entries = dao.entries()
            val accounts = dao.accounts()
            val budgets = dao.budgets()
            val goals = dao.goals()
            val bills = dao.bills()
            val data = header.ledger().copy(
                notes = notes.map { it.value },
                entries = entries.map { it.value },
                accounts = accounts.map { it.value },
                budgets = budgets.map { it.value },
                goals = goals.map { it.value },
                bills = bills.map { it.value },
            )
            return Snapshot(data, notes.positions(), entries.positions(), accounts.positions(),
                budgets.positions(), goals.positions(), bills.positions())
        }

        fun insert(dao: LedgerDao, data: Ledger) {
            val empty = LongArray(0)
            val initial = Snapshot(Ledger(), empty, empty, empty, empty, empty, empty)
            dao.saveSettings(data.settingsRow())
            initial.writeCollections(dao, data)
        }
    }

    fun write(dao: LedgerDao, next: Ledger): Snapshot {
        require(next.schema == 1)
        if (data.settingsRow() != next.settingsRow()) dao.saveSettings(next.settingsRow())
        return writeCollections(dao, next)
    }

    private fun writeCollections(dao: LedgerDao, next: Ledger) = Snapshot(
        next,
        reconcile(data.notes, notes, next.notes, Note::id, ::NoteRow, dao::saveNotes, dao::deleteNotes),
        reconcile(data.entries, entries, next.entries, Entry::id, ::EntryRow, dao::saveEntries, dao::deleteEntries),
        reconcile(data.accounts, accounts, next.accounts, Account::id, ::AccountRow, dao::saveAccounts, dao::deleteAccounts),
        reconcile(data.budgets, budgets, next.budgets, Budget::id, ::BudgetRow, dao::saveBudgets, dao::deleteBudgets),
        reconcile(data.goals, goals, next.goals, Goal::id, ::GoalRow, dao::saveGoals, dao::deleteGoals),
        reconcile(data.bills, bills, next.bills, Bill::id, ::BillRow, dao::saveBills, dao::deleteBills),
    )
}

private fun List<Ranked<*>>.positions() = LongArray(size) { this[it].position }

// Walk backwards so adding or moving an item to the front does not renumber the rest.
// Gaps after deletion are intentional. The order must round-trip even for equal timestamps.
internal fun <T, R> reconcile(
    before: List<T>,
    positions: LongArray,
    after: List<T>,
    key: (T) -> String,
    row: (T, Long) -> R,
    upsert: (List<R>) -> Unit,
    delete: (List<R>) -> Unit,
): LongArray {
    if (before === after) return positions
    val target = HashMap<String, Int>(after.size)
    after.forEachIndexed { index, value ->
        val id = key(value)
        require(id.isNotBlank() && target.put(id, index) == null) { "Invalid or duplicate record ID" }
    }
    val original = IntArray(after.size) { -1 }
    val removed = ArrayList<R>()
    before.forEachIndexed { index, value ->
        val destination = target[key(value)]
        if (destination == null) removed.add(row(value, positions[index]))
        else original[destination] = index
    }

    val updated = ArrayList<R>()
    val result = LongArray(after.size)
    var rank = 0L
    for (index in after.indices.reversed()) {
        val old = original[index]
        val previous = if (old < 0) 0L else positions[old]
        rank = maxOf(previous, Math.addExact(rank, 1L))
        result[index] = rank
        if (old < 0 || rank != previous || before[old] != after[index])
            updated.add(row(after[index], rank))
    }
    if (removed.isNotEmpty()) delete(removed)
    if (updated.isNotEmpty()) upsert(updated)
    return result
}
