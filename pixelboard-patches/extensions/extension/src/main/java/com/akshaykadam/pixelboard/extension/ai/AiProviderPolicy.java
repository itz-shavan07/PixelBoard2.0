package com.akshaykadam.pixelboard.extension.ai;

/**
 * Explicit provider routing preferences.
 *
 * Local fallback is opt-in: PixelBoard must never silently move private text
 * from a selected cloud provider to a different execution environment.
 */
public final class AiProviderPolicy {
    private final AiProviderType preferredProvider;
    private final boolean allowOnDeviceFallback;

    public AiProviderPolicy(
            AiProviderType preferredProvider,
            boolean allowOnDeviceFallback) {
        if (preferredProvider == null) {
            throw new IllegalArgumentException("preferredProvider must not be null");
        }
        this.preferredProvider = preferredProvider;
        this.allowOnDeviceFallback = allowOnDeviceFallback;
    }

    public AiProviderType getPreferredProvider() {
        return preferredProvider;
    }

    public boolean isOnDeviceFallbackAllowed() {
        return allowOnDeviceFallback;
    }
}
