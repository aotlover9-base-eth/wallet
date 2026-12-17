package app.wallet.buildlogic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleBoundaryRulesTest {

    @Test
    fun validGraph_producesNoViolations() {
        val violations = ModuleBoundaryRules.validate(
            projectDeps = mapOf(
                ":core:common" to emptySet(),
                ":blockchain:core" to setOf(":core:common"),
                ":domain" to setOf(":core:common", ":blockchain:core"),
                ":data" to setOf(":core:common", ":domain", ":core:network"),
                ":feature:send" to setOf(":core:common", ":core:designsystem", ":core:ui", ":domain"),
                ":app" to setOf(":feature:send", ":data", ":blockchain:signing"),
            ),
            appliedPlugins = mapOf(
                ":domain" to setOf("org.jetbrains.kotlin.jvm"),
                ":blockchain:core" to setOf("org.jetbrains.kotlin.jvm"),
            ),
            externalDeps = mapOf(
                ":blockchain:signing" to setOf("com.trustwallet:wallet-core"),
            ),
        )
        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun featureDependingOnFeature_isRejected() {
        val violations = ModuleBoundaryRules.validate(
            projectDeps = mapOf(":feature:send" to setOf(":feature:wallet")),
        )
        assertTrue(violations.any { it.contains(":feature:send") && it.contains(":feature:wallet") })
    }

    @Test
    fun domainDependingOnDataOrAndroid_isRejected() {
        val violations = ModuleBoundaryRules.validate(
            projectDeps = mapOf(":domain" to setOf(":data")),
            appliedPlugins = mapOf(":domain" to setOf("com.android.library")),
            externalDeps = mapOf(":domain" to setOf("androidx.room:room-runtime")),
        )
        assertEquals(3, violations.size)
    }

    @Test
    fun dataDependingOnSecurityOrSigning_isRejected() {
        val violations = ModuleBoundaryRules.validate(
            projectDeps = mapOf(":data" to setOf(":core:security", ":blockchain:signing")),
        )
        assertEquals(2, violations.size)
    }

    @Test
    fun walletCoreOutsideSigning_isRejected() {
        val violations = ModuleBoundaryRules.validate(
            projectDeps = emptyMap(),
            externalDeps = mapOf(":app" to setOf("com.trustwallet:wallet-core")),
        )
        assertEquals(1, violations.size)
    }
}
