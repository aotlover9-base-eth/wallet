package app.wallet.data

import app.wallet.core.common.AppResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalWalletMetadataStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun metadataStore_persistsPublicFlagsAndClearsCleanly() = runBlocking {
        val store = LocalWalletMetadataStore(File(tempFolder.root, "wallet_meta.bin"))
        assertFalse((store.hasWallet() as AppResult.Success).value)

        store.setBackupVerified("w1", false)
        store.setBackupPendingWarning(true)

        assertTrue((store.hasWallet() as AppResult.Success).value)
        assertTrue((store.isBackupPendingWarning() as AppResult.Success).value)

        store.clearAll()
        assertFalse((store.hasWallet() as AppResult.Success).value)
    }
}
