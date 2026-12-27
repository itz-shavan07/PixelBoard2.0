package com.akshaykadam.pixelboard.extension.ai;

import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
public class AiRuntimeSettingsTest {
    private SharedPreferences freshPreferences() {
        return RuntimeEnvironment.getApplication().getSharedPreferences(
                "pixelboard_ai_runtime_test", 0);
    }

    @Test
    public void defaultsSelectHybridButDoNotGrantCloudConsent() {
        SharedPreferences preferences = freshPreferences();
        AiRuntimeSettings.ensureDefaults(preferences);

        assertEquals(AiRuntimeSettings.MODE_HYBRID,
                AiRuntimeSettings.readConnectionMode(preferences));
        assertEquals(AiProviderType.GEMINI,
                AiRuntimeSettings.readCloudProvider(preferences));
        assertTrue(AiRuntimeSettings.isOnDeviceEnabled(preferences));
        assertFalse(AiRuntimeSettings.hasCloudConsent(preferences));
        assertTrue(AiRuntimeSettings.buildProviderPolicy(preferences)
                .isOnDeviceFallbackAllowed());
    }

    @Test
    public void invalidProviderAndModeValuesAreSafelyRejected() {
        SharedPreferences preferences = freshPreferences();
        preferences.edit()
                .putString(AiRuntimeSettings.KEY_CONNECTION_MODE, "UNKNOWN")
                .putString(AiRuntimeSettings.KEY_CLOUD_PROVIDER, "ON_DEVICE")
                .apply();

        assertEquals(AiRuntimeSettings.MODE_HYBRID,
                AiRuntimeSettings.readConnectionMode(preferences));
        assertEquals(AiProviderType.GEMINI,
                AiRuntimeSettings.readCloudProvider(preferences));
    }

    @Test
    public void localOnlyModeNeverEnablesCloudFallback() {
        SharedPreferences preferences = freshPreferences();
        AiRuntimeSettings.writeConnectionMode(
                preferences, AiRuntimeSettings.MODE_ON_DEVICE_ONLY);

        AiProviderPolicy policy = AiRuntimeSettings.buildProviderPolicy(preferences);

        assertEquals(AiProviderType.ON_DEVICE, policy.getPreferredProvider());
        assertFalse(policy.isOnDeviceFallbackAllowed());
    }

    @Test
    public void localOnlyModeRespectsDisabledOnDeviceToggle() {
        SharedPreferences preferences = freshPreferences();
        AiRuntimeSettings.writeConnectionMode(
                preferences, AiRuntimeSettings.MODE_ON_DEVICE_ONLY);
        AiRuntimeSettings.setOnDeviceEnabled(preferences, false);

        AiProviderPolicy policy = AiRuntimeSettings.buildProviderPolicy(preferences);

        assertEquals(AiProviderType.ON_DEVICE, policy.getPreferredProvider());
        assertFalse(policy.isOnDeviceEnabled());
        assertFalse(policy.isOnDeviceFallbackAllowed());
    }

    @Test
    public void cloudConsentIsExplicitAndCanBeRevoked() {
        SharedPreferences preferences = freshPreferences();
        assertFalse(AiRuntimeSettings.hasCloudConsent(preferences));

        AiRuntimeSettings.setCloudConsent(preferences, true);
        assertTrue(AiRuntimeSettings.hasCloudConsent(preferences));

        AiRuntimeSettings.setCloudConsent(preferences, false);
        assertFalse(AiRuntimeSettings.hasCloudConsent(preferences));
    }

    @Test
    public void onDeviceProviderCannotBeSavedAsCloudProvider() {
        SharedPreferences preferences = freshPreferences();
        AiRuntimeSettings.writeCloudProvider(preferences, AiProviderType.ON_DEVICE);

        assertEquals(AiProviderType.GEMINI,
                AiRuntimeSettings.readCloudProvider(preferences));
    }
}
