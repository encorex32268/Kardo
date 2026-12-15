---
name: android-module-structure
description: Module layout, dependency rules, Gradle convention plugins, and Jetpack Compose setup for native Android projects. Use this skill whenever setting up a new Android project, deciding where a new module should live, asking "how should I structure this", creating a new feature module, adding a core submodule, configuring Gradle convention plugins, working with version catalogs, setting up build-logic, configuring Jetpack Compose, or making any decision about project-level architecture. Trigger on phrases like "set up the project", "add a module", "create a feature", "how should I structure", "project structure", "convention plugin", "build-logic", "where does X live", "Android module", or "Compose setup".
---

# Android Module Structure

## Core Philosophy

- **Feature-layered modularization**: split by feature first, then by layer within each feature.
- **Clean Architecture layers**: `presentation` → `domain` ← `data`. Domain is innermost and depends on nothing.
- **Code lives in a feature module unless it is needed by more than one feature** — then it moves to the appropriate `core` submodule.
- Features **never depend on each other**. Cross-feature shared data belongs in `core:domain` (domain models) or `core:presentation` (shared composables/UI logic), not in the owning feature.

---

## Module Layout

```
:app                            ← Android application module (Activity, Application, manifest, Google Services, NavHost, Koin)
:build-logic                    ← Gradle convention plugins
:core:domain                    ← Shared domain models, repository interfaces, error types, Result (pure JVM)
:core:data                      ← Shared data logic, Ktor HttpClient factory, DataStore
:core:presentation              ← Shared UI utilities (ObserveAsEvents, UiText, permissions, etc.)
:core:designsystem              ← Reusable Compose components, colors, theme, typography, icons, Coil
:feature:<name>:domain          ← Feature-specific domain models, repo interfaces, error types (pure JVM)
:feature:<name>:data            ← Repo implementations, DTOs, mappers
:feature:<name>:presentation    ← ViewModel, screen composables, state, actions, events
:feature:<name>:database        ← Feature-scoped Room DB (if only this feature needs it)
```

**Database modules**: Use `:core:database` for a shared database accessed by multiple features. Use `:feature:<name>:database` when only one feature owns the database. The database module contains the `@Database` class, entity definitions, DAOs, and migrations.

For standalone, self-contained concerns that involve meaningful complexity (multiple classes, configuration, or a non-trivial API surface), create a dedicated module under `:core` (e.g., `:core:location`, `:core:analytics`). Do not create a separate module for a single class or a trivial utility — that belongs in an existing `core` module instead.

---

## Dependency Rules

| Layer | May depend on |
|---|---|
| `presentation` | `domain` (own feature), `core:domain`, `core:presentation`, `core:designsystem` |
| `data` | `domain` (own feature), `core:domain`, `core:data` |
| `domain` | `core:domain` only — never `data` or `presentation` |
| `database` | `core:data` (for shared DB utilities), `core:domain` |
| `:app` | everything (wires all modules, navigation, DI) |

**Every** layer and module may access `core:domain`.

---

## Convention Plugin Architecture

Convention plugins eliminate boilerplate from module build files. They are layered:

```
jvm.library                  ← Pure Kotlin/JVM + serialization + kotlin-test (for :domain modules)
android.library              ← Base: Android Library + Kotlin + serialization + desugaring + kotlin-test
    └── android.library.compose  ← Adds: Jetpack Compose + Compose BOM + debugImplementation tooling
        └── android.feature      ← Adds: Koin + Navigation + Lifecycle + auto-depends core:presentation & core:designsystem
```

Additional standalone plugins:
- `android.application` — Android app module config (applicationId, SDK versions, build types)
- `android.application.compose` — Android app + Compose (BOM, debugImplementation tooling)
- `android.room` — Room + KSP

### Which plugin to apply per module type

| Module | Convention plugin(s) |
|---|---|
| `core:domain` | `jvm.library` |
| `core:data` | `android.library` |
| `core:presentation` | `android.library.compose` |
| `core:designsystem` | `android.library.compose` |
| `feature:<name>:domain` | `jvm.library` |
| `feature:<name>:data` | `android.library` |
| `feature:<name>:presentation` | `android.feature` |
| `feature:<name>:database` | `android.library` + `android.room` |
| `:app` | `android.application.compose` |

