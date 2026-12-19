package com.wizardlybump17.codecompletion.completion;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.wizardlybump17.codecompletion.settings.CodeCompletionSettings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

@Service(Service.Level.APP)
public final class CompletionService {

    private static final Logger LOGGER = Logger.getInstance(CompletionService.class);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    public static CompletionService getInstance() {
        return ApplicationManager.getApplication().getService(CompletionService.class);
    }

    /**
     * Fetches completions asynchronously so the caller can cancel the underlying HTTP request.
     *
     * @param editor       the editor to build the prompt from
     * @param isCancelled  consulted before every HTTP attempt; when it returns {@code true} no
     *                     further request is issued and an empty result is produced
     * @param tracker      invoked with each raw HTTP future right before it is sent, so the caller
     *                     can keep a reference and cancel it
     */
    @NotNull
    public CompletableFuture<List<String>> fetchCompletionsAsync(@NotNull Editor editor,
                                                                 @NotNull BooleanSupplier isCancelled,
                                                                 @NotNull Consumer<CompletableFuture<?>> tracker) {
        CodeCompletionSettings settings = CodeCompletionSettings.getInstance();
        String endpoint = settings.getEndpoint();
        if (endpoint.isBlank()) {
            return CompletableFuture.completedFuture(List.of());
        }

        String prompt;
        String existing;
        try {
            prompt = ReadAction.nonBlocking(() -> buildPrompt(editor, settings)).executeSynchronously();
            String textAfterCaret = ReadAction.nonBlocking(() -> existingFromCaret(editor)).executeSynchronously();
            // with merging turned off the existing code is not compared against, so nothing merges away
            existing = settings.isMergeSuggestionsEnabled() ? textAfterCaret : "";
        } catch (Exception e) {
            LOGGER.warn("Failed to build completion prompt", e);
            return CompletableFuture.completedFuture(List.of());
        }

        int count = Math.max(1, settings.getChoiceCount());
        int maxRequests = Math.max(1, settings.getMaxRequests());
        return collectUntilFull(new ArrayList<>(), count, 0, maxRequests, existing, endpoint, settings, prompt, isCancelled, tracker);
    }

    /**
     * Keeps requesting completions until {@code count} distinct choices have been collected, the
     * configured absolute maximum number of requests has been spent, the request is cancelled, or a
     * request stops producing new choices. Choices that duplicate one already collected, or that merge
     * away against the text already at the caret, are dropped and their slot refilled by another
     * request. Every request after the first one shifts the sampling parameters by their configured
     * step, so follow-ups explore a different part of the distribution.
     *
     * @param attempt zero-based index of the request about to be issued
     */
    @NotNull
    private CompletableFuture<List<String>> collectUntilFull(@NotNull List<String> collected,
                                                             int count,
                                                             int attempt,
                                                             int maxRequests,
                                                             @NotNull String existing,
                                                             @NotNull String endpoint,
                                                             @NotNull CodeCompletionSettings settings,
                                                             @NotNull String prompt,
                                                             @NotNull BooleanSupplier isCancelled,
                                                             @NotNull Consumer<CompletableFuture<?>> tracker) {
        if (collected.size() >= count || attempt >= maxRequests || isCancelled.getAsBoolean()) {
            return CompletableFuture.completedFuture(collected);
        }

        int remaining = count - collected.size();
        String reason = collected.isEmpty()
                ? "no choices collected yet"
                : "still need " + remaining + " more distinct choice(s)";
        return postAsync(endpoint, settings, prompt, remaining, attempt, collected, maxRequests, reason, isCancelled, tracker)
                .thenCompose(batch -> {
                    int added = ChoiceFilter.addNew(collected, batch, existing);
                    if (collected.size() >= count || isCancelled.getAsBoolean() || attempt + 1 >= maxRequests) {
                        return CompletableFuture.completedFuture(collected);
                    }
                    if (added == 0 && remaining > 1) {
                        // the server may refuse n > 1, so ask for a single choice instead
                        return postAsync(endpoint, settings, prompt, 1, attempt + 1, collected, maxRequests,
                                "the previous request yielded no new choice, asking for a single choice instead",
                                isCancelled, tracker)
                                .thenCompose(single -> {
                                    if (ChoiceFilter.addNew(collected, single, existing) == 0
                                            || collected.size() >= count
                                            || isCancelled.getAsBoolean()
                                            || attempt + 2 >= maxRequests) {
                                        return CompletableFuture.completedFuture(collected);
                                    }
                                    return collectUntilFull(collected, count, attempt + 2, maxRequests, existing, endpoint, settings, prompt, isCancelled, tracker);
                                });
                    }
                    return collectUntilFull(collected, count, attempt + 1, maxRequests, existing, endpoint, settings, prompt, isCancelled, tracker);
                });
    }

