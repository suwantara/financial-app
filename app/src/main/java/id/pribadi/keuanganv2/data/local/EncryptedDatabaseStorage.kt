package id.pribadi.keuanganv2.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.system.Os
import android.util.AtomicFile
import androidx.sqlite.db.SupportSQLiteOpenHelper
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteOpenHelper
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Room opens this helper on demand. The Keystore and file migration run during the first disk access. */
internal class EncryptedDatabaseStorage(private val context: Context) : SupportSQLiteOpenHelper.Factory {
    private val databaseFile = context.getDatabasePath(FinanceDatabase.NAME)
    private val password by lazy { loadPassword() }

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        val callback = configuration.callback
        return object : SupportSQLiteOpenHelper {
            private var walEnabled = false
            private var helper: SQLiteOpenHelper? = null

            @Synchronized
            private fun openHelper(): SQLiteOpenHelper {
                helper?.let { return it }
                migratePlaintext()
                val created = object : SQLiteOpenHelper(
                    context, configuration.name, password, null, callback.version, 0,
                    { _, error -> throw error }, null, walEnabled,
                ) {
                    override fun onCreate(db: SQLiteDatabase) = callback.onCreate(db)
                    override fun onConfigure(db: SQLiteDatabase) = callback.onConfigure(db)
                    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) =
                        callback.onUpgrade(db, oldVersion, newVersion)
                    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) =
                        callback.onDowngrade(db, oldVersion, newVersion)
                    override fun onOpen(db: SQLiteDatabase) = callback.onOpen(db)
                }
                helper = created
                return created
            }

            override val databaseName: String? get() = configuration.name
            override val writableDatabase get() = openHelper().writableDatabase
            override val readableDatabase get() = openHelper().readableDatabase

            @Synchronized
            override fun setWriteAheadLoggingEnabled(enabled: Boolean) {
                walEnabled = enabled
                helper?.setWriteAheadLoggingEnabled(enabled)
            }

            @Synchronized
            override fun close() {
                helper?.close()
                helper = null
            }
        }
    }

    /** Export a portable snapshot for the existing passphrase-encrypted backup format. */
    fun exportSnapshot(target: File) {
        open(databaseFile, password).use { source ->
            export(source, target, "")
        }
    }

    @Synchronized
    private fun migratePlaintext() {
        System.loadLibrary("sqlcipher")
        if (!isPlaintext(databaseFile)) return

        val staging = File(databaseFile.path + ".encrypting")
        SQLiteDatabase.deleteDatabase(staging)
        try {
            open(databaseFile, byteArrayOf()).use { source ->
                source.query("PRAGMA journal_mode = DELETE").use { cursor ->
                    check(cursor.moveToFirst() && cursor.getString(0).equals("delete", ignoreCase = true))
                }
                val encryptionKey = password.toString(Charsets.US_ASCII)
                export(source, staging, encryptionKey)
            }
            open(staging, password, SQLiteDatabase.OPEN_READONLY).use { converted ->
                check(converted.isDatabaseIntegrityOk)
                check(converted.version > 0)
            }
            // Same filesystem. If the process terminates before rename, the original survives.
            Os.rename(staging.path, databaseFile.path)
        } finally {
            SQLiteDatabase.deleteDatabase(staging)
        }
    }

    private fun open(file: File, passphrase: ByteArray, mode: Int = SQLiteDatabase.OPEN_READWRITE): SQLiteDatabase =
        SQLiteDatabase.openDatabase(
            file.path, passphrase, null, mode or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
            { _, error -> throw error }, null,
        )

    private fun export(source: SQLiteDatabase, target: File, key: String) {
        check(target.createNewFile()) { "File snapshot sudah ada." }
        source.execSQL("ATTACH DATABASE ? AS snapshot KEY ?", arrayOf(target.path, key))
        try {
            source.query("SELECT sqlcipher_export('snapshot')").use { check(it.moveToFirst()) }
            source.execSQL("PRAGMA snapshot.user_version = ${source.version}")
        } finally {
            source.execSQL("DETACH DATABASE snapshot")
        }
    }

    private fun isPlaintext(file: File): Boolean {
        val signature = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        if (file.length() < signature.size) return false
        return file.inputStream().buffered().use { input ->
            signature.all { byte -> input.read() == byte.toInt() }
        }
    }

    private fun loadPassword(): ByteArray {
        val wrapped = AtomicFile(File(context.noBackupFilesDir, "db-key"))
        val keystore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        if (wrapped.baseFile.exists() || File(wrapped.baseFile.path + ".bak").exists()) {
            val data = wrapped.readFully()
            check(data.size > IV_LENGTH)
            val key = keystore.getKey(KEY_ALIAS, null) as SecretKey
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, data, 0, IV_LENGTH))
            return cipher.doFinal(data, IV_LENGTH, data.size - IV_LENGTH)
        }

        check(!databaseFile.exists() || isPlaintext(databaseFile)) { "Kunci database tidak ditemukan." }
        val key = (keystore.getKey(KEY_ALIAS, null) as? SecretKey) ?: KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply {
                init(
                    KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build(),
                )
            }.generateKey()
        val random = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val passphrase = android.util.Base64.encode(random, android.util.Base64.NO_WRAP)
        random.fill(0)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        check(cipher.iv.size == IV_LENGTH)
        val stream = wrapped.startWrite()
        try {
            stream.write(cipher.iv)
            stream.write(cipher.doFinal(passphrase))
            wrapped.finishWrite(stream)
        } catch (error: Exception) {
            wrapped.failWrite(stream)
            throw error
        }
        return passphrase
    }

    private companion object {
        const val KEY_ALIAS = "kendali-room-aes"
        const val IV_LENGTH = 12
    }
}
