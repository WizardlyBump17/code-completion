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

    public static final String DEFAULT_ENDPOINT = "http://localhost:8000/v1/completions";
    public static final String DEFAULT_MODEL = "OpenVINO/Qwen2.5-Coder-14B-Instruct-int4-ov";
    public static final int DEFAULT_PREFIX_LINES = 100;
    public static final int DEFAULT_SUFFIX_LINES = 100;
    public static final int DEFAULT_MAX_OUTPUT_TOKENS = 1024;
    public static final int DEFAULT_CHOICE_COUNT = 3;
    public static final int DEFAULT_MAX_REQUESTS = 10;
    public static final String DEFAULT_PROMPT_TEMPLATE = "<|fim_prefix|>{prefix}<|fim_suffix|>{suffix}<|fim_middle|>";
    public static final boolean DEFAULT_MERGE_SUGGESTIONS = true;

    public static class State extends BaseState {
        public String endpoint = DEFAULT_ENDPOINT;
        public String model = DEFAULT_MODEL;

        public int prefixLines = DEFAULT_PREFIX_LINES;
        public int suffixLines = DEFAULT_SUFFIX_LINES;

        public int maxOutputTokens = DEFAULT_MAX_OUTPUT_TOKENS;
        public int choiceCount = DEFAULT_CHOICE_COUNT;
        public int maxRequests = DEFAULT_MAX_REQUESTS;

        public String promptTemplate = DEFAULT_PROMPT_TEMPLATE;

        public boolean autoCompleteEnabled = true;
        public long autoCompleteDelayMillis = 500;

        public boolean mergeSuggestions = DEFAULT_MERGE_SUGGESTIONS;

        /** Sampling parameters; {@code null} means the parameter is left out of the request. */
        public Double temperature = null;
        public Double topP = null;
        public Integer topK = null;
        public Double repetitionPenalty = null;
        public Double presencePenalty = null;
        public Double frequencyPenalty = null;

        /** Per-request deltas added to the parameters above; {@code null} keeps the parameter fixed. */
        public Double temperatureStep = null;
        public Double topPStep = null;
        public Integer topKStep = null;
        public Double repetitionPenaltyStep = null;
        public Double presencePenaltyStep = null;
        public Double frequencyPenaltyStep = null;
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

    public int getChoiceCount() {
        return state.choiceCount;
    }

    public void setChoiceCount(int choiceCount) {
        state.choiceCount = choiceCount;
    }

    public int getMaxRequests() {
        return state.maxRequests;
    }

    public void setMaxRequests(int maxRequests) {
        state.maxRequests = maxRequests;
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

    public boolean isMergeSuggestionsEnabled() {
        return state.mergeSuggestions;
    }

    public void setMergeSuggestionsEnabled(boolean mergeSuggestions) {
        state.mergeSuggestions = mergeSuggestions;
    }

    public @Nullable Double getTemperature() {
        return state.temperature;
    }

    public void setTemperature(@Nullable Double temperature) {
        state.temperature = temperature;
    }

    public @Nullable Double getTopP() {
        return state.topP;
    }

    public void setTopP(@Nullable Double topP) {
        state.topP = topP;
    }

    public @Nullable Integer getTopK() {
        return state.topK;
    }

    public void setTopK(@Nullable Integer topK) {
        state.topK = topK;
    }

    public @Nullable Double getRepetitionPenalty() {
        return state.repetitionPenalty;
    }

    public void setRepetitionPenalty(@Nullable Double repetitionPenalty) {
        state.repetitionPenalty = repetitionPenalty;
    }

    public @Nullable Double getPresencePenalty() {
        return state.presencePenalty;
    }

    public void setPresencePenalty(@Nullable Double presencePenalty) {
        state.presencePenalty = presencePenalty;
    }

    public @Nullable Double getFrequencyPenalty() {
        return state.frequencyPenalty;
    }

    public void setFrequencyPenalty(@Nullable Double frequencyPenalty) {
        state.frequencyPenalty = frequencyPenalty;
    }

    public @Nullable Double getTemperatureStep() {
        return state.temperatureStep;
    }

    public void setTemperatureStep(@Nullable Double temperatureStep) {
        state.temperatureStep = temperatureStep;
    }

    public @Nullable Double getTopPStep() {
        return state.topPStep;
    }

    public void setTopPStep(@Nullable Double topPStep) {
        state.topPStep = topPStep;
    }

    public @Nullable Integer getTopKStep() {
        return state.topKStep;
    }

    public void setTopKStep(@Nullable Integer topKStep) {
        state.topKStep = topKStep;
    }

    public @Nullable Double getRepetitionPenaltyStep() {
        return state.repetitionPenaltyStep;
    }

    public void setRepetitionPenaltyStep(@Nullable Double repetitionPenaltyStep) {
        state.repetitionPenaltyStep = repetitionPenaltyStep;
    }

    public @Nullable Double getPresencePenaltyStep() {
        return state.presencePenaltyStep;
    }

    public void setPresencePenaltyStep(@Nullable Double presencePenaltyStep) {
        state.presencePenaltyStep = presencePenaltyStep;
    }

    public @Nullable Double getFrequencyPenaltyStep() {
        return state.frequencyPenaltyStep;
    }

    public void setFrequencyPenaltyStep(@Nullable Double frequencyPenaltyStep) {
        state.frequencyPenaltyStep = frequencyPenaltyStep;
    }
}