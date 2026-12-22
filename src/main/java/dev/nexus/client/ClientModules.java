package dev.nexus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ClientModules {
    private static boolean fullBright;
    private static boolean zoom;
    private static boolean autoSprint;
    private static boolean fpsHud;
    private static boolean coordinatesHud;
    private static double savedGamma = 1.0;
    private static int savedFov = 70;
    private static boolean zoomApplied;

    private ClientModules() {}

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
