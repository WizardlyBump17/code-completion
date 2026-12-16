package com.wizardlybump17.codecompletion.completion;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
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

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Service(Service.Level.APP)
public final class CompletionManager implements Disposable {

    private static final class CompletionSession {
        private final List<String> choices;
        private final int offset;
        private int index;
        private int length;

        private CompletionSession(List<String> choices, int index, int offset, int length) {
            this.choices = choices;
            this.index = index;
            this.offset = offset;
            this.length = length;
        }
    }

    private final AtomicBoolean started = new AtomicBoolean(false);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "code-completion");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<Document, Editor> editorsByDocument = new ConcurrentHashMap<>();
    private final Map<Document, ScheduledFuture<?>> pendingByDocument = new ConcurrentHashMap<>();
    private final Map<Document, CompletionSession> sessions = new ConcurrentHashMap<>();
    private final Set<Document> selfEditing = ConcurrentHashMap.newKeySet();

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
                sessions.remove(document);
                selfEditing.remove(document);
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
        if (selfEditing.contains(document)) {
            return;
        }

        sessions.remove(document);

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

    public boolean hasAlternatives(Editor editor) {
        if (editor.isDisposed()) {
            return false;
        }
        CompletionSession session = sessions.get(editor.getDocument());
        return session != null && session.choices.size() > 1;
    }

    public void cycle(Editor editor, int delta) {
        if (editor.isDisposed()) {
            return;
        }

        Document document = editor.getDocument();
        CompletionSession session = sessions.get(document);
        if (session == null || session.choices.size() < 2) {
            return;
        }

        int index = Math.floorMod(session.index + delta, session.choices.size());
        String text = session.choices.get(index);
        int offset = session.offset;
        int length = session.length;
        if (offset < 0 || offset + length > document.getTextLength()) {
            sessions.remove(document);
            return;
        }

        selfEditing.add(document);
        try {
            WriteCommandAction.runWriteCommandAction(editor.getProject(), () -> {
                document.replaceString(offset, offset + length, text);
                editor.getCaretModel().getPrimaryCaret().moveToOffset(offset + text.length());
            });
        } finally {
            selfEditing.remove(document);
        }

        session.index = index;
        session.length = text.length();
    }

    private void dispatch(Editor editor) {
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            List<String> choices = CompletionService.getInstance().fetchCompletions(editor);
            if (choices.isEmpty()) {
                return;
            }
            ApplicationManager.getApplication().invokeLater(() -> {
                if (!editor.isDisposed()) {
                    insert(editor, choices, 0);
                }
            });
        });
    }

    private void insert(Editor editor, List<String> choices, int index) {
        Document document = editor.getDocument();
        int offset = Math.min(editor.getCaretModel().getPrimaryCaret().getOffset(), document.getTextLength());
        String text = choices.get(index);

        selfEditing.add(document);
        try {
            WriteCommandAction.runWriteCommandAction(editor.getProject(), () -> {
                document.insertString(offset, text);
                editor.getCaretModel().getPrimaryCaret().moveToOffset(offset + text.length());
            });
        } finally {
            selfEditing.remove(document);
        }

        sessions.put(document, new CompletionSession(choices, index, offset, text.length()));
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
        sessions.clear();
        selfEditing.clear();
        scheduler.shutdownNow();
    }
}