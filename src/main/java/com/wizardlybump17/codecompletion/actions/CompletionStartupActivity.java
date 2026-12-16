package com.wizardlybump17.codecompletion.actions;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.StartupActivity;
import com.wizardlybump17.codecompletion.completion.CompletionManager;
import org.jetbrains.annotations.NotNull;

public final class CompletionStartupActivity implements StartupActivity.DumbAware {

    @Override
    public void runActivity(@NotNull Project project) {
        CompletionManager.getInstance().start();
    }
}