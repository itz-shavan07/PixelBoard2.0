package com.akshaykadam.pixelboard.extension.ai;

/**
 * Providers supported by PixelBoard's provider-neutral AI layer.
 *
 * This enum deliberately contains no credentials, URLs, or SDK dependencies.
 * Provider-specific networking belongs in separately reviewed adapters.
 */
public enum AiProviderType {
    GEMINI(true),
    OPENAI(true),
    CUSTOM_CLOUD(true),
    ON_DEVICE(false);

    private final boolean cloud;

    AiProviderType(boolean cloud) {
        this.cloud = cloud;
    }

    public boolean isCloud() {
        return cloud;
    }
}