---

## Compose Previews

Both `android.library.compose` and `android.application.compose` add `androidx-compose-ui-tooling` and `androidx-compose-ui-tooling-preview` using `debugImplementation`. `@Preview` annotations render natively in Android Studio across all Compose modules without extra configuration.

---

## Test Source Sets

All unit tests are written in `src/test/kotlin` (JVM host tests) and device/instrumented tests in `src/androidTest/kotlin` (see **android-unit-testing**, **android-integration-testing**, **android-ui-testing**).

| Source set | Contains | Task |
|---|---|---|
| `src/test/kotlin` | Unit tests (pure JVM) | `testDebugUnitTest` (Android modules) / `test` (JVM modules) |
| `src/androidTest/kotlin` | Instrumented & UI tests | `connectedDebugAndroidTest` |

---

## Build-Logic Infrastructure

The `:build-logic` module is an included build that contains all convention plugins.

### build-logic/settings.gradle.kts
```kotlin
rootProject.name = "build-logic"

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

include(":convention")
```

### build-logic/gradle.properties
```properties
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configureondemand=true
```

### build-logic/convention/build.gradle.kts

Convention plugins need Gradle plugin artifacts on the compile classpath. These are declared as `compileOnly` dependencies using `-gradlePlugin` library aliases in the version catalog.

```kotlin
plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.androidx.room.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "com.<company>.convention.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidApplicationCompose") {
            id = "com.<company>.convention.android.application.compose"
            implementationClass = "AndroidApplicationComposeConventionPlugin"
        }
        register("jvmLibrary") {
            id = "com.<company>.convention.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
        register("androidLibrary") {
            id = "com.<company>.convention.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidLibraryCompose") {
            id = "com.<company>.convention.android.library.compose"
            implementationClass = "AndroidLibraryComposeConventionPlugin"
        }
        register("androidFeature") {
            id = "com.<company>.convention.android.feature"
            implementationClass = "AndroidFeatureConventionPlugin"
        }
        register("androidRoom") {
            id = "com.<company>.convention.android.room"
            implementationClass = "AndroidRoomConventionPlugin"
        }
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain(17)
}

validatePlugins {
    enableStricterValidation = true
    failOnWarning = true
}
```

The version catalog needs these library entries for the Gradle plugin artifacts:

```toml
[libraries]
android-gradlePlugin = { group = "com.android.tools.build", name = "gradle", version.ref = "agp" }
kotlin-gradlePlugin = { module = "org.jetbrains.kotlin:kotlin-gradle-plugin", version.ref = "kotlin" }
compose-gradlePlugin = { group = "org.jetbrains.kotlin", name = "compose-compiler-gradle-plugin", version.ref = "kotlin" }
ksp-gradlePlugin = { group = "com.google.devtools.ksp", name = "com.google.devtools.ksp.gradle.plugin", version.ref = "ksp" }
androidx-room-gradle-plugin = { module = "androidx.room:room-gradle-plugin", version.ref = "room" }
```

---

## Convention Plugin Source Code

### Helper: ProjectExt.kt

```kotlin
package com.<company>.convention

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")
```

### Helper: PathUtil.kt

```kotlin
package com.<company>.convention

import org.gradle.api.Project

fun Project.pathToPackageName(): String {
    val relativePackageName = path
        .replace(':', '.')
        .lowercase()
    return "com.<company>$relativePackageName"
}

fun Project.pathToResourcePrefix(): String {
    return path
        .replace(':', '_')
        .lowercase()
        .drop(1) + "_"
}
```

### Helper: KotlinAndroid.kt

