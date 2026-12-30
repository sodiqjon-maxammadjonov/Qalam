package com.mukhammadsodikh.uz.qalam.data.repository

import android.app.Application
import android.content.Context
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.Note
import com.mukhammadsodikh.uz.qalam.storage.Store
import com.mukhammadsodikh.uz.qalam.storage.SumoriDatabase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class LocalLedgerRepositoryTest {
    @Test
    fun latestEditSurvivesReopeningTheDatabase() = runBlocking(Dispatchers.IO) {
        val context: Context = RuntimeEnvironment.getApplication()
        val writer = SupervisorJob()
        val saved = CompletableDeferred<Unit>()
        val note = Note(title = "1")
        val latest = Ledger(ready = true, notes = listOf(note.copy(title = "20")))
        val db = SumoriDatabase.open(context)
        try {
            val store = lazy { Store(context, db) }
            val repository = LocalLedgerRepository(store, CoroutineScope(writer)) {
                if (it == latest) saved.complete(Unit)
            }
            assertFalse(store.isInitialized())
            for (edit in 1..20) {
                repository.save(latest.copy(notes = listOf(note.copy(title = edit.toString()))))
            }
            assertEquals(latest, repository.load())
            withTimeout(20_000) { saved.await() }
            assertFalse(repository.writeError.value)
        } finally {
            writer.cancelAndJoin()
            db.close()
        }
        val reopened = SumoriDatabase.open(context)
        try {
            assertEquals(latest, Store(context, reopened).load())
        } finally {
            reopened.close()
        }
    }
}
