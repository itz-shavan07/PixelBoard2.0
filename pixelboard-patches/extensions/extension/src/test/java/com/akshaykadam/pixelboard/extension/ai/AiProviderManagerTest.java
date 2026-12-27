package com.akshaykadam.pixelboard.extension.ai;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AiProviderManagerTest {
    private static final AiRequest REQUEST = new AiRequest(
            AiTask.REWRITE, "Please improve this sentence.", "en", "en", "professional", "");

    private static final class FakeAdapter implements AiProviderAdapter {
        private final AiProviderType type;
        private final boolean available;
        private int calls;

        FakeAdapter(AiProviderType type, boolean available) {
            this.type = type;
            this.available = available;
        }

        @Override
        public AiProviderType getProviderType() {
            return type;
        }

        @Override
        public boolean isAvailable() {
            return available;
        }

        @Override
        public void generate(AiRequest request, Callback callback) {
            calls++;
            callback.onSuccess("rewritten");
        }
    }

    private static final class Result implements AiProviderManager.Callback {
        AiProviderManager.Error error;
        AiProviderType provider;
        String text;

        @Override
        public void onSuccess(AiProviderType provider, String text) {
            this.provider = provider;
            this.text = text;
        }

        @Override
        public void onFailure(AiProviderManager.Error error, Throwable cause) {
            this.error = error;
        }
    }

    @Test
    public void cloudProviderRequiresExplicitConsent() {
        AiProviderManager manager = new AiProviderManager(
                new AiProviderPolicy(AiProviderType.GEMINI, false));
        FakeAdapter gemini = new FakeAdapter(AiProviderType.GEMINI, true);
        manager.register(gemini);
        Result result = new Result();

        manager.execute(REQUEST, true, false, result);

        assertEquals(AiProviderManager.Error.CLOUD_CONSENT_REQUIRED, result.error);
        assertEquals(0, gemini.calls);
    }

    @Test
    public void nonUserInitiatedRequestsAreRejected() {
        AiProviderManager manager = new AiProviderManager(
                new AiProviderPolicy(AiProviderType.GEMINI, false));
        FakeAdapter gemini = new FakeAdapter(AiProviderType.GEMINI, true);
        manager.register(gemini);
        Result result = new Result();

        manager.execute(REQUEST, false, true, result);

        assertEquals(AiProviderManager.Error.USER_ACTION_REQUIRED, result.error);
        assertEquals(0, gemini.calls);
    }

    @Test
    public void localFallbackRequiresExplicitPolicy() {
        AiProviderManager manager = new AiProviderManager(
                new AiProviderPolicy(AiProviderType.GEMINI, false));
        FakeAdapter local = new FakeAdapter(AiProviderType.ON_DEVICE, true);
        manager.register(local);
        Result result = new Result();

        manager.execute(REQUEST, true, true, result);

        assertEquals(AiProviderManager.Error.PROVIDER_UNAVAILABLE, result.error);
        assertEquals(0, local.calls);
    }

    @Test
    public void hybridPolicyCanSelectLocalFallbackWhenCloudIsUnavailable() {
        AiProviderManager manager = new AiProviderManager(
                new AiProviderPolicy(AiProviderType.OPENAI, true));
        FakeAdapter local = new FakeAdapter(AiProviderType.ON_DEVICE, true);
        manager.register(local);
        Result result = new Result();

        manager.execute(REQUEST, true, false, result);

        assertEquals(AiProviderType.ON_DEVICE, result.provider);
        assertEquals("rewritten", result.text);
        assertEquals(1, local.calls);
        assertTrue(local.calls > 0);
    }

    @Test
    public void hybridModeUsesLocalProviderWhenCloudConsentIsMissing() {
        AiProviderManager manager = new AiProviderManager(
                new AiProviderPolicy(AiProviderType.GEMINI, true));
        FakeAdapter gemini = new FakeAdapter(AiProviderType.GEMINI, true);
        FakeAdapter local = new FakeAdapter(AiProviderType.ON_DEVICE, true);
        manager.register(gemini);
        manager.register(local);
        Result result = new Result();

        manager.execute(REQUEST, true, false, result);

        assertEquals(AiProviderType.ON_DEVICE, result.provider);
        assertEquals(0, gemini.calls);
        assertEquals(1, local.calls);
    }

    @Test
    public void disabledOnDeviceProviderIsNeverCalled() {
        AiProviderManager manager = new AiProviderManager(
                new AiProviderPolicy(AiProviderType.ON_DEVICE, false, false));
        FakeAdapter local = new FakeAdapter(AiProviderType.ON_DEVICE, true);
        manager.register(local);
        Result result = new Result();

        manager.execute(REQUEST, true, false, result);

        assertEquals(AiProviderManager.Error.PROVIDER_UNAVAILABLE, result.error);
        assertEquals(0, local.calls);
    }

    @Test
    public void cloudAdapterIsCalledOnlyAfterConsent() {
        AiProviderManager manager = new AiProviderManager(
                new AiProviderPolicy(AiProviderType.GEMINI, false));
        FakeAdapter gemini = new FakeAdapter(AiProviderType.GEMINI, true);
        manager.register(gemini);
        Result result = new Result();

        manager.execute(REQUEST, true, true, result);

        assertEquals(AiProviderType.GEMINI, result.provider);
        assertEquals("rewritten", result.text);
        assertEquals(1, gemini.calls);
        assertFalse(result.error != null);
    }
}
