# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

This is **Select Swipe Keyboard**, an unofficial fork of the FlorisBoard Android keyboard (IME), based on upstream tag `v0.5.2`. Kotlin and Jetpack Compose, minSdk 26. The Kotlin packages are still `dev.patrickgold.florisboard`; only the application ID is different (`io.github.zamoosh.selectswipe`).

Upstream 0.6 replaced the keyboard engine described here and has no key swipes yet, so its docs and commits often don't apply to this branch. `AI_POLICY.md` is upstream's: it restricts AI-generated text and prohibits AI agents in contributions to `florisboard/florisboard`. Tell the user before preparing anything for upstream.

## Commands

Requires JDK 17, the Android SDK + NDK, CMake, Clang and Rust via `rustup`. Exact versions are in `gradle/tools.versions.toml`; library versions are in `gradle/libs.versions.toml`.

Every Gradle task needs the SDK (`ANDROID_HOME` or `local.properties`), even `:lib:kotlin:test`, because all modules are configured. Gradle ignores the shell's proxy variables; behind a proxy, pass `-Dhttps.proxyHost`/`-Dhttps.proxyPort`.

```bash
./gradlew assembleDebug             # app/build/outputs/apk/debug/app-debug.apk, ID suffix .debug
./gradlew assembleRelease           # R8-optimized; what CI builds
./gradlew :app:lintDebug            # Android lint, baseline in app/lint.xml

./gradlew :app:testDebugUnitTest    # the only tests CI runs
./gradlew :lib:snygg:testDebugUnitTest
./gradlew :lib:kotlin:test

# Single test class
./gradlew :app:testDebugUnitTest --tests "dev.patrickgold.florisboard.ime.text.gestures.SelectionDragTest"
```

Tests use `kotlin.test` on JUnit 5. Judge performance on a release build only: debug builds are unoptimized and log every touch event through Flog.

## CI and releases

`.github/workflows/android.yml` tests and builds on pushes to `main` and `cursor-control-0.5.2`. A tag matching `v*-select-swipe.*` also publishes a public GitHub release with the notes from `.github/release-notes.md`.

- The tag must be `v` + `projectVersionName` from `gradle.properties`, or the build fails. Raise `projectVersionCode` for every release.
- The signing key comes from the repository secrets `SIGNING_KEYSTORE_BASE64` and `SIGNING_PASSWORD`. Without them, branch builds are signed with a throwaway debug key and tag builds fail.
- Empty commits do not start a build, because of the `paths-ignore` filter. Push a real change or re-run the workflow on GitHub.
- Changing the application ID or the signing key breaks updates for everyone who has the app installed.

## Modules

- `:app`: the IME service, the settings app and all managers.
- `:lib:snygg`: the theming engine: JSON stylesheets, selectors and `Snygg*` composables.
- `:lib:kotlin`, `:lib:android`, `:lib:compose`, `:lib:color`: shared helpers.
- `:lib:native`: JNI bridge to the Rust crates in `libnative/`. Currently only a dummy function.
- `benchmark/` exists but is commented out in `settings.gradle.kts`.

## Architecture

Paths below are relative to `app/src/main/kotlin/dev/patrickgold/florisboard/`.

**Two entry points, one process.** `FlorisImeService` hosts the keyboard and `app/FlorisAppActivity` hosts the settings UI (navigation in `app/Routes.kt`). `FlorisApplication` owns the shared managers as lazy singletons, reached through `Context` extensions such as `context.keyboardManager()`. The service is direct-boot aware: until the user unlocks the device, only the extension index is initialized and preferences are not loaded.

**From touch to text.**

1. `ime/text/keyboard/TextKeyboardLayout.kt` queues raw `MotionEvent`s in a channel, and its `TextKeyboardLayoutController` tracks the pointers. It decides between key presses, key swipes (`SwipeGesture.Detector`), glide typing (`GlideTypingGesture.Detector`) and second-finger text selection (`SelectionDrag`).
2. Key presses go to `InputEventDispatcher`, which handles long press and repeat, and calls `KeyboardManager` as the `InputKeyEventReceiver`. `KeyboardManager.onInputKeyUp` maps each `KeyCode` to its action; configurable swipes go through `executeSwipeAction`.
3. `EditorInstance` (on top of `AbstractEditorInstance`) wraps the `InputConnection`; edit text through it.

While a swipe is active, the touch loop drops outdated `ACTION_MOVE` events, so swipe handlers must work from absolute positions, not from the number of events. Glide typing needs every point and is excluded.

**Editor content.** `AbstractEditorInstance` keeps a local copy of the text around the cursor. After each edit it pushes the content it expects to `expectedContentQueue`, so that `handleSelectionUpdate` can tell its own edits from external cursor changes without re-reading text over IPC. Editing code that skips this causes slow re-queries or stale content. `massSelection` suppresses these reads during rapid cursor movement; content then holds only the selection, without text, until it ends. Raw input editors (`isRawInputEditor`) get key events instead of text operations.

**Keyboard state and layouts.** `KeyboardManager.activeState` packs mode, shift state and flags into one `ULong`; wrap multiple changes in `batchEdit` to notify observers once. `LayoutManager` merges the main, modifier and extension layouts of the active `Subtype` into a `TextKeyboard`, cached in `TextKeyboardCache`. The JSON key data contains selectors (case, shift state, input variation, and so on) that are resolved per key by a `ComputingEvaluator`, so a state change recomputes the visible keys.

**NLP (`ime/nlp/`).** `NlpManager` picks the `SpellingProvider` and `SuggestionProvider` configured in the active subtype. Suggestions are recomputed when `activeContentFlow` changes, except during `massSelection`.

**Extensions.** Layouts, composers, currency sets, popup mappings, themes and language packs are all extensions with an `extension.json`: bundled ones in `app/src/main/assets/ime/`, imported ones in internal storage. `ExtensionManager` indexes both; files are addressed with `FlorisRef`. `LANGUAGEPACKS.md` describes language packs.

**Theming.** `ThemeManager` picks the active stylesheet and `FlorisImeTheme` applies it. IME UI should use `Snygg*` composables with element names from `FlorisImeUi`, not hard-coded Material styling. This is separate from the settings app theme in `app/apptheme/`.

**Preferences (`app/AppPrefs.kt`).** JetPref model, accessed with `val prefs by FlorisPreferenceStore`. When renaming a key or changing its type, add a rule to `migrate` in the same file.

## Rules specific to this repo

- Use `R.string.floris_app_name` for the app's name. `R.string.app_name` is still "FlorisBoard".
- Only edit `app/src/main/res/values/strings.xml`. The translated `values-*/strings.xml` files come from upstream's Crowdin.
- `lib/snygg/schemas/stylesheet.schema.json` is generated by `./gradlew :lib:snygg:generateJsonSchema`. Do not edit it by hand.
- Room schemas are exported to `app/schemas/`; commit the new one when a database version changes.
- New source files need the Apache 2.0 license header used throughout the repo.
