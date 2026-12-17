package app.wallet.core.security

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class PasscodeSlot(
    val salt: ByteArray,
    val dekNonce: ByteArray,
    val wrappedDekCiphertext: ByteArray,
    val keystoreWrappedKek: WrappedKey,
)

class BiometricSlot(
    val iv: ByteArray,
    val wrappedDekCiphertext: ByteArray,
    val securityLevel: KeySecurityLevel,
)

class VaultFileData(
    val version: Int,
    val walletId: String,
    val recordType: String,
    val argon2Params: Argon2Params,
    val passcodeSlot: PasscodeSlot,
    val biometricSlot: BiometricSlot?,
    val recordNonce: ByteArray,
    val recordCiphertext: ByteArray,
)

object VaultFormat {

    private const val MAGIC = 0x574C5456 // "WLTV"
    const val CURRENT_VERSION = 1
    private const val MAX_BLOB_BYTES = 1024 * 1024

    fun encode(data: VaultFileData): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeInt(MAGIC)
            out.writeInt(data.version)
            out.writeUTF(data.walletId)
            out.writeUTF(data.recordType)

            out.writeInt(data.argon2Params.memoryKiB)
            out.writeInt(data.argon2Params.iterations)
            out.writeInt(data.argon2Params.parallelism)
            out.writeInt(data.argon2Params.saltLengthBytes)

            writeBytes(out, data.passcodeSlot.salt)
            writeBytes(out, data.passcodeSlot.dekNonce)
            writeBytes(out, data.passcodeSlot.wrappedDekCiphertext)
            writeBytes(out, data.passcodeSlot.keystoreWrappedKek.iv)
            writeBytes(out, data.passcodeSlot.keystoreWrappedKek.ciphertext)
            out.writeUTF(data.passcodeSlot.keystoreWrappedKek.securityLevel.name)

            val bio = data.biometricSlot
            out.writeBoolean(bio != null)
            if (bio != null) {
                writeBytes(out, bio.iv)
                writeBytes(out, bio.wrappedDekCiphertext)
                out.writeUTF(bio.securityLevel.name)
            }

            writeBytes(out, data.recordNonce)
            writeBytes(out, data.recordCiphertext)
        }
        return baos.toByteArray()
    }

    fun decode(bytes: ByteArray): VaultFileData {
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val magic = input.readInt()
            require(magic == MAGIC) { "Invalid vault magic header" }
            val version = input.readInt()
            require(version == CURRENT_VERSION) { "Unsupported vault version: $version" }

            val walletId = input.readUTF()
            val recordType = input.readUTF()

            val argon2Params = Argon2Params(
                memoryKiB = input.readInt(),
                iterations = input.readInt(),
                parallelism = input.readInt(),
                saltLengthBytes = input.readInt(),
            )

            val salt = readBytes(input)
            val dekNonce = readBytes(input)
            val wrappedDekCiphertext = readBytes(input)
            val ksIv = readBytes(input)
            val ksCiphertext = readBytes(input)
            val ksLevel = KeySecurityLevel.valueOf(input.readUTF())

            val passcodeSlot = PasscodeSlot(
                salt = salt,
                dekNonce = dekNonce,
                wrappedDekCiphertext = wrappedDekCiphertext,
                keystoreWrappedKek = WrappedKey(ksIv, ksCiphertext, ksLevel),
            )

            val hasBio = input.readBoolean()
            val biometricSlot = if (hasBio) {
                val bioIv = readBytes(input)
                val bioCiphertext = readBytes(input)
                val bioLevel = KeySecurityLevel.valueOf(input.readUTF())
                BiometricSlot(bioIv, bioCiphertext, bioLevel)
            } else {
                null
            }

            val recordNonce = readBytes(input)
            val recordCiphertext = readBytes(input)

            return VaultFileData(
                version = version,
                walletId = walletId,
                recordType = recordType,
                argon2Params = argon2Params,
                passcodeSlot = passcodeSlot,
                biometricSlot = biometricSlot,
                recordNonce = recordNonce,
                recordCiphertext = recordCiphertext,
            )
        }
    }

    private fun writeBytes(out: DataOutputStream, bytes: ByteArray) {
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun readBytes(input: DataInputStream): ByteArray {
        val len = input.readInt()
        require(len in 0..MAX_BLOB_BYTES) { "Invalid vault field length: $len" }
        return ByteArray(len).also { input.readFully(it) }
    }
}

object AtomicFileStore {

    fun writeAtomic(target: File, content: ByteArray) {
        val parent = target.parentFile ?: error("Target file must have a parent directory")
        if (!parent.exists()) {
            parent.mkdirs()
        }
        val tmp = File(parent, "${target.name}.tmp")
        FileOutputStream(tmp).use { fos ->
            fos.write(content)
            fos.flush()
            fos.fd.sync()
        }
        try {
            Files.move(
                tmp.toPath(),
                target.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
        } catch (_: Throwable) {
            Files.move(
                tmp.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
    }
}
