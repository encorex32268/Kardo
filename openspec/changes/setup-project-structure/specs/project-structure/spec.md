# Spec Delta

## Purpose

定義 Kardo 的多模組 Gradle 專案配置、層級與 Feature 相依性邊界、建置 Convention Plugins，以及集中式 Version Catalog 規範。

## ADDED Requirements

### Requirement: Multi-module project layout
建置系統 SHALL 將 Kardo 組織為 `:build-logic:convention`、`:core`（`:core:domain`、`:core:data`、`:core:database`、`:core:presentation`、`:core:designsystem`）、`:feature:barcode`（`:feature:barcode:domain`、`:feature:barcode:data`、`:feature:barcode:presentation`）、`:feature:widget` 與 `:app` 模組。

#### Scenario: 所有模組皆已註冊且可解析建置
- **WHEN** Gradle 評估 `settings.gradle.kts`
- **THEN** `:build-logic` 以 plugin build 形式納入、已啟用 `TYPESAFE_PROJECT_ACCESSORS`，且所有 `:core:*`、`:feature:*` 與 `:app` 子專案皆已納入並可建置

### Requirement: Clean Architecture layer and feature dependency boundaries
每個模組 MUST 強制執行 Clean Architecture 的相依方向，並禁止跨 Feature 相依。

#### Scenario: Domain 模組維持純 JVM 且無外部框架相依
- **WHEN** 設定 `:core:domain` 或 `:feature:barcode:domain` 時
- **THEN** 兩者皆不得相依於 Android SDK、Compose、Room、Koin、data 模組或 presentation 模組，且 `:feature:barcode:domain` 僅能相依於 `:core:domain`

#### Scenario: Feature 模組彼此維持隔離
- **WHEN** `:feature:widget` 或 `:feature:barcode:*` 宣告專案相依性時
- **THEN** `:feature:widget` 僅能相依於 `:core:*` 模組（不得相依於 `:feature:barcode:*`），且 `:feature:barcode:*` 不得相依於 `:feature:widget`

#### Scenario: Presentation 與 Data 層遵守層級邊界
- **WHEN** `:feature:barcode:presentation` 或 `:feature:barcode:data` 宣告專案相依性時
- **THEN** `:feature:barcode:presentation` 僅相依於 `:feature:barcode:domain`、`:core:domain`、`:core:presentation` 與 `:core:designsystem`（不得相依於 `:feature:barcode:data`）；`:feature:barcode:data` 僅相依於 `:feature:barcode:domain`、`:core:domain`、`:core:data` 與 `:core:database`（不得相依於 `presentation`）

### Requirement: Gradle convention plugins compatibility with AGP 9.x
`:build-logic:convention` SHALL 提供適用於 JVM 函式庫、Android 函式庫、Android Compose 函式庫、Android Feature、Android Application 與 Room 的 Convention Plugins，且不得與 AGP 9.x Built-in Kotlin 衝突。

#### Scenario: Android Convention Plugins 正確設定 Built-in Kotlin
- **WHEN** Android 模組套用 `convention.android.application`、`convention.android.application.compose`、`convention.android.library`、`convention.android.library.compose` 或 `convention.android.feature`
- **THEN** Gradle 不會額外套用舊版 `org.jetbrains.kotlin.android` plugin，並設定 `compileSdk = 37`、`minSdk = 24`、Java 17 相容性與 Core Library Desugaring，且編譯時不發生 plugin 衝突錯誤

#### Scenario: Room Convention Plugin 設定 Schema 匯出目錄
- **WHEN** `:core:database` 套用 `convention.android.room`
- **THEN** 自動套用 KSP 與 Room Gradle plugin，並設定該模組專屬的 `schemas` 目錄

### Requirement: Centralized version catalog management
所有相依版本、函式庫座標、Bundles 與 Convention Plugin ID SHALL 宣告於 `gradle/libs.versions.toml`，模組建置腳本中不得寫死版本號。

#### Scenario: 模組建置檔案僅參照 Catalog 別名
- **WHEN** 任一模組的 `build.gradle.kts` 宣告 plugins 或相依套件
- **THEN** 必須透過 `libs.*` 或 `projects.*` 存取子參照，而非使用行內版本字串
