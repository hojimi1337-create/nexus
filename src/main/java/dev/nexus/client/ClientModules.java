package dev.nexus.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ClientModules {
    private static boolean fullBright;
    private static boolean zoom;
    private static boolean autoSprint;
    private static boolean fpsHud;
    private static boolean coordinatesHud;
    private static double savedGamma = 1.0;
    private static int savedFov = 70;
    private static boolean zoomApplied;
    private static final Path CONFIG_FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("nexus-client.properties");

    private ClientModules() {}

    public static void load(Minecraft client) {
        Properties properties = new Properties();
        if (Files.exists(CONFIG_FILE)) {
            try (InputStream input = Files.newInputStream(CONFIG_FILE)) {
                properties.load(input);
            } catch (IOException ignored) {
                // Keep safe defaults if the config cannot be read.
            }
        }

        fullBright = Boolean.parseBoolean(properties.getProperty("fullBright", "false"));
        zoom = Boolean.parseBoolean(properties.getProperty("zoom", "false"));
        autoSprint = Boolean.parseBoolean(properties.getProperty("autoSprint", "false"));
        fpsHud = Boolean.parseBoolean(properties.getProperty("fpsHud", "false"));
        coordinatesHud = Boolean.parseBoolean(properties.getProperty("coordinatesHud", "false"));

        if (fullBright) savedGamma = client.options.gamma().get();
        if (zoom) savedFov = client.options.fov().get();
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("fullBright", Boolean.toString(fullBright));
        properties.setProperty("zoom", Boolean.toString(zoom));
        properties.setProperty("autoSprint", Boolean.toString(autoSprint));
        properties.setProperty("fpsHud", Boolean.toString(fpsHud));
        properties.setProperty("coordinatesHud", Boolean.toString(coordinatesHud));

        try {
            Files.createDirectories(CONFIG_FILE.getParent());
            try (OutputStream output = Files.newOutputStream(CONFIG_FILE)) {
                properties.store(output, "NEXUS Client settings");
            }
        } catch (IOException ignored) {
            // A settings write failure should not interrupt the game.
        }
    }

    public static boolean isEnabled(String name) {
        return switch (name) {
            case "FullBright" -> fullBright;
            case "Zoom" -> zoom;
            case "AutoSprint" -> autoSprint;
            case "FPS" -> fpsHud;
            case "Coordinates" -> coordinatesHud;
            default -> false;
        };
    }

    public static void toggle(String name, Minecraft client) {
        switch (name) {
            case "FullBright" -> {
                if (!fullBright) {
                    savedGamma = client.options.gamma().get();
                    fullBright = true;
                    client.options.gamma().set(16.0);
                } else {
                    fullBright = false;
                    client.options.gamma().set(savedGamma);
                }
            }
            case "Zoom" -> zoom = !zoom;
            case "AutoSprint" -> autoSprint = !autoSprint;
            case "FPS" -> fpsHud = !fpsHud;
            case "Coordinates" -> coordinatesHud = !coordinatesHud;
        }
        save();
    }

    public static void tick(Minecraft client) {
        if (client.player == null) {
            if (zoomApplied) restoreFov(client);
            return;
        }

        if (fullBright && client.options.gamma().get() != 16.0) {
            client.options.gamma().set(16.0);
        }

        if (zoom && !zoomApplied) {
            savedFov = client.options.fov().get();
            zoomApplied = true;
            client.options.fov().set(30);
        } else if (!zoom && zoomApplied) {
            restoreFov(client);
        }

        LocalPlayer player = client.player;
        if (autoSprint && player.isAlive() && player.getFoodData().getFoodLevel() > 6
                && player.zza > 0.0F && !player.isCrouching()) {
            player.setSprinting(true);
        }
    }

    private static void restoreFov(Minecraft client) {
        client.options.fov().set(savedFov);
        zoomApplied = false;
    }
}
