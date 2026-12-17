package app.wallet.data

import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.WalletRepository
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

data class PublicWalletMetadata(
    val walletId: String,
    val backupVerified: Boolean,
    val backupPendingWarning: Boolean,
)

/**
 * Interim public-data-only repository (`P5-T9`) backed by atomic file storage.
 * Stores NO secrets, NO entropy, NO private keys, and NO passcodes.
 * Room 3 migration is tracked in `docs/TASKS.md` for Phase 6/8.
 */
class LocalWalletMetadataStore(
    private val metadataFile: File,
) : WalletRepository {

    override suspend fun hasWallet(): AppResult<Boolean> =
        AppResult.Success(load() != null)

    override suspend fun setBackupVerified(walletId: String, verified: Boolean): AppResult<Unit> {
        return try {
            val current = load()
            val updated = PublicWalletMetadata(
                walletId = walletId,
                backupVerified = verified,
                backupPendingWarning = current?.backupPendingWarning ?: !verified,
            )
            save(updated)
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Storage("Failed to save wallet metadata: ${t.message ?: "unknown"}"))
        }
    }

    override suspend fun isBackupPendingWarning(): AppResult<Boolean> =
        AppResult.Success(load()?.backupPendingWarning ?: false)

    override suspend fun setBackupPendingWarning(pending: Boolean): AppResult<Unit> {
        return try {
            val current = load() ?: PublicWalletMetadata(
                walletId = "wallet-primary",
                backupVerified = false,
                backupPendingWarning = pending,
            )
            save(current.copy(backupPendingWarning = pending))
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Storage("Failed to update backup warning: ${t.message ?: "unknown"}"))
        }
    }

    fun clearAll() {
        metadataFile.delete()
    }

    fun load(): PublicWalletMetadata? {
        if (!metadataFile.exists()) return null
        return runCatching {
            DataInputStream(ByteArrayInputStream(metadataFile.readBytes())).use { input ->
                val version = input.readInt()
                if (version != 1) return null
                PublicWalletMetadata(
                    walletId = input.readUTF(),
                    backupVerified = input.readBoolean(),
                    backupPendingWarning = input.readBoolean(),
                )
            }
        }.getOrNull()
    }

    private fun save(meta: PublicWalletMetadata) {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeInt(1)
            out.writeUTF(meta.walletId)
            out.writeBoolean(meta.backupVerified)
            out.writeBoolean(meta.backupPendingWarning)
        }
        val parent = metadataFile.parentFile ?: error("Metadata file must have a parent")
        if (!parent.exists()) parent.mkdirs()
        val tmp = File(parent, "${metadataFile.name}.tmp")
        FileOutputStream(tmp).use { fos ->
            fos.write(baos.toByteArray())
            fos.flush()
            fos.fd.sync()
        }
        try {
            Files.move(tmp.toPath(), metadataFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: Throwable) {
            Files.move(tmp.toPath(), metadataFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
