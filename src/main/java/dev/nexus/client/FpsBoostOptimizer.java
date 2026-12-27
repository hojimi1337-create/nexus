package dev.nexus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

import java.util.Properties;

/**
 * Applies a reversible, vanilla-options performance preset.
 * NEXUS visual modules are intentionally not disabled by this optimizer.
 */
public final class FpsBoostOptimizer {
    private static final String PREFIX = "fpsBoost.snapshot.";
    private static Snapshot snapshot;

    private FpsBoostOptimizer() {}

    public static void enable(Minecraft client) {
        if (client == null) return;
        if (snapshot == null) snapshot = Snapshot.capture(client.options);
        apply(client.options, snapshot);
        client.options.save();
    }

    public static void disable(Minecraft client) {
        if (client == null) return;
        if (snapshot != null) {
            snapshot.restore(client.options);
            snapshot = null;
        }
        client.options.save();
    }

    private static Properties pendingProperties;

    public static void load(Properties properties, Minecraft client) {
        if (client == null) return;
        // ClientModInitializer runs before Minecraft has constructed Options.
        // Defer reading/applying the persisted preset until the first client tick.
        if (client.options == null) {
            pendingProperties = new Properties();
            pendingProperties.putAll(properties);
            return;
        }
        loadNow(properties, client);
    }

    public static void applyPending(Minecraft client) {
        if (client == null || client.options == null || pendingProperties == null) return;
        Properties properties = pendingProperties;
        pendingProperties = null;
        loadNow(properties, client);
    }

    private static void loadNow(Properties properties, Minecraft client) {
        if (Boolean.parseBoolean(properties.getProperty(PREFIX + "valid", "false"))) {
            snapshot = Snapshot.read(properties, client.options);
        } else {
            // Compatibility with configs created by the earlier FPSBoost prototype.
            snapshot = Snapshot.capture(client.options);
        }
        apply(client.options, snapshot);
        client.options.save();
    }

    public static void writeTo(Properties properties) {
        properties.setProperty(PREFIX + "valid", Boolean.toString(snapshot != null));
        if (snapshot == null) return;

        properties.setProperty(PREFIX + "renderDistance", Integer.toString(snapshot.renderDistance));
        properties.setProperty(PREFIX + "simulationDistance", Integer.toString(snapshot.simulationDistance));
        properties.setProperty(PREFIX + "entityDistanceScaling", Double.toString(snapshot.entityDistanceScaling));
        properties.setProperty(PREFIX + "cloudRange", Integer.toString(snapshot.cloudRange));
        properties.setProperty(PREFIX + "weatherRadius", Integer.toString(snapshot.weatherRadius));
        properties.setProperty(PREFIX + "mipmapLevels", Integer.toString(snapshot.mipmapLevels));
        properties.setProperty(PREFIX + "biomeBlendRadius", Integer.toString(snapshot.biomeBlendRadius));
        properties.setProperty(PREFIX + "chunkFade", Double.toString(snapshot.chunkFade));
        properties.setProperty(PREFIX + "vignette", Boolean.toString(snapshot.vignette));
        properties.setProperty(PREFIX + "ambientOcclusion", Boolean.toString(snapshot.ambientOcclusion));
        properties.setProperty(PREFIX + "entityShadows", Boolean.toString(snapshot.entityShadows));
        properties.setProperty(PREFIX + "vsync", Boolean.toString(snapshot.vsync));
        properties.setProperty(PREFIX + "maxFps", Integer.toString(snapshot.maxFps));
    }

    private static void apply(Options options, Snapshot original) {
        // Keep the user's existing distances when they are already lower.
        options.renderDistance().set(Math.min(original.renderDistance, 8));
        options.simulationDistance().set(Math.min(original.simulationDistance, 5));
        options.entityDistanceScaling().set(Math.min(original.entityDistanceScaling, 0.5D));

        // Reduce expensive world shading and distant atmospheric work.
        options.cloudRange().set(Math.min(original.cloudRange, 4));
        options.weatherRadius().set(Math.min(original.weatherRadius, 3));
        options.mipmapLevels().set(0);
        options.biomeBlendRadius().set(0);
        options.chunkSectionFadeInTime().set(0.0D);
        options.ambientOcclusion().set(false);
        options.entityShadows().set(false);
        options.vignette().set(false);

        // Do not let VSync or a low FPS cap hold back the frame rate.
        options.enableVsync().set(false);
        options.framerateLimit().set(260);
    }

    private record Snapshot(
            int renderDistance,
            int simulationDistance,
            double entityDistanceScaling,
            int cloudRange,
            int weatherRadius,
            int mipmapLevels,
            int biomeBlendRadius,
            double chunkFade,
            boolean vignette,
            boolean ambientOcclusion,
            boolean entityShadows,
            boolean vsync,
            int maxFps
    ) {
        static Snapshot capture(Options options) {
            return new Snapshot(
                    options.renderDistance().get(),
                    options.simulationDistance().get(),
                    options.entityDistanceScaling().get(),
                    options.cloudRange().get(),
                    options.weatherRadius().get(),
                    options.mipmapLevels().get(),
                    options.biomeBlendRadius().get(),
                    options.chunkSectionFadeInTime().get(),
                    options.vignette().get(),
                    options.ambientOcclusion().get(),
                    options.entityShadows().get(),
                    options.enableVsync().get(),
                    options.framerateLimit().get()
            );
        }

        static Snapshot read(Properties p, Options options) {
            Snapshot current = capture(options);
            return new Snapshot(
                    readInt(p, "renderDistance", current.renderDistance),
                    readInt(p, "simulationDistance", current.simulationDistance),
                    readDouble(p, "entityDistanceScaling", current.entityDistanceScaling),
                    readInt(p, "cloudRange", current.cloudRange),
                    readInt(p, "weatherRadius", current.weatherRadius),
                    readInt(p, "mipmapLevels", current.mipmapLevels),
                    readInt(p, "biomeBlendRadius", current.biomeBlendRadius),
                    readDouble(p, "chunkFade", current.chunkFade),
                    readBoolean(p, "vignette", current.vignette),
                    readBoolean(p, "ambientOcclusion", current.ambientOcclusion),
                    readBoolean(p, "entityShadows", current.entityShadows),
                    readBoolean(p, "vsync", current.vsync),
                    readInt(p, "maxFps", current.maxFps)
            );
        }

        void restore(Options options) {
            options.renderDistance().set(renderDistance);
            options.simulationDistance().set(simulationDistance);
            options.entityDistanceScaling().set(entityDistanceScaling);
            options.cloudRange().set(cloudRange);
            options.weatherRadius().set(weatherRadius);
            options.mipmapLevels().set(mipmapLevels);
            options.biomeBlendRadius().set(biomeBlendRadius);
            options.chunkSectionFadeInTime().set(chunkFade);
            options.vignette().set(vignette);
            options.ambientOcclusion().set(ambientOcclusion);
            options.entityShadows().set(entityShadows);
            options.enableVsync().set(vsync);
            options.framerateLimit().set(maxFps);
        }
    }

    private static int readInt(Properties p, String key, int fallback) {
        try {
            return Integer.parseInt(p.getProperty(PREFIX + key, Integer.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double readDouble(Properties p, String key, double fallback) {
        try {
            double value = Double.parseDouble(p.getProperty(PREFIX + key, Double.toString(fallback)));
            return Double.isFinite(value) ? value : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static boolean readBoolean(Properties p, String key, boolean fallback) {
        return Boolean.parseBoolean(p.getProperty(PREFIX + key, Boolean.toString(fallback)));
    }
}
