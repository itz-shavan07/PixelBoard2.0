package com.akshaykadam.pixelboard.extension.ai;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.EnumMap;
import java.util.Map;

/**
 * Provider-neutral AI request router for PixelBoard.
 *
 * This first implementation establishes safe routing rules only. Concrete
 * Gemini, OpenAI, custom-cloud, and on-device adapters are added separately
 * after their authentication, transport, and privacy requirements are audited.
 */
public final class AiProviderManager {
    public enum Error {
        INVALID_REQUEST,
        USER_ACTION_REQUIRED,
        CLOUD_CONSENT_REQUIRED,
        PROVIDER_UNAVAILABLE,
        PROVIDER_ERROR
    }

    public interface Callback {
        void onSuccess(AiProviderType provider, String text);

        void onFailure(Error error, Throwable cause);
    }

    private final Map<AiProviderType, AiProviderAdapter> adapters =
            new EnumMap<AiProviderType, AiProviderAdapter>(AiProviderType.class);
    private final AiProviderPolicy policy;

    public AiProviderManager(AiProviderPolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("policy must not be null");
        }
        this.policy = policy;
    }

    /**
     * Creates a router using the user's saved AI preferences.
     * Provider adapters must still be registered by the integration layer.
     */
    public static AiProviderManager fromSettings(Context context) {
        SharedPreferences preferences = AiRuntimeSettings.preferences(context);
        AiRuntimeSettings.ensureDefaults(preferences);
        return new AiProviderManager(
                AiRuntimeSettings.buildProviderPolicy(preferences));
    }

    /**
     * Executes using the current saved cloud-consent setting.
     * The caller must invoke this only from an explicit user action.
     */
    public void executeWithSavedConsent(
            Context context,
            AiRequest request,
            boolean userInitiated,
            Callback callback) {
        SharedPreferences preferences = AiRuntimeSettings.preferences(context);
        execute(
                request,
                userInitiated,
                AiRuntimeSettings.hasCloudConsent(preferences),
                callback);
    }

    public synchronized void register(AiProviderAdapter adapter) {
        if (adapter == null || adapter.getProviderType() == null) {
            throw new IllegalArgumentException("adapter and provider type are required");
        }
        adapters.put(adapter.getProviderType(), adapter);
    }

    public synchronized void unregister(AiProviderType provider) {
        if (provider != null) {
            adapters.remove(provider);
        }
    }

    public void execute(
            AiRequest request,
            boolean userInitiated,
            boolean cloudConsentGranted,
            final Callback callback) {
        if (callback == null) {
            throw new IllegalArgumentException("callback must not be null");
        }
        if (request == null || request.getText().trim().isEmpty()) {
            callback.onFailure(Error.INVALID_REQUEST, null);
            return;
        }
        if (!userInitiated) {
            callback.onFailure(Error.USER_ACTION_REQUIRED, null);
            return;
        }

        AiProviderAdapter selected = policy.getPreferredProvider() == AiProviderType.ON_DEVICE
                && !policy.isOnDeviceEnabled()
                ? null : findAvailable(policy.getPreferredProvider());
        boolean cloudConsentMissing = selected != null
                && selected.getProviderType().isCloud()
                && !cloudConsentGranted;

        // In hybrid mode, missing cloud consent routes to local processing only
        // when the user has explicitly enabled that fallback in settings.
        if ((selected == null || cloudConsentMissing)
                && policy.isOnDeviceEnabled()
                && policy.isOnDeviceFallbackAllowed()
                && policy.getPreferredProvider() != AiProviderType.ON_DEVICE) {
            AiProviderAdapter local = findAvailable(AiProviderType.ON_DEVICE);
            if (local != null) {
                selected = local;
                cloudConsentMissing = false;
            }
        }
        if (selected == null) {
            callback.onFailure(Error.PROVIDER_UNAVAILABLE, null);
            return;
        }
        if (selected.getProviderType().isCloud() && !cloudConsentGranted) {
            callback.onFailure(Error.CLOUD_CONSENT_REQUIRED, null);
            return;
        }

        final AiProviderType provider = selected.getProviderType();
        try {
            selected.generate(request, new AiProviderAdapter.Callback() {
                @Override
                public void onSuccess(String text) {
                    callback.onSuccess(provider, text == null ? "" : text);
                }

                @Override
                public void onFailure(Throwable error) {
                    callback.onFailure(Error.PROVIDER_ERROR, error);
                }
            });
        } catch (RuntimeException error) {
            callback.onFailure(Error.PROVIDER_ERROR, error);
        }
    }

    private synchronized AiProviderAdapter findAvailable(AiProviderType provider) {
        AiProviderAdapter adapter = adapters.get(provider);
        return adapter != null && adapter.isAvailable() ? adapter : null;
    }
}
