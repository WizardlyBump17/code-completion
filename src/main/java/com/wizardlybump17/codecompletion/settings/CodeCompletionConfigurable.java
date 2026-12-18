package com.wizardlybump17.codecompletion.settings;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.options.Configurable;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextArea;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

import javax.swing.JComponent;
import javax.swing.JPanel;
import java.util.Objects;

public final class CodeCompletionConfigurable implements Configurable {

    private static final Logger LOGGER = Logger.getInstance(CodeCompletionConfigurable.class);

    private final CodeCompletionSettings settings = CodeCompletionSettings.getInstance();

    private JBTextField endpointField;
    private JBTextField modelField;

    private JBTextField prefixLinesField;
    private JBTextField suffixLinesField;

    private JBTextField maxOutputTokensField;
    private JBTextField choiceCountField;
    private JBTextField maxRequestsField;

    private JBCheckBox autoCompleteCheckbox;
    private JBTextField autoCompleteDelayField;

    private JBTextField temperatureField;
    private JBTextField topPField;
    private JBTextField topKField;
    private JBTextField repetitionPenaltyField;
    private JBTextField presencePenaltyField;
    private JBTextField frequencyPenaltyField;

    private JBTextField temperatureStepField;
    private JBTextField topPStepField;
    private JBTextField topKStepField;
    private JBTextField repetitionPenaltyStepField;
    private JBTextField presencePenaltyStepField;
    private JBTextField frequencyPenaltyStepField;

    private JBCheckBox mergeSuggestionsCheckbox;

    private JBTextArea promptTemplateArea;

    @Override
    public @Nls String getDisplayName() {
        return "Code Completion";
    }

    @Override
    public @Nullable JComponent createComponent() {
        endpointField = new JBTextField();
        modelField = new JBTextField();

        prefixLinesField = new JBTextField();
        suffixLinesField = new JBTextField();

        maxOutputTokensField = new JBTextField();
        choiceCountField = new JBTextField();
        maxRequestsField = new JBTextField();

        autoCompleteCheckbox = new JBCheckBox("Enable auto completion");
        autoCompleteDelayField = new JBTextField();

        temperatureField = new JBTextField();
        topPField = new JBTextField();
        topKField = new JBTextField();
        repetitionPenaltyField = new JBTextField();
        presencePenaltyField = new JBTextField();
        frequencyPenaltyField = new JBTextField();

        temperatureStepField = new JBTextField();
        topPStepField = new JBTextField();
        topKStepField = new JBTextField();
        repetitionPenaltyStepField = new JBTextField();
        presencePenaltyStepField = new JBTextField();
        frequencyPenaltyStepField = new JBTextField();

        mergeSuggestionsCheckbox = new JBCheckBox("Merge suggestions with the existing code");

        promptTemplateArea = new JBTextArea(8, 40);

        JPanel panel = FormBuilder.createFormBuilder()
                .addLabeledComponent(new JBLabel("Endpoint:"), endpointField)
                .addLabeledComponent(new JBLabel("Model:"), modelField)
                .addLabeledComponent(new JBLabel("Prefix lines:"), prefixLinesField)
                .addLabeledComponent(new JBLabel("Suffix lines:"), suffixLinesField)
                .addLabeledComponent(new JBLabel("Max output tokens:"), maxOutputTokensField)
                .addLabeledComponent(new JBLabel("Completion choices:"), choiceCountField)
                .addLabeledComponent(new JBLabel("Max requests:"), maxRequestsField)
                .addLabeledComponent(new JBLabel("Temperature:"), temperatureField)
                .addLabeledComponent(new JBLabel("Top-p:"), topPField)
                .addLabeledComponent(new JBLabel("Top-k:"), topKField)
                .addLabeledComponent(new JBLabel("Repetition penalty:"), repetitionPenaltyField)
                .addLabeledComponent(new JBLabel("Presence penalty:"), presencePenaltyField)
                .addLabeledComponent(new JBLabel("Frequency penalty:"), frequencyPenaltyField)
                .addLabeledComponent(new JBLabel("Temperature step:"), temperatureStepField)
                .addLabeledComponent(new JBLabel("Top-p step:"), topPStepField)
                .addLabeledComponent(new JBLabel("Top-k step:"), topKStepField)
                .addLabeledComponent(new JBLabel("Repetition penalty step:"), repetitionPenaltyStepField)
                .addLabeledComponent(new JBLabel("Presence penalty step:"), presencePenaltyStepField)
                .addLabeledComponent(new JBLabel("Frequency penalty step:"), frequencyPenaltyStepField)
                .addLabeledComponent(new JBLabel("Auto completion delay (ms):"), autoCompleteDelayField)
                .addComponent(autoCompleteCheckbox)
                .addComponent(mergeSuggestionsCheckbox)
                .addLabeledComponent(new JBLabel("Prompt template:"), new JBScrollPane(promptTemplateArea))
                .addComponent(new JBLabel("Prompt template placeholders: {prefix}, {suffix}, {file} (the full path of the file being edited)."))
                .addComponent(new JBLabel("Leave a sampling field empty to let the server pick its own value."))
                .addComponent(new JBLabel("A step is added to its parameter for every request after the first one, so a temperature of 0.7 with a step of 0.1 sends 0.7, then 0.8, then 0.9. Steps only apply to parameters that are set."))
                .addComponent(new JBLabel("Max requests caps how many requests a single completion may issue; choices that duplicate one already collected, or that add nothing to the existing code while merging is enabled, are dropped and their slot refilled by another request."))
                .addComponent(new JBLabel("To change the completion shortcuts, open Settings | Keymap and search for \"Code Completion\"."))
                .getPanel();

        reset();
        return panel;
    }

