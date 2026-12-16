package com.wizardlybump17.codecompletion.completion;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.editor.Caret;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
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

@Service(Service.Level.APP)
public final class CompletionService {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    public static CompletionService getInstance() {
        return ApplicationManager.getApplication().getService(CompletionService.class);
    }

    @Nullable
    public String fetchCompletion(@NotNull Editor editor) {
        CodeCompletionSettings settings = CodeCompletionSettings.getInstance();
        String endpoint = settings.getEndpoint();
        if (endpoint.isBlank()) {
            return null;
        }

        try {
            Callable<String> promptTask = () -> buildPrompt(editor, settings);
            String prompt = ReadAction.nonBlocking(promptTask).executeSynchronously();

            JsonObject body = new JsonObject();
            body.addProperty("model", settings.getModel());
            body.addProperty("max_tokens", settings.getMaxOutputTokens());

            JsonArray messages = new JsonArray();
            JsonObject message = new JsonObject();
            message.addProperty("role", "user");
            message.addProperty("content", prompt);
            messages.add(message);
            body.add("messages", messages);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(completionsUrl(endpoint)))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                return null;
            }
            return extractContent(response.body());
        } catch (Exception e) {
            return null;
        }
    }

    public void insertAtCaret(@NotNull Editor editor, @NotNull String text) {
        ApplicationManager.getApplication().invokeLater(() -> {
            if (editor.isDisposed()) {
                return;
            }
            WriteCommandAction.runWriteCommandAction(editor.getProject(), () -> {
                Document document = editor.getDocument();
                Caret caret = editor.getCaretModel().getPrimaryCaret();
                int offset = Math.min(caret.getOffset(), document.getTextLength());
                document.insertString(offset, text);
                caret.moveToOffset(offset + text.length());
            });
        });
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

        return settings.getPromptTemplate()
                .replace("{prefix}", prefix)
                .replace("{suffix}", suffix);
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

    private static String completionsUrl(String endpoint) {
        String trimmed = endpoint.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (trimmed.endsWith("/chat/completions")) {
            return trimmed;
        }
        return trimmed + "/chat/completions";
    }

    @Nullable
    private static String extractContent(String responseBody) {
        try {
            JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
            JsonArray choices = root.getAsJsonArray("choices");
            if (choices == null || choices.isEmpty()) {
                return null;
            }
            JsonObject choice = choices.get(0).getAsJsonObject();
            JsonObject message = choice.getAsJsonObject("message");
            if (message == null || !message.has("content")) {
                return null;
            }
            return message.get("content").getAsString();
        } catch (Exception e) {
            return null;
        }
    }
}