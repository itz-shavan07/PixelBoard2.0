package com.akshaykadam.pixelboard.extension.ai;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.akshaykadam.pixelboard.extension.R;
import com.akshaykadam.pixelboard.extension.settings.GboardPatchesSettingsContract;
import com.akshaykadam.pixelboard.extension.settings.GboardSettingsText;

/**
 * User-facing settings for provider selection, hybrid routing, and privacy.
 *
 * The UI stores preferences only. It does not make network requests or imply
 * that a provider adapter is already available.
 */
public final class AiEngineSettingsFeature
        implements GboardPatchesSettingsContract.Feature {
    private final Context context;

    public AiEngineSettingsFeature(Context context) {
        this.context = context;
    }

    @Override
    public String getEntryTitle() {
        return text(R.string.gboard_patches_ai_engine_title);
    }

    @Override
    public String getEntrySummary() {
        return text(R.string.gboard_patches_ai_engine_summary);
    }

    @Override
    public boolean isAvailable(Context context) {
        return context != null;
    }

    @Override
    public GboardPatchesSettingsContract.Screen buildScreen(
            GboardPatchesSettingsContract.FeatureHost host) {
        Context screenContext = host != null && host.getContext() != null
                ? host.getContext() : context;
        if (screenContext == null) {
            return new GboardPatchesSettingsContract.Screen(
                    getEntryTitle(), "AI", getEntryTitle(),
                    text(R.string.gboard_patches_ai_engine_not_ready),
                    Collections.emptyList());
        }

        final SharedPreferences preferences = AiRuntimeSettings.preferences(screenContext);
        AiRuntimeSettings.ensureDefaults(preferences);

        String mode = AiRuntimeSettings.readConnectionMode(preferences);
        AiProviderType provider = AiRuntimeSettings.readCloudProvider(preferences);
        boolean localEnabled = AiRuntimeSettings.isOnDeviceEnabled(preferences);
        boolean cloudConsent = AiRuntimeSettings.hasCloudConsent(preferences);

        List<GboardPatchesSettingsContract.Row> providerRows =
                new ArrayList<GboardPatchesSettingsContract.Row>();
        providerRows.add(new GboardPatchesSettingsContract.ActionRow(
                text(R.string.gboard_patches_ai_engine_provider_title),
                providerLabel(provider),
                true,
                () -> GboardPatchesSettingsContract.showChoiceDialog(
                        host,
                        text(R.string.gboard_patches_ai_engine_provider_title),
                        new String[] {
                                text(R.string.gboard_patches_ai_engine_provider_gemini),
                                text(R.string.gboard_patches_ai_engine_provider_openai)
                        },
                        new String[] { AiProviderType.GEMINI.name(), AiProviderType.OPENAI.name() },
                        provider.name(),
                        null,
                        null,
                        value -> {
                            try {
                                AiRuntimeSettings.writeCloudProvider(
                                        preferences, AiProviderType.valueOf(value));
                                GboardPatchesSettingsContract.refresh(host);
                            } catch (RuntimeException ignored) {
                                // Ignore invalid values returned by a host dialog.
                            }
                        })));

        List<GboardPatchesSettingsContract.Row> privacyRows =
                new ArrayList<GboardPatchesSettingsContract.Row>();
        privacyRows.add(new GboardPatchesSettingsContract.ActionRow(
                text(R.string.gboard_patches_ai_engine_mode_title),
                modeLabel(mode),
                true,
                () -> GboardPatchesSettingsContract.showChoiceDialog(
                        host,
                        text(R.string.gboard_patches_ai_engine_mode_title),
                        new String[] {
                                text(R.string.gboard_patches_ai_engine_mode_hybrid),
                                text(R.string.gboard_patches_ai_engine_mode_cloud),
                                text(R.string.gboard_patches_ai_engine_mode_local)
                        },
                        new String[] {
                                AiRuntimeSettings.MODE_HYBRID,
                                AiRuntimeSettings.MODE_CLOUD_ONLY,
                                AiRuntimeSettings.MODE_ON_DEVICE_ONLY
                        },
                        mode,
                        null,
                        null,
                        value -> {
                            AiRuntimeSettings.writeConnectionMode(preferences, value);
                            GboardPatchesSettingsContract.refresh(host);
                        })));
        privacyRows.add(new GboardPatchesSettingsContract.ToggleRow(
                text(R.string.gboard_patches_ai_engine_local_title),
                text(R.string.gboard_patches_ai_engine_local_summary),
                true,
                localEnabled,
                value -> {
                    AiRuntimeSettings.setOnDeviceEnabled(preferences, value);
                    GboardPatchesSettingsContract.refresh(host);
                }));
        privacyRows.add(new GboardPatchesSettingsContract.ToggleRow(
                text(R.string.gboard_patches_ai_engine_consent_title),
                text(R.string.gboard_patches_ai_engine_consent_summary),
                true,
                cloudConsent,
                value -> {
                    AiRuntimeSettings.setCloudConsent(preferences, value);
                    GboardPatchesSettingsContract.refresh(host);
                }));
        privacyRows.add(new GboardPatchesSettingsContract.InfoRow(
                text(R.string.gboard_patches_ai_engine_not_ready),
                "",
                true));

        List<GboardPatchesSettingsContract.Section> sections =
                new ArrayList<GboardPatchesSettingsContract.Section>();
        sections.add(new GboardPatchesSettingsContract.Section(
                text(R.string.gboard_patches_ai_engine_provider_section), providerRows));
        sections.add(new GboardPatchesSettingsContract.Section(
                text(R.string.gboard_patches_ai_engine_privacy_section), privacyRows));

        return new GboardPatchesSettingsContract.Screen(
                getEntryTitle(),
                "AI",
                text(R.string.gboard_patches_ai_engine_header),
                getEntrySummary(),
                Collections.emptyList(),
                sections);
    }

    private String text(int resourceId) {
        return GboardSettingsText.get(context, resourceId);
    }

    private String providerLabel(AiProviderType provider) {
        return text(provider == AiProviderType.OPENAI
                ? R.string.gboard_patches_ai_engine_provider_openai
                : R.string.gboard_patches_ai_engine_provider_gemini);
    }

    private String modeLabel(String mode) {
        if (AiRuntimeSettings.MODE_CLOUD_ONLY.equals(mode)) {
            return text(R.string.gboard_patches_ai_engine_mode_cloud);
        }
        if (AiRuntimeSettings.MODE_ON_DEVICE_ONLY.equals(mode)) {
            return text(R.string.gboard_patches_ai_engine_mode_local);
        }
        return text(R.string.gboard_patches_ai_engine_mode_hybrid);
    }
}
