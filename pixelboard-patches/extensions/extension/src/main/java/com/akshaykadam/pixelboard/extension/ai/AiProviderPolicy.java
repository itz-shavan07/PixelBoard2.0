package com.akshaykadam.pixelboard.extension.ai;

/**
 * Explicit provider routing preferences.
 *
 * Local processing and local fallback are separate controls. Disabling local
 * processing must prevent both direct on-device execution and hybrid fallback.
 */
public final class AiProviderPolicy {
    private final AiProviderType preferredProvider;
    private final boolean allowOnDeviceFallback;
    private final boolean onDeviceEnabled;

    /**
     * Backwards-compatible constructor for callers that treat local execution
     * as enabled whenever it is the preferred provider or fallback.
     */
    public AiProviderPolicy(
            AiProviderType preferredProvider,
            boolean allowOnDeviceFallback) {
        this(preferredProvider, allowOnDeviceFallback,
                preferredProvider == AiProviderType.ON_DEVICE || allowOnDeviceFallback);
    }

    public AiProviderPolicy(
            AiProviderType preferredProvider,
            boolean allowOnDeviceFallback,
            boolean onDeviceEnabled) {
        if (preferredProvider == null) {
            throw new IllegalArgumentException("preferredProvider must not be null");
        }
        this.preferredProvider = preferredProvider;
        this.allowOnDeviceFallback = allowOnDeviceFallback;
        this.onDeviceEnabled = onDeviceEnabled;
    }

    public AiProviderType getPreferredProvider() {
        return preferredProvider;
    }

    public boolean isOnDeviceFallbackAllowed() {
        return allowOnDeviceFallback && onDeviceEnabled;
    }

    public boolean isOnDeviceEnabled() {
        return onDeviceEnabled;
    }
}
