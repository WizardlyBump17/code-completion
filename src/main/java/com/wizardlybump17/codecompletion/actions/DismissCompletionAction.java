package com.wizardlybump17.codecompletion.actions;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.wizardlybump17.codecompletion.completion.CompletionManager;
import org.jetbrains.annotations.NotNull;

public final class DismissCompletionAction extends AnAction {

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        if (editor == null) {
            return;
        }
        CompletionManager.getInstance().dismiss(editor);
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        e.getPresentation().setEnabled(editor != null && CompletionManager.getInstance().hasSuggestion(editor));
    }
}