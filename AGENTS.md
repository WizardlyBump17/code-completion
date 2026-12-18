# AGENTS.md

## Requirements

- **Java 25** — required. The Gradle toolchain is pinned to `JavaLanguageVersion.of(25)` in `build.gradle.kts`; compilation and runtime both target Java 25.
- **IntelliJ IDEA 2026.1.4** — the target platform. `patchPluginXml` sets `sinceBuild = "261"` and `untilBuild = "261.*"`, and the version catalog pins `idea = 2026.1.4`.

### Enforcing Java 25

Before building or running anything, make sure the build actually runs on Java 25:

1. Verify the active JDK: `java -version` must report `25.x`. If it does not, point `JAVA_HOME` at a JDK 25 install (e.g. `/usr/lib/jvm/java-25-openjdk-amd64`) before invoking Gradle.
2. Do not lower the toolchain. Keep `languageVersion.set(JavaLanguageVersion.of(25))` in `build.gradle.kts`; do not add `sourceCompatibility`/`targetCompatibility` overrides or `--release` flags below 25.
3. Do not add `org.gradle.java.home` to `gradle.properties` pointing at another JDK.

## Project

An IntelliJ IDEA plugin providing LLM-based code completion backed by an OpenAI-compatible `/v1/completions` endpoint (request built from `prompt`, response read from `choices[].text`). The endpoint is asked for several choices (`n`, default 3). A result is never written straight into the file: it is rendered as an inline grey-text suggestion anchored at the caret, and only lands in the document once the user accepts it with TAB (rebindable in Settings | Keymap). Multi-line suggestions are painted line by line from a single inline inlay, with an empty block inlay reserving the vertical space so the following lines are pushed down instead of being overdrawn. While the suggestion is displayed its choices can be cycled with Ctrl+[ / Ctrl+, and an `ActionPromoter` lifts the accept/cycle actions above the built-in TAB bindings so they win the shortcut. The suggestion is dropped as soon as the document changes or the caret leaves the anchor offset. Defaults target a locally served FIM model: endpoint `http://localhost:8000/v1/completions`, model `OpenVINO/Qwen2.5-Coder-14B-Instruct-int4-ov`, prompt template `<|fim_prefix|>{prefix}<|fim_suffix|>{suffix}<|fim_middle|>`, 100 prefix/suffix lines, 1024 max output tokens. Group `com.wizardlybump17`, version `0.1.0`.

## Files

| File | Description |
| --- | --- |
| `build.gradle.kts` | Build script: applies the `java` and IntelliJ Platform Gradle Plugin, declares the IDEA dependency, Java 25 toolchain, sources jar, UTF-8 encoding, JUnit tests, plugin verification against recommended IDEs, `sinceBuild`/`untilBuild`, and configures `runIde` to launch the sandbox IDE with `-Didea.log.level=DEBUG` so all `LOGGER.debug()` messages land in the sandbox IDE's `idea.log`. |
| `settings.gradle.kts` | Gradle settings: names the root project `code-completion` and configures the plugin repositories. |
| `gradle/libs.versions.toml` | Version catalog pinning IntelliJ IDEA 2026.1.4, IntelliJ Platform Gradle Plugin 2.20.1, and JUnit 6.1.3. |
| `gradle/wrapper/gradle-wrapper.properties` | Wrapper config pointing at Gradle 9.9.4. |
| `gradle/wrapper/gradle-wrapper.jar` | Binary Gradle wrapper bootstrap jar. |
| `gradlew` | Unix Gradle wrapper launcher. |
| `gradlew.bat` | Windows Gradle wrapper launcher. |
| `.gitignore` | Ignores build output, Gradle caches, and IDE/platform directories. |
| `README.md` | Short readme describing the plugin as OpenAI-compatible code completion for IntelliJ IDEs. |
| `UNLICENSE` | Public-domain dedication for the project's code. |
| `src/main/resources/META-INF/plugin.xml` | Plugin descriptor: registers the startup activity, the settings configurable, the `ActionPromoter`, the manual completion and dismiss actions under `EditorPopupMenu`, and the accept (TAB), next/previous completion-choice actions with their default shortcuts. |
| `src/main/java/com/wizardlybump17/codecompletion/completion/CompletionManager.java` | Application-level service that listens to document/editor/caret changes, schedules debounced auto-completion requests, shows results as an inline suggestion instead of writing them, and tracks the active suggestion so its choices can be cycled, accepted, or dismissed. |
| `src/main/java/com/wizardlybump17/codecompletion/completion/CompletionService.java` | Builds prompts from the surrounding code and calls an OpenAI-compatible completions endpoint over HTTP, returning every non-blank `choices[].text` it receives (blank/whitespace-only choices are dropped so an empty completion never reaches the renderer). |
| `src/main/java/com/wizardlybump17/codecompletion/completion/Suggestion.java` | Holds the active suggestion: its choices, the caret offset it is anchored at, the currently selected choice index, and the choice split into lines. |
| `src/main/java/com/wizardlybump17/codecompletion/completion/SuggestionRenderer.java` | `EditorCustomElementRenderer` painting the suggestion as muted ghost text (using the editor's own font, size, and style) inside an inline inlay; every line of a multi-line completion is drawn, stacked one line height apart, with each line's baseline placed so the text is vertically centered within its line box. |
| `src/main/java/com/wizardlybump17/codecompletion/completion/SuggestionSpacer.java` | Empty `EditorCustomElementRenderer` used for a block inlay that reserves the vertical space of the suggestion's extra lines, so the lines below are pushed down rather than overdrawn. |
| `src/main/java/com/wizardlybump17/codecompletion/actions/CompletionStartupActivity.java` | Dumb-aware startup activity that starts the `CompletionManager` when a project opens. |
| `src/main/java/com/wizardlybump17/codecompletion/actions/ManualCompletionAction.java` | Action triggering manual completion in the active editor; enabled only when an editor is available. |
| `src/main/java/com/wizardlybump17/codecompletion/actions/AcceptCompletionAction.java` | Action writing the suggested completion into the file (TAB by default); enabled only while a suggestion is displayed. |
| `src/main/java/com/wizardlybump17/codecompletion/actions/DismissCompletionAction.java` | Action hiding the suggested completion; enabled only while a suggestion is displayed. |
| `src/main/java/com/wizardlybump17/codecompletion/actions/CompletionActionPromoter.java` | `ActionPromoter` that moves the accept and cycle actions to the front of the shortcut candidates while a suggestion is active, so they outrank the built-in TAB bindings. |
| `src/main/java/com/wizardlybump17/codecompletion/actions/CycleCompletionAction.java` | Shared base for the choice-cycling actions; enabled only when the current suggestion has more than one choice. |
| `src/main/java/com/wizardlybump17/codecompletion/actions/NextCompletionChoiceAction.java` | Action swapping the suggested completion for the next choice (Ctrl+[ by default). |
| `src/main/java/com/wizardlybump17/codecompletion/actions/PreviousCompletionChoiceAction.java` | Action swapping the suggested completion for the previous choice (Ctrl+] by default). |
| `src/main/java/com/wizardlybump17/codecompletion/settings/CodeCompletionSettings.java` | Persistent application service holding plugin settings (endpoint, model, prompt template, choice count, autocomplete options) in `code-completion.xml`. |
| `src/main/java/com/wizardlybump17/codecompletion/settings/CodeCompletionConfigurable.java` | "Code Completion" settings panel exposing editable fields bound to `CodeCompletionSettings`. |

## Keeping this file current

When you finish a piece of work, check whether AGENTS.md still describes the project accurately and update it if not. In particular, refresh AGENTS.md when you:

- add, remove, rename, or move a file (update the **Files** table);
- change the Java version, target IDE build, or Gradle setup (update **Requirements**);
- alter the plugin's purpose, entry points, or registered extensions (update **Project** and the `plugin.xml` row).

Leave AGENTS.md alone if nothing above was affected.