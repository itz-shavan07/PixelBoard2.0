package com.akshaykadam.pixelboard.extension.ai;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persistent user controls for PixelBoard's AI processing.
 *
 * Defaults are privacy-first: hybrid routing is selected, but cloud consent
 * remains off until the user explicitly enables it. Local execution can be
 * enabled independently and only works when a compatible local adapter exists.
 */
public final class AiRuntimeSettings {
    public static final String PREF_FILE = "pixelboard_ai_runtime";
    public static final String KEY_CONNECTION_MODE = "connection_mode";
    public static final String KEY_CLOUD_PROVIDER = "cloud_provider";
    public static final String KEY_ON_DEVICE_ENABLED = "on_device_enabled";
    public static final String KEY_CLOUD_CONSENT = "cloud_consent";

    public static final String MODE_HYBRID = "HYBRID";
    public static final String MODE_CLOUD_ONLY = "CLOUD_ONLY";
    public static final String MODE_ON_DEVICE_ONLY = "ON_DEVICE_ONLY";

    public static final String DEFAULT_CONNECTION_MODE = MODE_HYBRID;
    public static final AiProviderType DEFAULT_CLOUD_PROVIDER = AiProviderType.GEMINI;
    public static final boolean DEFAULT_ON_DEVICE_ENABLED = true;
    public static final boolean DEFAULT_CLOUD_CONSENT = false;

    private AiRuntimeSettings() {
    }

    public static SharedPreferences preferences(Context context) {
        if (context == null) {
            return null;
        }
        Context app = context.getApplicationContext();
        Context target = app != null ? app : context;
        return target.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
    }

    public static void ensureDefaults(SharedPreferences preferences) {
        if (preferences == null) {
            return;
        }
        SharedPreferences.Editor editor = null;
        if (!preferences.contains(KEY_CONNECTION_MODE)) {
            editor = preferences.edit();
            editor.putString(KEY_CONNECTION_MODE, DEFAULT_CONNECTION_MODE);
        }
        if (!preferences.contains(KEY_CLOUD_PROVIDER)) {
            if (editor == null) editor = preferences.edit();
            editor.putString(KEY_CLOUD_PROVIDER, DEFAULT_CLOUD_PROVIDER.name());
        }
        if (!preferences.contains(KEY_ON_DEVICE_ENABLED)) {
            if (editor == null) editor = preferences.edit();
            editor.putBoolean(KEY_ON_DEVICE_ENABLED, DEFAULT_ON_DEVICE_ENABLED);
        }
        if (!preferences.contains(KEY_CLOUD_CONSENT)) {
            if (editor == null) editor = preferences.edit();
            editor.putBoolean(KEY_CLOUD_CONSENT, DEFAULT_CLOUD_CONSENT);
        }
        if (editor != null) {
            editor.apply();
        }
    }

    public static String readConnectionMode(SharedPreferences preferences) {
        if (preferences == null) return DEFAULT_CONNECTION_MODE;
        String value = preferences.getString(KEY_CONNECTION_MODE, DEFAULT_CONNECTION_MODE);
        return isConnectionMode(value) ? value : DEFAULT_CONNECTION_MODE;
    }

    public static void writeConnectionMode(SharedPreferences preferences, String value) {
        if (preferences != null && isConnectionMode(value)) {
            preferences.edit().putString(KEY_CONNECTION_MODE, value).apply();
        }
    }

    public static AiProviderType readCloudProvider(SharedPreferences preferences) {
        if (preferences == null) return DEFAULT_CLOUD_PROVIDER;
        try {
            AiProviderType provider = AiProviderType.valueOf(
                    preferences.getString(KEY_CLOUD_PROVIDER, DEFAULT_CLOUD_PROVIDER.name()));
            return provider.isCloud() ? provider : DEFAULT_CLOUD_PROVIDER;
        } catch (RuntimeException ignored) {
            return DEFAULT_CLOUD_PROVIDER;
        }
    }

    public static void writeCloudProvider(
            SharedPreferences preferences, AiProviderType provider) {
        if (preferences != null && provider != null && provider.isCloud()) {
            preferences.edit().putString(KEY_CLOUD_PROVIDER, provider.name()).apply();
        }
    }

    public static boolean isOnDeviceEnabled(SharedPreferences preferences) {
        return preferences == null ? DEFAULT_ON_DEVICE_ENABLED
                : preferences.getBoolean(KEY_ON_DEVICE_ENABLED, DEFAULT_ON_DEVICE_ENABLED);
    }

    public static void setOnDeviceEnabled(SharedPreferences preferences, boolean enabled) {
        if (preferences != null) {
            preferences.edit().putBoolean(KEY_ON_DEVICE_ENABLED, enabled).apply();
        }
    }

    public static boolean hasCloudConsent(SharedPreferences preferences) {
        return preferences != null
                && preferences.getBoolean(KEY_CLOUD_CONSENT, DEFAULT_CLOUD_CONSENT);
    }

    public static void setCloudConsent(SharedPreferences preferences, boolean consent) {
        if (preferences != null) {
            preferences.edit().putBoolean(KEY_CLOUD_CONSENT, consent).apply();
        }
    }

    public static AiProviderPolicy buildProviderPolicy(SharedPreferences preferences) {
        String mode = readConnectionMode(preferences);
        boolean onDeviceEnabled = isOnDeviceEnabled(preferences);
        if (MODE_ON_DEVICE_ONLY.equals(mode)) {
            return new AiProviderPolicy(AiProviderType.ON_DEVICE, false, onDeviceEnabled);
        }
        AiProviderType cloud = readCloudProvider(preferences);
        boolean localFallback = MODE_HYBRID.equals(mode) && onDeviceEnabled;
        return new AiProviderPolicy(cloud, localFallback, onDeviceEnabled);
    }

    private static boolean isConnectionMode(String value) {
        return MODE_HYBRID.equals(value)
                || MODE_CLOUD_ONLY.equals(value)
                || MODE_ON_DEVICE_ONLY.equals(value);
    }
}
