package com.wizardlybump17.codecompletion.actions;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import com.wizardlybump17.codecompletion.completion.CompletionManager;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jetbrains.annotations.NotNull;

public final class CompletionStartupActivity implements ProjectActivity {

    @Override
    public Object execute(@NotNull Project project, @NotNull Continuation<? super Unit> continuation) {
        CompletionManager.getInstance().start();
        return Unit.INSTANCE;
    }
}