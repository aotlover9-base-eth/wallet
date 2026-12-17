package app.wallet.buildlogic

import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

class ModuleBoundaryPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.tasks.register("checkModuleBoundaries") {
            group = "verification"
            description = "Verifies ROADMAP.md §7.1 and §8 module dependency boundaries."

            doLast {
                val projectDeps = mutableMapOf<String, Set<String>>()
                val externalDeps = mutableMapOf<String, Set<String>>()
                val appliedPlugins = mutableMapOf<String, Set<String>>()

                target.subprojects.forEach { sub ->
                    val path = sub.path
                    val projSet = mutableSetOf<String>()
                    val extSet = mutableSetOf<String>()

                    sub.configurations.forEach { cfg ->
                        cfg.dependencies.forEach { dep ->
                            if (dep is ProjectDependency) {
                                if (dep.path != path) {
                                    projSet += dep.path
                                }
                            } else if (dep.group != null) {
                                extSet += "${dep.group}:${dep.name}"
                            }
                        }
                    }

                    val plugins = mutableSetOf<String>()
                    listOf(
                        "com.android.application",
                        "com.android.library",
                        "org.jetbrains.kotlin.jvm",
                        "org.jetbrains.kotlin.android",
                    ).forEach { id ->
                        if (sub.pluginManager.hasPlugin(id)) plugins += id
                    }

                    projectDeps[path] = projSet
                    externalDeps[path] = extSet
                    appliedPlugins[path] = plugins
                }

                val violations = ModuleBoundaryRules.validate(
                    projectDeps = projectDeps,
                    externalDeps = externalDeps,
                    appliedPlugins = appliedPlugins,
                )

                if (violations.isNotEmpty()) {
                    throw GradleException(
                        "Module boundary violations detected:\n" +
                            violations.joinToString(separator = "\n") { " - $it" },
                    )
                }

                logger.lifecycle("checkModuleBoundaries: ${projectDeps.size} modules verified with 0 violations.")
            }
        }
    }
}
