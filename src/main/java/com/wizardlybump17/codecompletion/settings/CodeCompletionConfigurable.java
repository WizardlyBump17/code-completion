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

    private JBCheckBox autoCompleteCheckbox;
    private JBTextField autoCompleteDelayField;

    private JBTextField temperatureField;
    private JBTextField topPField;
    private JBTextField topKField;
    private JBTextField repetitionPenaltyField;
    private JBTextField presencePenaltyField;
    private JBTextField frequencyPenaltyField;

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

        autoCompleteCheckbox = new JBCheckBox("Enable auto completion");
        autoCompleteDelayField = new JBTextField();

        temperatureField = new JBTextField();
        topPField = new JBTextField();
        topKField = new JBTextField();
        repetitionPenaltyField = new JBTextField();
        presencePenaltyField = new JBTextField();
        frequencyPenaltyField = new JBTextField();

        mergeSuggestionsCheckbox = new JBCheckBox("Merge suggestions with the existing code");

        promptTemplateArea = new JBTextArea(8, 40);

        JPanel panel = FormBuilder.createFormBuilder()
                .addLabeledComponent(new JBLabel("Endpoint:"), endpointField)
                .addLabeledComponent(new JBLabel("Model:"), modelField)
                .addLabeledComponent(new JBLabel("Prefix lines:"), prefixLinesField)
                .addLabeledComponent(new JBLabel("Suffix lines:"), suffixLinesField)
                .addLabeledComponent(new JBLabel("Max output tokens:"), maxOutputTokensField)
                .addLabeledComponent(new JBLabel("Completion choices:"), choiceCountField)
                .addLabeledComponent(new JBLabel("Temperature:"), temperatureField)
                .addLabeledComponent(new JBLabel("Top-p:"), topPField)
                .addLabeledComponent(new JBLabel("Top-k:"), topKField)
                .addLabeledComponent(new JBLabel("Repetition penalty:"), repetitionPenaltyField)
                .addLabeledComponent(new JBLabel("Presence penalty:"), presencePenaltyField)
                .addLabeledComponent(new JBLabel("Frequency penalty:"), frequencyPenaltyField)
                .addLabeledComponent(new JBLabel("Auto completion delay (ms):"), autoCompleteDelayField)
                .addComponent(autoCompleteCheckbox)
                .addComponent(mergeSuggestionsCheckbox)
                .addLabeledComponent(new JBLabel("Prompt template:"), new JBScrollPane(promptTemplateArea))
                .addComponent(new JBLabel("Prompt template placeholders: {prefix}, {suffix}, {file} (the full path of the file being edited)."))
                .addComponent(new JBLabel("Leave a sampling field empty to let the server pick its own value."))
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
                || !temperatureField.getText().trim().equals(Objects.toString(settings.getTemperature(), ""))
                || !topPField.getText().trim().equals(Objects.toString(settings.getTopP(), ""))
                || !topKField.getText().trim().equals(Objects.toString(settings.getTopK(), ""))
                || !repetitionPenaltyField.getText().trim().equals(Objects.toString(settings.getRepetitionPenalty(), ""))
                || !presencePenaltyField.getText().trim().equals(Objects.toString(settings.getPresencePenalty(), ""))
                || !frequencyPenaltyField.getText().trim().equals(Objects.toString(settings.getFrequencyPenalty(), ""))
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

            settings.setTemperature(temperatureField.getText().isBlank() ? null : Double.parseDouble(temperatureField.getText().trim()));
            settings.setTopP(topPField.getText().isBlank() ? null : Double.parseDouble(topPField.getText().trim()));
            settings.setTopK(topKField.getText().isBlank() ? null : Integer.parseInt(topKField.getText().trim()));
            settings.setRepetitionPenalty(repetitionPenaltyField.getText().isBlank() ? null : Double.parseDouble(repetitionPenaltyField.getText().trim()));
            settings.setPresencePenalty(presencePenaltyField.getText().isBlank() ? null : Double.parseDouble(presencePenaltyField.getText().trim()));
            settings.setFrequencyPenalty(frequencyPenaltyField.getText().isBlank() ? null : Double.parseDouble(frequencyPenaltyField.getText().trim()));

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

        temperatureField.setText(Objects.toString(settings.getTemperature(), ""));
        topPField.setText(Objects.toString(settings.getTopP(), ""));
        topKField.setText(Objects.toString(settings.getTopK(), ""));
        repetitionPenaltyField.setText(Objects.toString(settings.getRepetitionPenalty(), ""));
        presencePenaltyField.setText(Objects.toString(settings.getPresencePenalty(), ""));
        frequencyPenaltyField.setText(Objects.toString(settings.getFrequencyPenalty(), ""));

        autoCompleteDelayField.setText(String.valueOf(settings.getAutoCompleteDelayMillis()));
        autoCompleteCheckbox.setSelected(settings.isAutoCompleteEnabled());
        mergeSuggestionsCheckbox.setSelected(settings.isMergeSuggestionsEnabled());

        promptTemplateArea.setText(settings.getPromptTemplate());
    }
}