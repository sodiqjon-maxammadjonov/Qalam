package com.mukhammadsodikh.uz.qalam.data.backup

import android.content.Context
import com.mukhammadsodikh.uz.qalam.data.media.media
import com.mukhammadsodikh.uz.qalam.data.serialization.json
import com.mukhammadsodikh.uz.qalam.domain.model.ACCENT_COUNT
import com.mukhammadsodikh.uz.qalam.domain.model.Attachment
import com.mukhammadsodikh.uz.qalam.domain.model.EXPENSE
import com.mukhammadsodikh.uz.qalam.domain.model.INCOME
import com.mukhammadsodikh.uz.qalam.domain.model.Ledger
import com.mukhammadsodikh.uz.qalam.domain.model.SYSTEM_LANGUAGE
import com.mukhammadsodikh.uz.qalam.domain.model.TRANSFER
import com.mukhammadsodikh.uz.qalam.domain.model.currencyCodes
import com.mukhammadsodikh.uz.qalam.domain.model.id
import com.mukhammadsodikh.uz.qalam.domain.model.intervals
import com.mukhammadsodikh.uz.qalam.domain.model.languageNames
import com.mukhammadsodikh.uz.qalam.domain.model.num
import com.mukhammadsodikh.uz.qalam.domain.model.valid
import com.mukhammadsodikh.uz.qalam.domain.model.zero
import com.mukhammadsodikh.uz.qalam.domain.reminders.sounds
import java.io.*
import java.security.SecureRandom
import java.util.zip.*
import javax.crypto.*
import javax.crypto.spec.*

private val magic = "SUMORI01".toByteArray()
private const val maxData = 24 * 1024 * 1024
private const val maxFile = 12 * 1024 * 1024
private const val maxTotal = 160 * 1024 * 1024

private fun key(password: String, salt: ByteArray): SecretKey {
    require(password.length >= 8)
    val spec = PBEKeySpec(password.toCharArray(), salt, 210000, 256)
    return try {
        SecretKeySpec(
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,
            "AES",
        )
    } finally {
        spec.clearPassword()
    }
}

fun seal(password: String, payload: ByteArray): ByteArray {
    val rng = SecureRandom()
    val salt = ByteArray(16).also(rng::nextBytes)
    val iv = ByteArray(12).also(rng::nextBytes)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
    cipher.updateAAD(magic)
    return magic + salt + iv + cipher.doFinal(payload)
}

fun unseal(password: String, bytes: ByteArray): ByteArray {
    require(bytes.size >= 52 && bytes.copyOfRange(0, 8).contentEquals(magic))
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(
        Cipher.DECRYPT_MODE,
        key(password, bytes.copyOfRange(8, 24)),
        GCMParameterSpec(128, bytes, 24, 12),
    )
    cipher.updateAAD(magic)
    return cipher.doFinal(bytes, 36, bytes.size - 36)
}

fun InputStream.bounded(max: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    while (true) {
        val n = read(buf)
        if (n < 0) break
        require(out.size() + n <= max)
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}

internal fun ZipOutputStream.part(name: String, bytes: ByteArray) {
    putNextEntry(ZipEntry(name))
    write(bytes)
    closeEntry()
}

// Every part has its own salt, IV and authentication tag. Attachment identity is checked inside the
// sealed data.
fun backup(c: Context, d: Ledger, password: String, out: OutputStream) {
    val body = json.encodeToString(d).encodeToByteArray()
    val files = d.attachments()
    require(body.size <= maxData && files.sumOf { c.media(it.key).length() } <= maxTotal)
    ZipOutputStream(out).use { zip ->
        zip.setLevel(0)
        zip.part("book", seal(password, body))
        files.forEachIndexed { index, f ->
            val content = c.media(f.key).inputStream().use { it.bounded(maxFile) }
            zip.part("media/$index", seal(password, f.key.encodeToByteArray() + content))
        }
    }
}

fun Ledger.validate(): Ledger {
    require(
        schema == 1 &&
            (prefs.language == SYSTEM_LANGUAGE || prefs.language in languageNames) &&
            prefs.scale in .8f..1.5f &&
            prefs.tone in sounds
    )
    require(
        prefs.base in currencyCodes &&
            prefs.mode in setOf("full", "simple", "notebook") &&
            prefs.accent in 0 until ACCENT_COUNT
    )
    require(prefs.start in 0..23 && prefs.end in 0..23)
    fun ids(keys: List<String>) {
        require(keys.size == keys.distinct().size && keys.none { it.isBlank() })
    }
    ids(notes.map { it.id })
    ids(entries.map { it.id })
    entries.forEach { entry ->
        ids(entry.receiptItems.map { it.id })
        require(entry.receiptItems.all { it.amount.valid() })
    }
    ids(accounts.map { it.id })
    ids(bills.map { it.id })
    ids(budgets.map { it.id })
    ids(goals.map { it.id })
    require(
        notes.all {
            it.color in 0..5 &&
                it.cover in 0..5 &&
                it.tasks.distinctBy { task -> task.id }.size == it.tasks.size
        }
    )
    require(accounts.all { it.currency in currencyCodes && it.opening.valid(false) })
    require(
        entries.all {
            it.amount.valid() &&
                it.currency in currencyCodes &&
                it.type in setOf(INCOME, EXPENSE, TRANSFER) &&
                (it.account == "" || account(it.account)?.currency == it.currency) &&
                (it.type != TRANSFER ||
                    it.received.valid() &&
                        it.account != "" &&
                        it.account != it.to &&
                        account(it.to) != null)
        }
    )
    require(
        bills.all {
            it.repeat in intervals &&
                it.amount.valid() &&
                it.anchor in 0..31 &&
                it.originalMonth in 0..12
        }
    )
    require(rates.values.all { it.num() > zero })
    return this
}

fun restore(c: Context, password: String, input: InputStream): Ledger {
    val fresh = mutableListOf<File>()
    try {
        return ZipInputStream(input).use { zip ->
            require(zip.nextEntry?.name == "book")
            val payload = unseal(password, zip.bounded(maxData + 64))
            val d = json.decodeFromString<Ledger>(payload.decodeToString()).validate()
            val oldFiles = d.attachments()
            val mapping = mutableMapOf<String, String>()
            var total = 0L
            oldFiles.forEachIndexed { index, f ->
                require(zip.nextEntry?.name == "media/$index" && f.key.length == 36)
                val bytes = unseal(password, zip.bounded(maxFile + 100))
                require(bytes.copyOfRange(0, 36).decodeToString() == f.key)
                total += bytes.size - 36
                require(total <= maxTotal)
                val new = id()
                val dest = c.media(new)
                fresh += dest
                dest.outputStream().use { it.write(bytes, 36, bytes.size - 36) }
                mapping[f.key] = new
            }
            fun remap(file: Attachment) = file.copy(key = mapping.getValue(file.key))
            d.copy(
                notes = d.notes.map { it.copy(files = it.files.map(::remap)) },
                entries = d.entries.map { it.copy(receipt = it.receipt?.let(::remap)) },
            )
        }
    } catch (e: Exception) {
        fresh.forEach { it.delete() }
        throw e
    }
}
