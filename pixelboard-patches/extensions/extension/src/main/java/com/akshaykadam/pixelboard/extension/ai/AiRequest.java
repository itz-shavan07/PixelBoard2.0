package com.akshaykadam.pixelboard.extension.ai;

/**
 * Immutable, provider-neutral AI request.
 *
 * The request intentionally excludes API keys, account identifiers, and
 * implicit clipboard/screen context. Callers must pass only text the user
 * deliberately selected for the requested operation.
 */
public final class AiRequest {
    private final AiTask task;
    private final String text;
    private final String sourceLanguage;
    private final String targetLanguage;
    private final String tone;
    private final String instruction;

    public AiRequest(
            AiTask task,
            String text,
            String sourceLanguage,
            String targetLanguage,
            String tone,
            String instruction) {
        if (task == null) {
            throw new IllegalArgumentException("task must not be null");
        }
        this.task = task;
        this.text = text == null ? "" : text;
        this.sourceLanguage = safe(sourceLanguage);
        this.targetLanguage = safe(targetLanguage);
        this.tone = safe(tone);
        this.instruction = safe(instruction);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    public AiTask getTask() {
        return task;
    }

    public String getText() {
        return text;
    }

    public String getSourceLanguage() {
        return sourceLanguage;
    }

    public String getTargetLanguage() {
        return targetLanguage;
    }

    public String getTone() {
        return tone;
    }

    public String getInstruction() {
        return instruction;
    }
}