```kotlin
package com.<company>.convention

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

internal fun Project.configureKotlinAndroid(
    commonExtension: CommonExtension<*, *, *, *, *, *>
) {
    commonExtension.apply {
        compileSdk = libs.findVersion("projectCompileSdkVersion").get().toString().toInt()
        defaultConfig.minSdk = libs.findVersion("projectMinSdkVersion").get().toString().toInt()

        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
            isCoreLibraryDesugaringEnabled = true
        }
    }

    configureKotlin()

    dependencies {
        "coreLibraryDesugaring"(libs.findLibrary("android-desugarJdkLibs").get())
    }
}

internal fun Project.configureKotlin() {
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            freeCompilerArgs.add("-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi")
            freeCompilerArgs.add("-opt-in=kotlin.time.ExperimentalTime")
        }
    }
}
```

### Helper: AndroidCompose.kt

```kotlin
package com.<company>.convention

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

internal fun Project.configureAndroidCompose(
    commonExtension: CommonExtension<*, *, *, *, *, *>
) {
    commonExtension.apply {
        buildFeatures {
            compose = true
        }
    }

    dependencies {
        val bom = libs.findLibrary("androidx-compose-bom").get()
        "implementation"(platform(bom))
        "androidTestImplementation"(platform(bom))
        "implementation"(libs.findLibrary("androidx-compose-ui").get())
        "implementation"(libs.findLibrary("androidx-compose-foundation").get())
        "implementation"(libs.findLibrary("androidx-compose-material3").get())
        "implementation"(libs.findLibrary("androidx-compose-material-icons-core").get())
        "debugImplementation"(libs.findLibrary("androidx-compose-ui-tooling-preview").get())
        "debugImplementation"(libs.findLibrary("androidx-compose-ui-tooling").get())
    }
}
```

### Plugin: AndroidApplicationConventionPlugin

```kotlin
import com.android.build.api.dsl.ApplicationExtension
import com.<company>.convention.configureKotlinAndroid
import com.<company>.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.android.application")
                apply("org.jetbrains.kotlin.android")
                apply("org.jetbrains.kotlin.plugin.serialization")
            }

            extensions.configure<ApplicationExtension> {
                namespace = "com.<company>.appname"

                defaultConfig {
                    applicationId = libs.findVersion("projectApplicationId").get().toString()
                    targetSdk = libs.findVersion("projectTargetSdkVersion").get().toString().toInt()
                    versionCode = libs.findVersion("projectVersionCode").get().toString().toInt()
                    versionName = libs.findVersion("projectVersionName").get().toString()
                }
                packaging {
                    resources {
                        excludes += "/META-INF/{AL2.0,LGPL2.1}"
                    }
                }
                buildTypes {
                    getByName("release") {
                        isMinifyEnabled = false
                    }
                }

                configureKotlinAndroid(this)
            }
        }
    }
}
```

### Plugin: AndroidApplicationComposeConventionPlugin

```kotlin
import com.android.build.api.dsl.ApplicationExtension
import com.<company>.convention.configureAndroidCompose
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

class AndroidApplicationComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.<company>.convention.android.application")
                apply("org.jetbrains.kotlin.plugin.compose")
            }

            val extension = extensions.getByType<ApplicationExtension>()
            configureAndroidCompose(extension)
        }
    }
}
```

### Plugin: JvmLibraryConventionPlugin

The base plugin for pure Kotlin/JVM modules (such as `:core:domain` and `:feature:<name>:domain`).

```kotlin
import com.<company>.convention.configureKotlin
import com.<company>.convention.libs
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("org.jetbrains.kotlin.jvm")
                apply("org.jetbrains.kotlin.plugin.serialization")
            }

            extensions.configure<JavaPluginExtension> {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }

            configureKotlin()

            dependencies {
                "implementation"(libs.findLibrary("kotlinx-serialization-json").get())
                "testImplementation"(libs.findLibrary("kotlin-test").get())
            }
        }
    }
}
```

### Plugin: AndroidLibraryConventionPlugin

The base plugin for Android library modules without Compose (such as `:core:data`, `:feature:<name>:data`, `:feature:<name>:database`).

