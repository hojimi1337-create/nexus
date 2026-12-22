package dev.nexus.client;

public final class OverlayAnimations {
    private static final long ANIMATION_NANOS = 180_000_000L;
    private static long lastTabRenderNanos;
    private static long tabStartedNanos;
    private static long lastChatMessageNanos;
    private static long hotbarStartedNanos;
    private static int previousSelectedSlot = -1;

    private OverlayAnimations() {}

    public static float tabOffset() {
        if (!ClientModules.isEnabled("TabAnimation")) return 0.0F;
        long now = System.nanoTime();
        if (now - lastTabRenderNanos > 260_000_000L) tabStartedNanos = now;
        lastTabRenderNanos = now;
        return (1.0F - easedProgress(now - tabStartedNanos)) * -8.0F;
    }

    public static void onChatMessage() {
        if (ClientModules.isEnabled("ChatAnimation")) lastChatMessageNanos = System.nanoTime();
    }

    public static float chatOffset() {
        if (!ClientModules.isEnabled("ChatAnimation") || lastChatMessageNanos == 0L) return 0.0F;
        return (1.0F - easedProgress(System.nanoTime() - lastChatMessageNanos)) * 5.0F;
    }

    public static float hotbarOffset(int selectedSlot) {
        if (!ClientModules.isEnabled("HotbarAnimation")) return 0.0F;
        long now = System.nanoTime();
        if (selectedSlot != previousSelectedSlot) {
            previousSelectedSlot = selectedSlot;
            hotbarStartedNanos = now;
        }
        if (hotbarStartedNanos == 0L) return 0.0F;
        return (1.0F - easedProgress(now - hotbarStartedNanos)) * 4.0F;
    }

    private static float easedProgress(long elapsedNanos) {
        float progress = Math.max(0.0F, Math.min(1.0F,
                elapsedNanos / (float)ANIMATION_NANOS));
        float inverse = 1.0F - progress;
        return 1.0F - inverse * inverse * inverse;
    }
}
