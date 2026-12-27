package com.akshaykadam.pixelboard.extension.ai;

/**
 * Contract implemented by cloud and on-device AI providers.
 *
 * Implementations must perform work asynchronously and invoke exactly one
 * callback. Cloud adapters must not transmit requests until the manager has
 * confirmed user action and cloud consent.
 */
public interface AiProviderAdapter {
    AiProviderType getProviderType();

    boolean isAvailable();

    void generate(AiRequest request, Callback callback);

    interface Callback {
        void onSuccess(String text);

        void onFailure(Throwable error);
    }
}