```kotlin
import com.android.build.gradle.LibraryExtension
import com.<company>.convention.configureKotlinAndroid
import com.<company>.convention.libs
import com.<company>.convention.pathToPackageName
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.android.library")
                apply("org.jetbrains.kotlin.android")
                apply("org.jetbrains.kotlin.plugin.serialization")
            }

            extensions.configure<LibraryExtension> {
                namespace = pathToPackageName()
                configureKotlinAndroid(this)

                defaultConfig {
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }
            }

            dependencies {
                "implementation"(libs.findLibrary("kotlinx-serialization-json").get())
                "testImplementation"(libs.findLibrary("kotlin-test").get())
            }
        }
    }
}
```

### Plugin: AndroidLibraryComposeConventionPlugin

Extends `android.library` with Jetpack Compose.

```kotlin
import com.android.build.gradle.LibraryExtension
import com.<company>.convention.configureAndroidCompose
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

class AndroidLibraryComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.<company>.convention.android.library")
                apply("org.jetbrains.kotlin.plugin.compose")
            }

            val extension = extensions.getByType<LibraryExtension>()
            configureAndroidCompose(extension)
        }
    }
}
```

### Plugin: AndroidFeatureConventionPlugin

Extends `android.library.compose` with presentation-layer dependencies: Koin, Navigation, Lifecycle, SavedStateHandle. Auto-depends on `:core:presentation` and `:core:designsystem`.

```kotlin
import com.<company>.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.<company>.convention.android.library.compose")
            }

            dependencies {
                "implementation"(project(":core:presentation"))
                "implementation"(project(":core:designsystem"))

                "implementation"(platform(libs.findLibrary("koin-bom").get()))
                "implementation"(libs.findLibrary("koin-android").get())
                "implementation"(libs.findLibrary("koin-androidx-compose").get())

                "implementation"(libs.findLibrary("androidx-lifecycle-viewmodel-compose").get())
                "implementation"(libs.findLibrary("androidx-lifecycle-runtime-compose").get())
                "implementation"(libs.findLibrary("androidx-lifecycle-viewmodel-savedstate").get())
                "implementation"(libs.findLibrary("androidx-navigation-compose").get())
            }
        }
    }
}
```

### Plugin: AndroidRoomConventionPlugin

```kotlin
import androidx.room.gradle.RoomExtension
import com.<company>.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("com.google.devtools.ksp")
                apply("androidx.room")
            }

            extensions.configure<RoomExtension> {
                schemaDirectory("$projectDir/schemas")
            }

            dependencies {
                "api"(libs.findLibrary("androidx-room-runtime").get())
                "implementation"(libs.findLibrary("androidx-room-ktx").get())
                "ksp"(libs.findLibrary("androidx-room-compiler").get())
            }
        }
    }
}
```

---

## Secrets & BuildConfig

Read API keys and environment URLs from `local.properties` using standard Android `BuildConfig` in `:core:data` or `:feature:<name>:data`:

```kotlin
android {
    buildFeatures {
        buildConfig = true
    }
    defaultConfig {
        val apiKey = gradleLocalProperties(rootDir, providers)
            .getProperty("API_KEY") ?: ""
        buildConfigField("String", "API_KEY", "\"$apiKey\"")
    }
}
```

---

## Version Catalog Conventions

Store all versions, dependencies, and plugin references in `gradle/libs.versions.toml`. No hardcoded versions in build files.

**Project config as version entries**:
```toml
[versions]
projectApplicationId = "com.<company>.appname"
projectVersionName = "1.0"
projectMinSdkVersion = "26"
projectTargetSdkVersion = "36"
projectCompileSdkVersion = "36"
projectVersionCode = "1"
```

**Convention plugin IDs** in the `[plugins]` section with `version = "unspecified"`:
```toml
[plugins]
convention-android-application = { id = "com.<company>.convention.android.application", version = "unspecified" }
convention-android-application-compose = { id = "com.<company>.convention.android.application.compose", version = "unspecified" }
convention-jvm-library = { id = "com.<company>.convention.jvm.library", version = "unspecified" }
convention-android-library = { id = "com.<company>.convention.android.library", version = "unspecified" }
convention-android-library-compose = { id = "com.<company>.convention.android.library.compose", version = "unspecified" }
convention-android-feature = { id = "com.<company>.convention.android.feature", version = "unspecified" }
convention-android-room = { id = "com.<company>.convention.android.room", version = "unspecified" }
```

