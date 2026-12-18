package com.wizardlybump17.codecompletion.completion;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.Inlay;
import com.intellij.openapi.editor.InlayModel;
import com.intellij.openapi.editor.event.CaretEvent;
import com.intellij.openapi.editor.event.CaretListener;
import com.intellij.openapi.editor.event.DocumentEvent;
import com.intellij.openapi.editor.event.DocumentListener;
import com.intellij.openapi.editor.event.EditorFactoryEvent;
import com.intellij.openapi.editor.event.EditorFactoryListener;
import com.wizardlybump17.codecompletion.settings.CodeCompletionSettings;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

@Service(Service.Level.APP)
public final class CompletionManager implements Disposable {

    private static final Logger LOGGER = Logger.getInstance(CompletionManager.class);

    private final AtomicBoolean started = new AtomicBoolean(false);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "code-completion");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<Document, Editor> editorsByDocument = new ConcurrentHashMap<>();
    private final Map<Document, ScheduledFuture<?>> pendingByDocument = new ConcurrentHashMap<>();
    private final Map<Document, CompletableFuture<?>> inFlightByDocument = new ConcurrentHashMap<>();
    private final Map<Document, Suggestion> suggestions = new ConcurrentHashMap<>();
    private final Map<Document, Inlay<?>> inlays = new ConcurrentHashMap<>();
    private final Map<Document, Inlay<?>> spacers = new ConcurrentHashMap<>();
    private final Map<Document, AtomicLong> requestIds = new ConcurrentHashMap<>();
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
                forget(event.getEditor().getDocument());
            }
        }, this);

        EditorFactory.getInstance().getEventMulticaster().addDocumentListener(new DocumentListener() {
            @Override
            public void documentChanged(@NotNull DocumentEvent event) {
                onDocumentChanged(event.getDocument());
            }
        }, this);

        EditorFactory.getInstance().getEventMulticaster().addCaretListener(new CaretListener() {
            @Override
            public void caretPositionChanged(@NotNull CaretEvent event) {
                onCaretMoved(event.getEditor());
            }
        }, this);
    }

    private void onDocumentChanged(Document document) {
        if (selfEditing.contains(document)) {
            return;
        }

        clearSuggestion(document);
        cancelInFlight(document);

        CodeCompletionSettings settings = CodeCompletionSettings.getInstance();
        if (!settings.isAutoCompleteEnabled()) {
            return;
        }

        Editor editor = editorsByDocument.get(document);
        if (editor == null || editor.isDisposed()) {
            return;
        }

        int caretOffset = editor.getCaretModel().getPrimaryCaret().getOffset();
        long delay = settings.getAutoCompleteDelayMillis();
        cancelPending(document);
        ScheduledFuture<?> future = scheduler.schedule(() -> {
            pendingByDocument.remove(document);
            if (!editor.isDisposed()
                    && editor.getCaretModel().getPrimaryCaret().getOffset() == caretOffset) {
                dispatch(editor);
            }
        }, delay, TimeUnit.MILLISECONDS);
        pendingByDocument.put(document, future);
    }

    private void onCaretMoved(Editor editor) {
        if (editor.isDisposed()) {
            return;
        }

        Document document = editor.getDocument();
        cancelInFlight(document);

        Suggestion suggestion = suggestions.get(document);
        if (suggestion != null
                && editor.getCaretModel().getPrimaryCaret().getOffset() != suggestion.getOffset()) {
            clearSuggestion(document);
        }
    }

    public void triggerManual(Editor editor) {
        if (!editor.isDisposed()) {
            dispatch(editor);
        }
    }

    public boolean hasSuggestion(Editor editor) {
        return !editor.isDisposed() && suggestions.containsKey(editor.getDocument());
    }

    public boolean hasAlternatives(Editor editor) {
        if (editor.isDisposed()) {
            return false;
        }
        Suggestion suggestion = suggestions.get(editor.getDocument());
        return suggestion != null && suggestion.hasAlternatives();
    }

    public void cycle(Editor editor, int delta) {
        if (editor.isDisposed()) {
            return;
        }

        Document document = editor.getDocument();
        Suggestion suggestion = suggestions.get(document);
        if (suggestion == null || !suggestion.hasAlternatives()) {
            return;
        }

        suggestion.cycle(delta);
        render(editor, suggestion);
    }

    public void accept(Editor editor) {
        if (editor.isDisposed()) {
            return;
        }

        Document document = editor.getDocument();
        Suggestion suggestion = suggestions.remove(document);
        if (suggestion == null) {
            return;
        }
        disposeInlay(inlays, document);
        disposeInlay(spacers, document);

        selfEditing.add(document);
        try {
            WriteCommandAction.runWriteCommandAction(editor.getProject(), () -> {
                document.insertString(suggestion.getOffset(), suggestion.getText());
                editor.getCaretModel().getPrimaryCaret().moveToOffset(suggestion.getOffset() + suggestion.getText().length());
            });
        } finally {
            selfEditing.remove(document);
        }
    }

    public void dismiss(Editor editor) {
        if (!editor.isDisposed()) {
            clearSuggestion(editor.getDocument());
        }
    }

    private void dispatch(Editor editor) {
        ApplicationManager.getApplication().invokeLater(() -> {
            if (!editor.isDisposed()) {
                startRequest(editor);
            }
        });
    }

    private void startRequest(Editor editor) {
        Document document = editor.getDocument();
        int offset = editor.getCaretModel().getPrimaryCaret().getOffset();
        cancelInFlight(document);
        long requestId = nextRequestId(document);
        LOGGER.info("Starting completion request at offset " + offset);

        AtomicReference<CompletableFuture<?>> lastRaw = new AtomicReference<>();
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            CompletableFuture<List<String>> future = CompletionService.getInstance()
                    .fetchCompletionsAsync(editor,
                            () -> !isCurrentRequest(document, requestId),
                            raw -> {
                                lastRaw.set(raw);
                                inFlightByDocument.put(document, raw);
                            });
            future.whenComplete((choices, error) -> {
                CompletableFuture<?> raw = lastRaw.get();
                if (raw != null) {
                    inFlightByDocument.remove(document, raw);
                }
                if (error != null || choices == null || choices.isEmpty()) {
                    return;
                }
                LOGGER.info("Completion request finished with " + choices.size() + " choices");
                ApplicationManager.getApplication().invokeLater(() -> {
                    if (!editor.isDisposed() && isCurrentRequest(document, requestId)) {
                        showSuggestion(editor, choices, offset);
                    }
                });
            });
        });
    }

    private void showSuggestion(Editor editor, List<String> choices, int offset) {
        Document document = editor.getDocument();
        if (offset < 0 || offset > document.getTextLength()) {
            LOGGER.info("Skipping suggestion: offset " + offset + " out of range (length " + document.getTextLength() + ")");
            return;
        }

        boolean merge = CodeCompletionSettings.getInstance().isMergeSuggestionsEnabled();
        String existing = document.getCharsSequence().subSequence(offset, document.getTextLength()).toString();
        List<String> merged = new ArrayList<>(choices.size());
        for (String choice : choices) {
            String text = merge ? SuggestionMerger.merge(choice, existing) : choice;
            if (!text.isBlank()) {
                merged.add(text);
            }
        }
        if (merged.isEmpty()) {
            LOGGER.info("Skipping suggestion: fully merged into the existing code");
            return;
        }

        clearSuggestion(document);
        Suggestion suggestion = new Suggestion(merged, offset);
        suggestions.put(document, suggestion);
        render(editor, suggestion);
        LOGGER.info("Displayed suggestion with " + merged.size() + " choices, " + suggestion.getLineCount() + " lines");
    }

    private void render(Editor editor, Suggestion suggestion) {
        Document document = editor.getDocument();
        disposeInlay(inlays, document);
        disposeInlay(spacers, document);

        InlayModel inlayModel = editor.getInlayModel();
        try {
            Inlay<?> inline = inlayModel.addInlineElement(suggestion.getOffset(), true, new SuggestionRenderer(suggestion));
            if (inline != null) {
                inlays.put(document, inline);
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to add inline inlay", e);
        }

        int lineCount = suggestion.getLineCount();
        if (lineCount > 1) {
            Inlay<?> spacer = inlayModel.addBlockElement(suggestion.getOffset(), true, false, 0,
                    new SuggestionSpacer((lineCount - 1) * editor.getLineHeight()));
            if (spacer != null) {
                spacers.put(document, spacer);
            }
        }

        editor.getContentComponent().repaint();
    }

    private void clearSuggestion(Document document) {
        suggestions.remove(document);
        disposeInlay(inlays, document);
        disposeInlay(spacers, document);
    }

    private static void disposeInlay(Map<Document, Inlay<?>> inlays, Document document) {
        Inlay<?> inlay = inlays.remove(document);
        if (inlay != null) {
            inlay.dispose();
        }
    }

    private long nextRequestId(Document document) {
        return requestIds.computeIfAbsent(document, key -> new AtomicLong()).incrementAndGet();
    }

    private boolean isCurrentRequest(Document document, long requestId) {
        AtomicLong current = requestIds.get(document);
        return current != null && current.get() == requestId;
    }

    private void cancelPending(Document document) {
        ScheduledFuture<?> future = pendingByDocument.remove(document);
        if (future != null) {
            future.cancel(false);
        }
    }

    private void cancelInFlight(Document document) {
        CompletableFuture<?> future = inFlightByDocument.remove(document);
        if (future != null) {
            future.cancel(true);
            requestIds.computeIfAbsent(document, key -> new AtomicLong()).incrementAndGet();
        }
    }

    private void forget(Document document) {
        editorsByDocument.remove(document);
        cancelPending(document);
        cancelInFlight(document);
        clearSuggestion(document);
        requestIds.remove(document);
        selfEditing.remove(document);
    }

    @Override
    public void dispose() {
        for (ScheduledFuture<?> future : pendingByDocument.values()) {
            future.cancel(false);
        }
        pendingByDocument.clear();
        for (CompletableFuture<?> future : inFlightByDocument.values()) {
            future.cancel(true);
        }
        inFlightByDocument.clear();
        editorsByDocument.clear();
        suggestions.clear();
        for (Inlay<?> inlay : inlays.values()) {
            inlay.dispose();
        }
        inlays.clear();
        for (Inlay<?> inlay : spacers.values()) {
            inlay.dispose();
        }
        spacers.clear();
        requestIds.clear();
        selfEditing.clear();
        scheduler.shutdownNow();
    }
}