    @Override
    public boolean isModified() {
        return !endpointField.getText().trim().equals(settings.getEndpoint())
                || !modelField.getText().trim().equals(settings.getModel())
                || !prefixLinesField.getText().trim().equals(String.valueOf(settings.getPrefixLines()))
                || !suffixLinesField.getText().trim().equals(String.valueOf(settings.getSuffixLines()))
                || !maxOutputTokensField.getText().trim().equals(String.valueOf(settings.getMaxOutputTokens()))
                || !choiceCountField.getText().trim().equals(String.valueOf(settings.getChoiceCount()))
                || !maxRequestsField.getText().trim().equals(String.valueOf(settings.getMaxRequests()))
                || !temperatureField.getText().trim().equals(Objects.toString(settings.getTemperature(), ""))
                || !topPField.getText().trim().equals(Objects.toString(settings.getTopP(), ""))
                || !topKField.getText().trim().equals(Objects.toString(settings.getTopK(), ""))
                || !repetitionPenaltyField.getText().trim().equals(Objects.toString(settings.getRepetitionPenalty(), ""))
                || !presencePenaltyField.getText().trim().equals(Objects.toString(settings.getPresencePenalty(), ""))
                || !frequencyPenaltyField.getText().trim().equals(Objects.toString(settings.getFrequencyPenalty(), ""))
                || !temperatureStepField.getText().trim().equals(Objects.toString(settings.getTemperatureStep(), ""))
                || !topPStepField.getText().trim().equals(Objects.toString(settings.getTopPStep(), ""))
                || !topKStepField.getText().trim().equals(Objects.toString(settings.getTopKStep(), ""))
                || !repetitionPenaltyStepField.getText().trim().equals(Objects.toString(settings.getRepetitionPenaltyStep(), ""))
                || !presencePenaltyStepField.getText().trim().equals(Objects.toString(settings.getPresencePenaltyStep(), ""))
                || !frequencyPenaltyStepField.getText().trim().equals(Objects.toString(settings.getFrequencyPenaltyStep(), ""))
                || !autoCompleteDelayField.getText().trim().equals(String.valueOf(settings.getAutoCompleteDelayMillis()))
                || autoCompleteCheckbox.isSelected() != settings.isAutoCompleteEnabled()
                || mergeSuggestionsCheckbox.isSelected() != settings.isMergeSuggestionsEnabled()
                || !promptTemplateArea.getText().equals(settings.getPromptTemplate());
    }

