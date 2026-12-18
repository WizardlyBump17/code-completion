package com.wizardlybump17.codecompletion.actions;

import com.intellij.openapi.actionSystem.ActionPromoter;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.editor.Editor;
import com.wizardlybump17.codecompletion.completion.CompletionManager;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class CompletionActionPromoter implements ActionPromoter {

    @Override
    public List<AnAction> promote(List<? extends AnAction> actions, DataContext dataContext) {
        Editor editor = dataContext.getData(CommonDataKeys.EDITOR);
        List<AnAction> promoted = new ArrayList<>(actions.size());
        List<AnAction> rest = new ArrayList<>(actions.size());

        if (editor != null) {
            CompletionManager manager = CompletionManager.getInstance();
            for (AnAction action : actions) {
                if (isRelevant(action, manager, editor)) {
                    promoted.add(action);
                } else {
                    rest.add(action);
                }
            }
        } else {
            rest.addAll(actions);
        }

        promoted.addAll(rest);
        return promoted;
    }

    private static boolean isRelevant(@NotNull AnAction action, @NotNull CompletionManager manager, @NotNull Editor editor) {
        if (action instanceof AcceptCompletionAction) {
            return manager.hasSuggestion(editor);
        }
        if (action instanceof CycleCompletionAction) {
            return manager.hasAlternatives(editor);
        }
        if (action instanceof DismissCompletionAction) {
            return manager.hasSuggestion(editor);
        }
        return false;
    }
}