package app.wallet.buildlogic

/**
 * Pure boundary validator encoding ROADMAP.md §7.1 and §8 module rules.
 */
object ModuleBoundaryRules {

    private val featureForbiddenDeps = setOf(
        ":data",
        ":core:database",
        ":core:network",
        ":core:security",
        ":blockchain:signing",
    )

    private val domainAllowedProjects = setOf(
        ":core:common",
        ":blockchain:core",
    )

    private val blockchainCoreAllowedProjects = setOf(
        ":core:common",
    )

    private val dataForbiddenProjects = setOf(
        ":app",
        ":core:security",
        ":blockchain:signing",
    )

    fun validate(
        projectDeps: Map<String, Set<String>>,
        externalDeps: Map<String, Set<String>> = emptyMap(),
        appliedPlugins: Map<String, Set<String>> = emptyMap(),
    ): List<String> {
        val violations = mutableListOf<String>()

        for ((module, deps) in projectDeps) {
            for (dep in deps) {
                if (dep == module) continue
                if (module.startsWith(":feature:")) {
                    if (dep.startsWith(":feature:")) {
                        violations += "$module must not depend on another feature ($dep)"
                    }
                    if (dep in featureForbiddenDeps || dep == ":app") {
                        violations += "$module must not depend on $dep"
                    }
                }

                if (module == ":domain" && dep !in domainAllowedProjects) {
                    violations += ":domain must be pure and may only depend on $domainAllowedProjects, found $dep"
                }

                if (module == ":blockchain:core" && dep !in blockchainCoreAllowedProjects) {
                    violations += ":blockchain:core may only depend on $blockchainCoreAllowedProjects, found $dep"
                }

                if (module.startsWith(":core:") &&
                    (dep.startsWith(":feature:") || dep == ":app" || dep == ":data" ||
                        dep == ":domain" || dep.startsWith(":blockchain:"))
                ) {
                    violations += "$module must not depend on higher-level module $dep"
                }

                if (module == ":data" && (dep in dataForbiddenProjects || dep.startsWith(":feature:"))) {
                    violations += ":data must not depend on $dep"
                }
            }
        }

        for ((module, plugins) in appliedPlugins) {
            if ((module == ":domain" || module == ":blockchain:core") &&
                plugins.any { it.startsWith("com.android.") }
            ) {
                violations += "$module must be pure Kotlin/JVM and must not apply Android plugins"
            }
        }

        for ((module, externals) in externalDeps) {
            if (module == ":domain") {
                externals.filter { ext ->
                    ext.startsWith("androidx.") ||
                        ext.contains("retrofit") ||
                        ext.contains("room") ||
                        ext.contains("wallet.core") ||
                        ext.contains("wallet-core")
                }.forEach { forbidden ->
                    violations += ":domain must not depend on $forbidden"
                }
            }

            if (module != ":blockchain:signing") {
                externals.filter { ext ->
                    ext.contains("wallet.core") || ext.contains("wallet-core")
                }.forEach { forbidden ->
                    violations += "Only :blockchain:signing may depend on Wallet Core ($forbidden found in $module)"
                }
            }
        }

        return violations
    }
}
