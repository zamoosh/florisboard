# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

FlorisBoard is an Android keyboard (IME), written in Kotlin and Jetpack Compose, minSdk 26.

## Upstream AI policy

`AI_POLICY.md` forbids AI-generated code, commit messages, PR text, docs and code comments in contributions to upstream `florisboard/florisboard`. AI is allowed there only as a research tool. If work is intended for an upstream PR, tell the user about this before writing code.

## Commands

Requires JDK 17+, the Android SDK + NDK, CMake, Clang and Rust via `rustup`. Exact NDK/CMake/build-tools/Rust versions are in `gradle/tools.versions.toml`; library versions are in `gradle/libs.versions.toml`.

The SDK and NDK (`ANDROID_HOME` or `local.properties`) are needed for every Gradle task, even `:lib:kotlin:test`, because all modules are configured. Gradle ignores the shell's proxy variables; behind a proxy, pass `-Dhttps.proxyHost`/`-Dhttps.proxyPort`.

```bash
./gradlew assembleDebug                 # what CI builds -> app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug                  # installs as dev.patrickgold.florisboard.debug
./gradlew :app:lintDebug                # Android lint, baseline in app/lint.xml

# Unit tests (CI does not run them, so run them locally)
./gradlew :app:testDebugUnitTest
./gradlew :lib:kotlin:test
./gradlew :lib:snygg:testAndroidHostTest

# Single test class
./gradlew :app:testDebugUnitTest --tests "dev.patrickgold.florisboard.ime.window.ImeWindowControllerTest"
```

Tests in `:app` and `:lib:kotlin` are Kotest specs (`FunSpec`, property tests); `:lib:snygg` uses `kotlin.test`.

## Modules

- `:app`: the IME service, the settings app and all controllers.
- `:lib:snygg`: the theming engine (Kotlin Multiplatform): JSON stylesheets, selectors and `Snygg*` composables.
- `:lib:kotlin`, `:lib:android`, `:lib:compose`: shared helpers.
- `:lib:native`: JNI bridge. CMake (`lib/native/src/main/rust/CMakeLists.txt`) invokes cargo; the crates live in `libnative/`. Currently only a dummy function.
- `benchmark/` exists but is commented out in `settings.gradle.kts`.

## Architecture

Paths below are relative to `app/src/main/kotlin/dev/patrickgold/florisboard/`.

**Two entry points, one process.** `FlorisImeService` hosts the keyboard and `app/FlorisAppActivity` hosts the settings UI (navigation in `app/Routes.kt`). `FlorisApplication` creates the shared controllers. Newer ones (`StorageController`, `ExtensionController`, `ImeController`, `ThemeController`) take constructor dependencies, expose `StateFlow`s, and reach composables through `Local*Controller` composition locals. Older ones (`NlpManager`, `SubtypeManager`, `ClipboardManager`) are lazy and accessed via `Context` extensions such as `context.nlpManager()`.

**Keyboard core (`ime/keyboard3/`), built on the external `org.k3lp` library.** k3lp compiles keyboard XML to a `K3Model` and provides the input method runtime.

- `ImeController` extends `K3InputMethod`. All state is one immutable `ImeState` (model, editor, content, active layer, flags), changed only inside `updateState { state = state.copy(...) }`, or `updateStateBlocking` from non-suspending code.
- Keys and buttons emit either text or a `K3Descriptor`. FlorisBoard's own actions are declared in `ImeActions` and handled in `ImeController.emitDescriptor`; a new action needs both.
- `ImeEditor` wraps the `InputConnection`. After each edit, `ImeController` pushes the content it expects to `expectedContentQueue`, so that `handleUpdateSelection` can tell its own edits from external cursor changes. Editing code that skips this causes needless re-queries or stale content.
- Raw editors, web fields and newline boundaries fall back to sending key events. Check these cases when changing backspace, delete or enter.
- Rendering: `K3Model` + `TouchModelOptions` (from prefs) -> `TouchModel` (`touch/`, cached in `TouchModelCache`) -> `ui/ImeKeyboardBox`, with gestures handled by `interaction/PointerTracker`.

**Migration in progress.** The keyboard3 code replaced an older layout engine, and leftovers remain:

- `extension/Loader.kt` is a placeholder that always loads the bundled `qwertz.xml`; subtype switching actions are TODO stubs.
- `TextKeyboardLayout.kt`, `StatisticalGlideTypingClassifier.kt`, `SwipeGesture.kt`, `LanguagePackExtension.kt` and `HanShapeBasedLanguageProvider.kt` have their whole body commented out, so glide typing does not work. `SubtypeEditorScreen` is an empty stub.
- The JSON layouts in `app/src/main/assets/ime/keyboard/` belong to the old engine. Editing them does not change the keyboard; the live layout files are in `app/src/main/assets/extensions/org.florisboard.k3.foundation/`.

**Window (`ime/window/`).** The IME draws in a full-size root window. `ImeWindowController` derives an `ImeWindowSpec` (fixed or floating, size, position, key margins) from the root insets and per-form-factor prefs. The layout direction is forced to LTR there; wrap UI that must follow the real direction in `ProvideActualLayoutDirection`.

**Storage and extensions.** Files are addressed with `FlorisRef` (assets, cache, internal, content URIs) and accessed through `Storage`, not `java.io.File`. The service is direct-boot aware: before the user unlocks the device, internal and cache storage are unavailable and preferences are not loaded, and `StorageController` emits a new `Storage` on unlock. `ExtensionController` serializes import, delete, backup and restore through one event channel and indexes bundled (`assets/extensions/`) and user extensions, which are zipped as `.flex` files.

**Theming.** `ThemeController` picks the active stylesheet and `FlorisImeTheme` applies it. IME UI should use `Snygg*` composables with element names from `FlorisImeUi`, not hard-coded Material styling. The base style is `FlorisImeThemeBaseStyle`. This is separate from the settings app theme in `app/apptheme/`.

**Preferences (`app/AppPrefs.kt`).** JetPref model, accessed with `val prefs by FlorisPreferenceStore`. When renaming a key or changing its type, add a rule to the `migrate` function in the same file. `NoBackupPreferenceStore` holds values excluded from backups.

## Rules specific to this repo

- Only edit `app/src/main/res/values/strings.xml`. The translated `values-*/strings.xml` files are managed by Crowdin, and CI rejects PRs that touch them.
- `lib/snygg/schemas/stylesheet.schema.json` is generated: compiling `:lib:snygg` runs `generateJsonSchema`. Do not edit it by hand.
- Room schemas are exported to `app/schemas/`; commit the new one when a database version changes.
- The obtainium link section in `README.md` is generated by `fastlane/update-readme.sh`.
- New source files need the Apache 2.0 license header used throughout the repo.
