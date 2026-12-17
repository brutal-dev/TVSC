// Root build: versões fixadas na Etapa 3/4.
// AGP 8.13.0 exige Gradle <= 9.5 (wrapper gerado para 9.5); Kotlin 2.2.0 verificado p/ Gradle >= 8.14.
plugins {
    id("com.android.application") version "8.13.0" apply false
    id("org.jetbrains.kotlin.android") version "2.2.0" apply false
    id("org.jetbrains.kotlin.jvm") version "2.2.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.0" apply false
}