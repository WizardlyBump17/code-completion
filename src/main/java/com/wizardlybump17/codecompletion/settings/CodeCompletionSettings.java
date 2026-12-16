package com.wizardlybump17.codecompletion.settings;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.BaseState;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@State(name = "CodeCompletionSettings", storages = @Storage("code-completion.xml"))
@Service(Service.Level.APP)
public final class CodeCompletionSettings implements PersistentStateComponent<CodeCompletionSettings.State> {

    public static final String DEFAULT_PROMPT_TEMPLATE = """
            Complete the following code. Respond with only the completion, no explanation.

            Prefix:
            ```
            {prefix}
            ```

            Suffix:
            ```
            {suffix}
            ```

            Completion:""";

    public static class State extends BaseState {
        public String endpoint = "";
        public String model = "gpt-4o-mini";
        public int prefixLines = 50;
        public int suffixLines = 0;
        public int maxOutputTokens = 256;
        public String promptTemplate = DEFAULT_PROMPT_TEMPLATE;
        public boolean autoCompleteEnabled = true;
        public long autoCompleteDelayMillis = 500;
    }

    private State state = new State();

    public static CodeCompletionSettings getInstance() {
        return ApplicationManager.getApplication().getService(CodeCompletionSettings.class);
    }

    @Override
    public @Nullable State getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull State state) {
        this.state = state;
    }

    public String getEndpoint() {
        return state.endpoint;
    }

    public void setEndpoint(String endpoint) {
        state.endpoint = endpoint;
    }

    public String getModel() {
        return state.model;
    }

    public void setModel(String model) {
        state.model = model;
    }

    public int getPrefixLines() {
        return state.prefixLines;
    }

    public void setPrefixLines(int prefixLines) {
        state.prefixLines = prefixLines;
    }

    public int getSuffixLines() {
        return state.suffixLines;
    }

    public void setSuffixLines(int suffixLines) {
        state.suffixLines = suffixLines;
    }

    public int getMaxOutputTokens() {
        return state.maxOutputTokens;
    }

    public void setMaxOutputTokens(int maxOutputTokens) {
        state.maxOutputTokens = maxOutputTokens;
    }

    public String getPromptTemplate() {
        return state.promptTemplate;
    }

    public void setPromptTemplate(String promptTemplate) {
        state.promptTemplate = promptTemplate;
    }

    public boolean isAutoCompleteEnabled() {
        return state.autoCompleteEnabled;
    }

    public void setAutoCompleteEnabled(boolean autoCompleteEnabled) {
        state.autoCompleteEnabled = autoCompleteEnabled;
    }

    public long getAutoCompleteDelayMillis() {
        return state.autoCompleteDelayMillis;
    }

    public void setAutoCompleteDelayMillis(long autoCompleteDelayMillis) {
        state.autoCompleteDelayMillis = autoCompleteDelayMillis;
    }
}