**Dependency bundles** for common groups:
```toml
[bundles]
koin = ["koin-core", "koin-android", "koin-androidx-compose"]
ktor = ["ktor-client-core", "ktor-client-okhttp", "ktor-client-content-negotiation", "ktor-serialization-kotlinx-json", "ktor-client-auth", "ktor-client-logging"]
```

---

## Root-Level Build Files

### settings.gradle.kts
```kotlin
rootProject.name = "AppName"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":app")
include(":core:domain")
include(":core:data")
include(":core:presentation")
include(":core:designsystem")
// include feature modules...
```

### build.gradle.kts (root)

All plugins declared with `apply false` to load them once in the root classloader:
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.google.services) apply false
}
```

### gradle.properties
```properties
kotlin.code.style=official
kotlin.daemon.jvmargs=-Xmx3072M
org.gradle.jvmargs=-Xmx4096M -Dfile.encoding=UTF-8
org.gradle.configuration-cache=true
org.gradle.caching=true
android.nonTransitiveRClass=true
android.useAndroidX=true
```

---

## Example Module Build Files

After convention plugins are applied, individual module build files are minimal:

### core/domain/build.gradle.kts (jvm.library)
```kotlin
plugins {
    alias(libs.plugins.convention.jvm.library)
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
}
```

### core/presentation/build.gradle.kts (android.library.compose)
```kotlin
plugins {
    alias(libs.plugins.convention.android.library.compose)
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.bundles.koin)
}
```

### feature/auth/presentation/build.gradle.kts (android.feature)
```kotlin
plugins {
    alias(libs.plugins.convention.android.feature)
}

dependencies {
    implementation(projects.feature.auth.domain)
    implementation(projects.core.domain)
}
```

### feature/chat/data/build.gradle.kts (android.library)
```kotlin
plugins {
    alias(libs.plugins.convention.android.library)
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.domain)
    implementation(projects.feature.chat.domain)
    implementation(libs.bundles.ktor)
    implementation(libs.koin.android)
}
```

### feature/chat/database/build.gradle.kts (android.library + android.room)
```kotlin
plugins {
    alias(libs.plugins.convention.android.library)
    alias(libs.plugins.convention.android.room)
}

dependencies {
    implementation(projects.core.data)
}
```

---

## Key Libraries

| Concern | Library |
|---|---|
| DI | Koin (`koin-android`, `koin-androidx-compose`) |
| Networking | Ktor Client (`ktor-client-okhttp`) |
| Local DB | Room (`androidx.room`) |
| Preferences | DataStore (`androidx.datastore:datastore-preferences`) |
| Navigation | Jetpack Compose Navigation (`androidx.navigation:navigation-compose`, type-safe) |
| Serialization | KotlinX Serialization (Ktor + Nav routes) |
| Image loading | Coil |
| Logging | Timber / Kermit |
| Async | Coroutines + Flow |
| Adaptive layouts | Material3 Adaptive (`androidx.compose.material3.adaptive`) |
| Secrets | `BuildConfig` (reads from `local.properties`) |
| Background tasks | WorkManager — see **android-background** skill |
| Testing | `kotlin.test`, Turbine, AssertK, `kotlinx-coroutines-test` — see **android-unit-testing** / **android-integration-testing** |
| UI testing | `createComposeRule` / `createAndroidComposeRule` — see **android-ui-testing** |
| Coverage | Kover — see **android-kover-setup** |

---

## Checklist: Adding a New Feature Module

- [ ] Create `:feature:<name>:domain`, `:feature:<name>:data`, `:feature:<name>:presentation` modules
- [ ] Apply `convention.jvm.library` to domain, `convention.android.library` to data, `convention.android.feature` to presentation
- [ ] Add modules to `settings.gradle.kts`
- [ ] Verify no cross-feature dependencies are introduced
- [ ] If logic is shared across 2+ features, extract to the appropriate `core` submodule
- [ ] If the feature needs a local DB, create `:feature:<name>:database` with `convention.android.library` + `convention.android.room`
- [ ] Wire module in `:app` (add dependency + navigation + DI module)
