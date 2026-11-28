package com.parkingmanager.core.security

import android.content.Context
import android.net.Uri
import androidx.sqlite.db.SimpleSQLiteQuery
import com.parkingmanager.core.database.ParkingDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupManifest(
    val formatVersion: Int = 1,
    val createdAtEpochMs: Long,
    val dbSha256: String,
    val imageChecksums: Map<String, String>
)

@Singleton
class BackupRestoreManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: ParkingDatabase
) {
    private val json = Json { prettyPrint = true }

    /**
     * Exports parking_manager.db + vehicle images into an AES-256-GCM encrypted archive.
     * Licensing/entitlement preferences are intentionally excluded.
     */
    suspend fun exportEncryptedBackup(
        destUri: Uri,
        passphrase: String = DEFAULT_BACKUP_PASSPHRASE
    ): Result<Unit> = runCatching {
        // Flush WAL to main db file before copying
        db.openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)")).use {
            it.moveToFirst()
        }

        val dbFile = context.getDatabasePath(ParkingDatabase.DATABASE_NAME)
        require(dbFile.exists()) { "Database file not found" }
        val dbBytes = dbFile.readBytes()

        val imagesDir = File(context.filesDir, "vehicle_images")
        val imageFiles = imagesDir.listFiles()?.filter { it.isFile } ?: emptyList()

        val checksums = imageFiles.associate { it.name to sha256Hex(it.readBytes()) }
        val manifest = BackupManifest(
            createdAtEpochMs = System.currentTimeMillis(),
            dbSha256 = sha256Hex(dbBytes),
            imageChecksums = checksums
        )

        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry(ParkingDatabase.DATABASE_NAME))
                zos.write(dbBytes)
                zos.closeEntry()

                for (img in imageFiles) {
                    zos.putNextEntry(ZipEntry("images/${img.name}"))
                    zos.write(img.readBytes())
                    zos.closeEntry()
                }
            }
            baos.toByteArray()
        }

        val encrypted = encryptAesGcm(zipBytes, passphrase)
        context.contentResolver.openOutputStream(destUri)?.use { out ->
            out.write(encrypted)
        } ?: error("Unable to open backup destination")
    }

    suspend fun restoreEncryptedBackup(
        sourceUri: Uri,
        passphrase: String = DEFAULT_BACKUP_PASSPHRASE
    ): Result<Unit> = runCatching {
        val encrypted = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: error("Unable to read backup file")
        val zipBytes = decryptAesGcm(encrypted, passphrase)

        var manifest: BackupManifest? = null
        var dbBytes: ByteArray? = null
        val restoredImages = mutableMapOf<String, ByteArray>()

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val bytes = zis.readBytes()
                when {
                    entry.name == "manifest.json" -> {
                        manifest = json.decodeFromString<BackupManifest>(bytes.toString(Charsets.UTF_8))
                    }
                    entry.name == ParkingDatabase.DATABASE_NAME -> {
                        dbBytes = bytes
                    }
                    entry.name.startsWith("images/") -> {
                        val name = entry.name.removePrefix("images/")
                        restoredImages[name] = bytes
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val parsedManifest = requireNotNull(manifest) { "Invalid backup: missing manifest" }
        val parsedDb = requireNotNull(dbBytes) { "Invalid backup: missing database" }
        require(sha256Hex(parsedDb) == parsedManifest.dbSha256) {
            "Backup integrity check failed: database checksum mismatch"
        }
        for ((name, expectedHash) in parsedManifest.imageChecksums) {
            val imgBytes = restoredImages[name]
                ?: error("Backup integrity check failed: missing image $name")
            require(sha256Hex(imgBytes) == expectedHash) {
                "Backup integrity check failed: checksum mismatch for $name"
            }
        }

        db.close()
        val dbFile = context.getDatabasePath(ParkingDatabase.DATABASE_NAME)
        dbFile.writeBytes(parsedDb)
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()

        val imagesDir = File(context.filesDir, "vehicle_images").apply { mkdirs() }
        for ((name, bytes) in restoredImages) {
            File(imagesDir, name).writeBytes(bytes)
        }
    }

    private fun encryptAesGcm(plain: ByteArray, passphrase: String): ByteArray {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val cipherText = cipher.doFinal(plain)
        return ByteArray(salt.size + iv.size + cipherText.size).apply {
            System.arraycopy(salt, 0, this, 0, salt.size)
            System.arraycopy(iv, 0, this, salt.size, iv.size)
            System.arraycopy(cipherText, 0, this, salt.size + iv.size, cipherText.size)
        }
    }

    private fun decryptAesGcm(blob: ByteArray, passphrase: String): ByteArray {
        require(blob.size > 28) { "Corrupt backup archive" }
        val salt = blob.copyOfRange(0, 16)
        val iv = blob.copyOfRange(16, 28)
        val cipherText = blob.copyOfRange(28, blob.size)
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherText)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65536, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private fun sha256Hex(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val DEFAULT_BACKUP_PASSPHRASE = "ParkingManagerLocalBackupKey_v1"
    }
}