    @NotNull
    private CompletableFuture<List<String>> postAsync(String endpoint,
                                                      CodeCompletionSettings settings,
                                                      String prompt,
                                                      int count,
                                                      int attempt,
                                                      @NotNull List<String> collected,
                                                      int maxRequests,
                                                      @NotNull String reason,
                                                      @NotNull BooleanSupplier isCancelled,
                                                      @NotNull Consumer<CompletableFuture<?>> tracker) {
        if (isCancelled.getAsBoolean()) {
            return CompletableFuture.completedFuture(List.of());
        }

        LOGGER.debug("Sending completion request #" + (attempt + 1) + " (attempt " + attempt + " of at most " + maxRequests + ")"
                + "\nWhy: " + reason
                + "\nAsking for " + count + " choice(s), collected so far (" + collected.size() + "): " + collected);

        try {
            JsonObject body = new JsonObject();
            body.addProperty("model", settings.getModel());

            body.addProperty("max_tokens", settings.getMaxOutputTokens());

            body.addProperty("prompt", prompt);
            if (count > 1) {
                body.addProperty("n", count);
            }

            addIfPresent(body, "temperature",
                    SamplingAdjustments.adjust(settings.getTemperature(), settings.getTemperatureStep(), attempt, 0.0, null));
            addIfPresent(body, "top_p",
                    SamplingAdjustments.adjust(settings.getTopP(), settings.getTopPStep(), attempt, 0.0, 1.0));
            addIfPresent(body, "top_k",
                    SamplingAdjustments.adjustInt(settings.getTopK(), settings.getTopKStep(), attempt, 1, null));
            addIfPresent(body, "repetition_penalty",
                    SamplingAdjustments.adjust(settings.getRepetitionPenalty(), settings.getRepetitionPenaltyStep(), attempt, null, null));
            addIfPresent(body, "presence_penalty",
                    SamplingAdjustments.adjust(settings.getPresencePenalty(), settings.getPresencePenaltyStep(), attempt, null, null));
            addIfPresent(body, "frequency_penalty",
                    SamplingAdjustments.adjust(settings.getFrequencyPenalty(), settings.getFrequencyPenaltyStep(), attempt, null, null));

            String requestBody = body.toString();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint.trim()))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            LOGGER.debug("Completion HTTP request: " + request.method() + " " + request.uri()
                    + "\nHeaders: " + request.headers().map()
                    + "\nBody: " + requestBody);

            CompletableFuture<HttpResponse<String>> raw =
                    httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            tracker.accept(raw);

            return raw.handle((response, error) -> {
                if (error != null) {
                    if (!isCancellation(error)) {
                        LOGGER.warn("Failed to fetch completions from " + endpoint, error);
                    }
                    return List.<String>of();
                }
                if (response.statusCode() / 100 != 2) {
                    LOGGER.warn("Completion endpoint returned " + response.statusCode() + ": " + response.body());
                    return List.<String>of();
                }
                return extractChoices(response.body());
            });
        } catch (Exception e) {
            LOGGER.warn("Failed to fetch completions from " + endpoint, e);
            return CompletableFuture.completedFuture(List.of());
        }
    }

    private static void addIfPresent(@NotNull JsonObject body, @NotNull String name, @Nullable Object value) {
        if (value != null) {
            body.addProperty(name, (Number) value);
        }
    }

    private static boolean isCancellation(@NotNull Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null
                ? error.getCause()
                : error;
        return cause instanceof CancellationException;
    }

    @Nullable
    private static String buildPrompt(@NotNull Editor editor, @NotNull CodeCompletionSettings settings) {
        Document document = editor.getDocument();
        int length = document.getTextLength();
        int offset = Math.min(editor.getCaretModel().getPrimaryCaret().getOffset(), length);

        String before = document.getCharsSequence().subSequence(0, offset).toString();
        String after = document.getCharsSequence().subSequence(offset, length).toString();

        String prefix = takeTailLines(before, settings.getPrefixLines());
        String suffix = takeHeadLines(after, settings.getSuffixLines());

        LOGGER.debug("Completion request prefix: " + prefix);
        LOGGER.debug("Completion request suffix: " + suffix);

        return settings.getPromptTemplate()
                .replace("{prefix}", prefix)
                .replace("{suffix}", suffix)
                .replace("{file}", filePath(editor));
    }

    @NotNull
    private static String filePath(@NotNull Editor editor) {
        VirtualFile file = FileDocumentManager.getInstance().getFile(editor.getDocument());
        return file == null ? "" : file.getPath();
    }

    /** The text already present from the caret to the end of the document. */
    @NotNull
    private static String existingFromCaret(@NotNull Editor editor) {
        Document document = editor.getDocument();
        int length = document.getTextLength();
        int offset = Math.min(editor.getCaretModel().getPrimaryCaret().getOffset(), length);
        return document.getCharsSequence().subSequence(offset, length).toString();
    }

    private static String takeTailLines(String text, int lines) {
        if (lines <= 0) {
            return "";
        }
        List<String> all = splitLines(text);
        int from = Math.max(0, all.size() - lines);
        return String.join("\n", all.subList(from, all.size()));
    }

    private static String takeHeadLines(String text, int lines) {
        if (lines <= 0) {
            return "";
        }
        List<String> all = splitLines(text);
        int to = Math.min(all.size(), lines);
        return String.join("\n", all.subList(0, to));
    }

    private static List<String> splitLines(String text) {
        List<String> result = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                result.add(text.substring(start, i));
                start = i + 1;
            }
        }
        result.add(text.substring(start));
        return result;
    }

    @NotNull
    private static List<String> extractChoices(String responseBody) {
        try {
            JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
            JsonArray choices = root.getAsJsonArray("choices");
            if (choices == null || choices.isEmpty()) {
                return List.of();
            }

            List<String> result = new ArrayList<>(choices.size());
            for (JsonElement element : choices) {
                JsonElement text = element.getAsJsonObject().get("text");
                if (text != null && !text.isJsonNull()) {
                    String value = text.getAsString();
                    if (!value.isBlank()) {
                        result.add(value);
                    }
                }
            }
            LOGGER.debug("Completion response choices (" + result.size() + "): " + result);
            return result;
        } catch (Exception e) {
            LOGGER.warn("Failed to parse completion response", e);
            return List.of();
        }
    }
}