    @Override
    public void apply() {
        try {
            settings.setEndpoint(endpointField.getText().trim());
            settings.setModel(modelField.getText().trim());

            settings.setPrefixLines(Integer.parseInt(prefixLinesField.getText().trim()));
            settings.setSuffixLines(Integer.parseInt(suffixLinesField.getText().trim()));

            settings.setMaxOutputTokens(Integer.parseInt(maxOutputTokensField.getText().trim()));
            settings.setChoiceCount(Math.max(1, Integer.parseInt(choiceCountField.getText().trim())));
            settings.setMaxRequests(Math.max(1, Integer.parseInt(maxRequestsField.getText().trim())));

            settings.setTemperature(temperatureField.getText().isBlank() ? null : Double.parseDouble(temperatureField.getText().trim()));
            settings.setTopP(topPField.getText().isBlank() ? null : Double.parseDouble(topPField.getText().trim()));
            settings.setTopK(topKField.getText().isBlank() ? null : Integer.parseInt(topKField.getText().trim()));
            settings.setRepetitionPenalty(repetitionPenaltyField.getText().isBlank() ? null : Double.parseDouble(repetitionPenaltyField.getText().trim()));
            settings.setPresencePenalty(presencePenaltyField.getText().isBlank() ? null : Double.parseDouble(presencePenaltyField.getText().trim()));
            settings.setFrequencyPenalty(frequencyPenaltyField.getText().isBlank() ? null : Double.parseDouble(frequencyPenaltyField.getText().trim()));

            settings.setTemperatureStep(temperatureStepField.getText().isBlank() ? null : Double.parseDouble(temperatureStepField.getText().trim()));
            settings.setTopPStep(topPStepField.getText().isBlank() ? null : Double.parseDouble(topPStepField.getText().trim()));
            settings.setTopKStep(topKStepField.getText().isBlank() ? null : Integer.parseInt(topKStepField.getText().trim()));
            settings.setRepetitionPenaltyStep(repetitionPenaltyStepField.getText().isBlank() ? null : Double.parseDouble(repetitionPenaltyStepField.getText().trim()));
            settings.setPresencePenaltyStep(presencePenaltyStepField.getText().isBlank() ? null : Double.parseDouble(presencePenaltyStepField.getText().trim()));
            settings.setFrequencyPenaltyStep(frequencyPenaltyStepField.getText().isBlank() ? null : Double.parseDouble(frequencyPenaltyStepField.getText().trim()));

            settings.setAutoCompleteDelayMillis(Long.parseLong(autoCompleteDelayField.getText().trim()));
            settings.setAutoCompleteEnabled(autoCompleteCheckbox.isSelected());

            settings.setMergeSuggestionsEnabled(mergeSuggestionsCheckbox.isSelected());

            settings.setPromptTemplate(promptTemplateArea.getText());
        } catch (Exception e) {
            LOGGER.warn("Failed to apply code completion settings", e);
        }
    }

    @Override
    public void reset() {
        endpointField.setText(settings.getEndpoint());
        modelField.setText(settings.getModel());

        prefixLinesField.setText(String.valueOf(settings.getPrefixLines()));
        suffixLinesField.setText(String.valueOf(settings.getSuffixLines()));
        maxOutputTokensField.setText(String.valueOf(settings.getMaxOutputTokens()));
        choiceCountField.setText(String.valueOf(settings.getChoiceCount()));
        maxRequestsField.setText(String.valueOf(settings.getMaxRequests()));

        temperatureField.setText(Objects.toString(settings.getTemperature(), ""));
        topPField.setText(Objects.toString(settings.getTopP(), ""));
        topKField.setText(Objects.toString(settings.getTopK(), ""));
        repetitionPenaltyField.setText(Objects.toString(settings.getRepetitionPenalty(), ""));
        presencePenaltyField.setText(Objects.toString(settings.getPresencePenalty(), ""));
        frequencyPenaltyField.setText(Objects.toString(settings.getFrequencyPenalty(), ""));

        temperatureStepField.setText(Objects.toString(settings.getTemperatureStep(), ""));
        topPStepField.setText(Objects.toString(settings.getTopPStep(), ""));
        topKStepField.setText(Objects.toString(settings.getTopKStep(), ""));
        repetitionPenaltyStepField.setText(Objects.toString(settings.getRepetitionPenaltyStep(), ""));
        presencePenaltyStepField.setText(Objects.toString(settings.getPresencePenaltyStep(), ""));
        frequencyPenaltyStepField.setText(Objects.toString(settings.getFrequencyPenaltyStep(), ""));

        autoCompleteDelayField.setText(String.valueOf(settings.getAutoCompleteDelayMillis()));
        autoCompleteCheckbox.setSelected(settings.isAutoCompleteEnabled());
        mergeSuggestionsCheckbox.setSelected(settings.isMergeSuggestionsEnabled());

        promptTemplateArea.setText(settings.getPromptTemplate());
    }
}