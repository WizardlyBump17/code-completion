package com.wizardlybump17.codecompletion.completion;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.event.DocumentEvent;
import com.intellij.openapi.editor.event.DocumentListener;
import com.intellij.openapi.editor.event.EditorFactoryEvent;
import com.intellij.openapi.editor.event.EditorFactoryListener;
import com.wizardlybump17.codecompletion.settings.CodeCompletionSettings;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Service(Service.Level.APP)
public final class CompletionManager implements Disposable {

    private final AtomicBoolean started = new AtomicBoolean(false);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "code-completion");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<Document, Editor> editorsByDocument = new ConcurrentHashMap<>();
    private final Map<Document, ScheduledFuture<?>> pendingByDocument = new ConcurrentHashMap<>();
    private final Map<Document, Boolean> suppressedByDocument = new ConcurrentHashMap<>();

    public static CompletionManager getInstance() {
        return ApplicationManager.getApplication().getService(CompletionManager.class);
    }

    public void start() {
        if (!started.compareAndSet(false, true)) {
            return;
        }

        EditorFactory.getInstance().addEditorFactoryListener(new EditorFactoryListener() {
            @Override
            public void editorCreated(@NotNull EditorFactoryEvent event) {
                Editor editor = event.getEditor();
                editorsByDocument.put(editor.getDocument(), editor);
            }

            @Override
            public void editorReleased(@NotNull EditorFactoryEvent event) {
                Document document = event.getEditor().getDocument();
                editorsByDocument.remove(document);
                cancelPending(document);
                suppressedByDocument.remove(document);
            }
        }, this);

        EditorFactory.getInstance().getEventMulticaster().addDocumentListener(new DocumentListener() {
            @Override
            public void documentChanged(@NotNull DocumentEvent event) {
                onDocumentChanged(event.getDocument());
            }
        }, this);
    }

    private void onDocumentChanged(Document document) {
        if (Boolean.TRUE.equals(suppressedByDocument.remove(document))) {
            return;
        }

        CodeCompletionSettings settings = CodeCompletionSettings.getInstance();
        if (!settings.isAutoCompleteEnabled()) {
            return;
        }

        Editor editor = editorsByDocument.get(document);
        if (editor == null) {
            return;
        }

        long delay = settings.getAutoCompleteDelayMillis();
        cancelPending(document);
        ScheduledFuture<?> future = scheduler.schedule(() -> {
            pendingByDocument.remove(document);
            if (!editor.isDisposed()) {
                dispatch(editor);
            }
        }, delay, TimeUnit.MILLISECONDS);
        pendingByDocument.put(document, future);
    }

    public void triggerManual(Editor editor) {
        if (!editor.isDisposed()) {
            dispatch(editor);
        }
    }

    private void dispatch(Editor editor) {
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            String completion = CompletionService.getInstance().fetchCompletion(editor);
            if (completion != null && !completion.isEmpty()) {
                suppressedByDocument.put(editor.getDocument(), Boolean.TRUE);
                CompletionService.getInstance().insertAtCaret(editor, completion);
            }
        });
    }

    private void cancelPending(Document document) {
        ScheduledFuture<?> future = pendingByDocument.remove(document);
        if (future != null) {
            future.cancel(false);
        }
    }

    @Override
    public void dispose() {
        for (ScheduledFuture<?> future : pendingByDocument.values()) {
            future.cancel(false);
        }
        pendingByDocument.clear();
        editorsByDocument.clear();
        suppressedByDocument.clear();
        scheduler.shutdownNow();
    }
}