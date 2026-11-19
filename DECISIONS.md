# 决策记录

## D-001 AGP 9.0 内置 Kotlin
- 背景：AGP 9.0 注册了 `kotlin` 扩展，再 apply `org.jetbrains.kotlin.android` 会报 `Cannot add extension with name 'kotlin'`。
- 决策：不 apply Kotlin Android 插件；Compose 编译仍 apply `org.jetbrains.kotlin.plugin.compose:2.2.10`。
- 影响：`kotlin { compilerOptions { jvmTarget } }` 仍可用（AGP 内置 Kotlin 提供该扩展）。

## D-002 Compose BOM 2026.05.01（不是最新）
- 背景：最新稳定 BOM `2026.09.00`（Compose 1.12.1）的 AAR metadata 要求 **AGP 9.1.0+**；执行书禁止升级 AGP。
- 决策：按执行书附录 C 第 9 条降一档，使用 BOM `2026.05.01`（Compose UI 1.11.2、material3 1.4.0），编译通过。
- 记录：`2026.09.00` / `2026.06.01` 均不可用（需 AGP 9.1）；`2026.05.01` 为当前可用最高稳定 BOM。

## D-003 core-ktx 1.17.0
- 背景：`androidx.core:core-ktx:1.19.1` 要求 AGP 9.1.0+。
- 决策：降至 `1.17.0`（AGP 9.0 兼容）。

## D-004 项目级 Gradle 代理
- 背景：本机 Windows 系统代理 `127.0.0.1:7897`，Gradle 的 JVM 不读系统代理；直连 Google Maven 大文件被限速到 ~1.6 KB/s。
- 决策：在项目 `gradle.properties` 写入 `systemProp.http(s).proxyHost/Port`（只影响本项目，不改全局 `~/.gradle`）。
- 恢复条件：若代理端口变化或不需要代理，删掉这 5 行即可。

## D-005 Tab 图标使用本地 vector drawable
- 背景：`material-icons-core` 未列入依赖白名单。
- 决策：4 个 Tab 图标放 `res/drawable/ic_tab_*.xml`，零新增依赖。

## D-006 AGP 9 内置 Kotlin 下启用 KSP
- 背景：KSP 通过 `kotlin.sourceSets` 注入生成目录，AGP 9 内置 Kotlin 默认禁止。
- 决策：在项目 `gradle.properties` 设 `android.disallowKotlinSourceSets=false`（AGP 错误信息给出的官方开关），KSP 2.2.10-2.0.2 正常工作。
