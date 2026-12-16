package com.wizardlybump17.codecompletion.actions;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.wizardlybump17.codecompletion.completion.CompletionManager;
import org.jetbrains.annotations.NotNull;

public abstract class CycleCompletionAction extends AnAction {

    private final int direction;

    protected CycleCompletionAction(int direction) {
        this.direction = direction;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        if (editor == null) {
            return;
        }
        CompletionManager.getInstance().cycle(editor, direction);
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        e.getPresentation().setEnabledAndVisible(
                editor != null && CompletionManager.getInstance().hasAlternatives(editor));
    }
}