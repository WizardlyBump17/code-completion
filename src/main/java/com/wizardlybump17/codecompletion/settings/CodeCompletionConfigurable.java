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

public final class CodeCompletionConfigurable implements Configurable {

    private static final Logger LOGGER = Logger.getInstance(CodeCompletionConfigurable.class);

    private final CodeCompletionSettings settings = CodeCompletionSettings.getInstance();

    private JBTextField endpointField;
    private JBTextField modelField;
    private JBTextField prefixLinesField;
    private JBTextField suffixLinesField;
    private JBTextField maxOutputTokensField;
    private JBTextField choiceCountField;
    private JBTextField autoCompleteDelayField;
    private JBCheckBox autoCompleteCheckbox;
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
        autoCompleteDelayField = new JBTextField();
        autoCompleteCheckbox = new JBCheckBox("Enable auto completion");
        mergeSuggestionsCheckbox = new JBCheckBox("Merge suggestions with the existing code");
        promptTemplateArea = new JBTextArea(8, 40);

        JPanel panel = FormBuilder.createFormBuilder()
                .addLabeledComponent(new JBLabel("Endpoint:"), endpointField)
                .addLabeledComponent(new JBLabel("Model:"), modelField)
                .addLabeledComponent(new JBLabel("Prefix lines:"), prefixLinesField)
                .addLabeledComponent(new JBLabel("Suffix lines:"), suffixLinesField)
                .addLabeledComponent(new JBLabel("Max output tokens:"), maxOutputTokensField)
                .addLabeledComponent(new JBLabel("Completion choices:"), choiceCountField)
                .addLabeledComponent(new JBLabel("Auto completion delay (ms):"), autoCompleteDelayField)
                .addComponent(autoCompleteCheckbox)
                .addComponent(mergeSuggestionsCheckbox)
                .addLabeledComponent(new JBLabel("Prompt template:"), new JBScrollPane(promptTemplateArea))
                .addComponent(new JBLabel("To change the completion shortcuts, open Settings | Keymap and search for \"Code Completion\"."))
                .getPanel();

        reset();
        return panel;
    }

    @Override
    public boolean isModified() {
        return !endpointField.getText().trim().equals(settings.getEndpoint())
                || !modelField.getText().trim().equals(settings.getModel())
                || parseInt(prefixLinesField.getText(), settings.getPrefixLines()) != settings.getPrefixLines()
                || parseInt(suffixLinesField.getText(), settings.getSuffixLines()) != settings.getSuffixLines()
                || parseInt(maxOutputTokensField.getText(), settings.getMaxOutputTokens()) != settings.getMaxOutputTokens()
                || parseInt(choiceCountField.getText(), settings.getChoiceCount()) != settings.getChoiceCount()
                || parseLong(autoCompleteDelayField.getText(), settings.getAutoCompleteDelayMillis()) != settings.getAutoCompleteDelayMillis()
                || autoCompleteCheckbox.isSelected() != settings.isAutoCompleteEnabled()
                || mergeSuggestionsCheckbox.isSelected() != settings.isMergeSuggestionsEnabled()
                || !promptTemplateArea.getText().equals(settings.getPromptTemplate());
    }

    @Override
    public void apply() {
        settings.setEndpoint(endpointField.getText().trim());
        settings.setModel(modelField.getText().trim());
        settings.setPrefixLines(parseInt(prefixLinesField.getText(), settings.getPrefixLines()));
        settings.setSuffixLines(parseInt(suffixLinesField.getText(), settings.getSuffixLines()));
        settings.setMaxOutputTokens(parseInt(maxOutputTokensField.getText(), settings.getMaxOutputTokens()));
        settings.setChoiceCount(Math.max(1, parseInt(choiceCountField.getText(), settings.getChoiceCount())));
        settings.setAutoCompleteDelayMillis(parseLong(autoCompleteDelayField.getText(), settings.getAutoCompleteDelayMillis()));
        settings.setAutoCompleteEnabled(autoCompleteCheckbox.isSelected());
        settings.setMergeSuggestionsEnabled(mergeSuggestionsCheckbox.isSelected());
        settings.setPromptTemplate(promptTemplateArea.getText());
    }

    @Override
    public void reset() {
        endpointField.setText(settings.getEndpoint());
        modelField.setText(settings.getModel());
        prefixLinesField.setText(String.valueOf(settings.getPrefixLines()));
        suffixLinesField.setText(String.valueOf(settings.getSuffixLines()));
        maxOutputTokensField.setText(String.valueOf(settings.getMaxOutputTokens()));
        choiceCountField.setText(String.valueOf(settings.getChoiceCount()));
        autoCompleteDelayField.setText(String.valueOf(settings.getAutoCompleteDelayMillis()));
        autoCompleteCheckbox.setSelected(settings.isAutoCompleteEnabled());
        mergeSuggestionsCheckbox.setSelected(settings.isMergeSuggestionsEnabled());
        promptTemplateArea.setText(settings.getPromptTemplate());
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            LOGGER.warn("Invalid integer setting value: " + value, e);
            return fallback;
        }
    }

    private static long parseLong(String value, long fallback) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            LOGGER.warn("Invalid long setting value: " + value, e);
            return fallback;
        }
    }
}