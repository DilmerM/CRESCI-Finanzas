pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "CRESCI Finanzas"

// ── Application shell ─────────────────────────────────────────────────────────
include(":app")

// ── Core modules ──────────────────────────────────────────────────────────────
include(":core:model")
include(":core:domain")
include(":core:data")
include(":core:database")
include(":core:network")
include(":core:sync")
include(":core:media")
include(":core:designsystem")
include(":core:ui")

// ── Feature modules ───────────────────────────────────────────────────────────
include(":feature:auth")
include(":feature:caja")
include(":feature:fiados")
include(":feature:reportes")
include(":feature:inventario")
include(":feature:proveedores")
include(":feature:asistente")
