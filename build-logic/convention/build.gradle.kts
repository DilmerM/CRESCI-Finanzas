import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "com.cresci.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    compileOnly(libs.plugins.android.application.get().let { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version}" })
    compileOnly(libs.plugins.android.library.get().let   { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version}" })
    compileOnly(libs.plugins.kotlin.android.get().let    { "org.jetbrains.kotlin:kotlin-gradle-plugin:${it.version}" })
    compileOnly(libs.plugins.ksp.get().let               { "com.google.devtools.ksp:com.google.devtools.ksp.gradle.plugin:${it.version}" })
}

gradlePlugin {
    plugins {
        // Android application shell
        register("cresciApplication") {
            id = "cresci.android.application"
            implementationClass = "CresciApplicationConventionPlugin"
        }
        // Android library — no Compose
        register("cresciLibrary") {
            id = "cresci.android.library"
            implementationClass = "CresciLibraryConventionPlugin"
        }
        // Android library + Compose
        register("cresciLibraryCompose") {
            id = "cresci.android.library.compose"
            implementationClass = "CresciLibraryComposeConventionPlugin"
        }
        // Pure Kotlin/JVM module (model, domain)
        register("cresciKotlinJvm") {
            id = "cresci.kotlin.jvm"
            implementationClass = "CresciKotlinJvmConventionPlugin"
        }
        // Feature module (library + compose + viewmodel)
        register("cresciFeature") {
            id = "cresci.android.feature"
            implementationClass = "CresciFeatureConventionPlugin"
        }
        // Room module
        register("cresciRoom") {
            id = "cresci.android.room"
            implementationClass = "CresciRoomConventionPlugin"
        }
    }
}
