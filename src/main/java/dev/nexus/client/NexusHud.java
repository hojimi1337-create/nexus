package dev.nexus.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class NexusHud {
    private NexusHud() {}

    public record HudElementBounds(String id, int x, int y, int width, int height, boolean enabled) {}

    public static void register() {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(NexusClient.MOD_ID, "client_hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (client.player == null || client.options.hideGui) return;
                    boolean editing = client.screen instanceof ChatScreen;
                    renderMovableHud(graphics, client, getEditorBounds(client, editing));
                }
        );

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original ->
                (graphics, deltaTracker) -> {
                    if (!ClientModules.isEnabled("Crosshair")) {
                        original.render(graphics, deltaTracker);
                        return;
                    }
                    renderCrosshair(graphics);
                }
        );
    }

    private static void renderMovableHud(GuiGraphics graphics, Minecraft client,
                                         List<HudElementBounds> bounds) {
        for (HudElementBounds box : bounds) {
            switch (box.id()) {
                case "FPS" -> drawPanel(graphics, client, "FPS",
                        box.enabled() ? Integer.toString(client.getFps()) : "120",
                        box.x(), box.y(), box.enabled());
                case "Coordinates" -> {
                    var pos = client.player.blockPosition();
                    String coords = box.enabled()
                            ? pos.getX() + "  " + pos.getY() + "  " + pos.getZ()
                            : "X  Y  Z";
                    drawPanel(graphics, client, "XYZ", coords,
                            box.x(), box.y(), box.enabled());
                }
                case "ArrayList" -> {
                    List<String> entries = getArrayListEntries(box.enabled());
                    int rowY = box.y();
                    for (String value : entries) {
                        int rowWidth = client.font.width(value) + 18;
                        int rowX = box.x() + box.width() - rowWidth;
                        drawPanel(graphics, client, "", value, rowX, rowY, box.enabled());
                        rowY += 20;
                    }
                }
            }
        }
    }

    public static List<HudElementBounds> getEditorBounds(Minecraft client, boolean includeDisabled) {
        List<HudElementBounds> result = new ArrayList<>();
        if (client.player == null || client.options.hideGui) return result;

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();

        boolean fpsEnabled = ClientModules.isEnabled("FPS");
        if (fpsEnabled || includeDisabled) {
            String value = fpsEnabled ? Integer.toString(client.getFps()) : "120";
            int width = client.font.width("FPS  " + value) + 18;
            int maxX = Math.max(0, screenWidth - width);
            int maxY = Math.max(0, screenHeight - 18);
            int defaultX = ClientModules.isHudRight("FPS") ? Math.max(0, maxX - 8) : 8;
            result.add(new HudElementBounds("FPS",
                    ClientModules.getHudX("FPS", maxX, defaultX),
                    ClientModules.getHudY("FPS", maxY, 8), width, 18, fpsEnabled));
        }

        boolean coordinatesEnabled = ClientModules.isEnabled("Coordinates");
        if (coordinatesEnabled || includeDisabled) {
            String value = coordinatesEnabled ? "000  000  000" : "X  Y  Z";
            int width = client.font.width("XYZ  " + value) + 18;
            int maxX = Math.max(0, screenWidth - width);
            int maxY = Math.max(0, screenHeight - 18);
            int defaultY = (fpsEnabled || includeDisabled) ? 30 : 8;
            int defaultX = ClientModules.isHudRight("Coordinates") ? Math.max(0, maxX - 8) : 8;
            result.add(new HudElementBounds("Coordinates",
                    ClientModules.getHudX("Coordinates", maxX, defaultX),
                    ClientModules.getHudY("Coordinates", maxY, defaultY),
                    width, 18, coordinatesEnabled));
        }

        boolean arrayEnabled = ClientModules.isEnabled("ArrayList");
        if (arrayEnabled || includeDisabled) {
            List<String> entries = getArrayListEntries(arrayEnabled);
            int maxWidth = 0;
            for (String entry : entries) maxWidth = Math.max(maxWidth, client.font.width(entry) + 18);
            int height = Math.max(18, entries.size() * 20);
            int maxX = Math.max(0, screenWidth - maxWidth);
            int maxY = Math.max(0, screenHeight - height);
            int defaultX = Math.max(0, screenWidth - maxWidth - 8);
            result.add(new HudElementBounds("ArrayList",
                    ClientModules.getHudX("ArrayList", maxX, defaultX),
                    ClientModules.getHudY("ArrayList", maxY, 8),
                    maxWidth, height, arrayEnabled));
        }
        return result;
    }

    private static List<String> getArrayListEntries(boolean enabled) {
        if (!enabled) return List.of("ArrayList");
        List<String> entries = new ArrayList<>();
        for (String module : ClientModules.getEnabledModules()) {
            String bind = ClientModules.getBindName(module);
            entries.add(bind.equals("NONE") ? module : module + "  [" + bind + "]");
        }
        if (entries.isEmpty()) entries.add("NEXUS VISUAL");
        return entries;
    }

    private static void drawPanel(GuiGraphics graphics, Minecraft client,
                                  String label, String value, int x, int y, boolean enabled) {
        String text = label.isEmpty() ? value : label + "  " + value;
        int width = client.font.width(text) + 18;
        int height = 18;
        boolean rightSide = x + width / 2 > client.getWindow().getGuiScaledWidth() / 2;
        graphics.fill(x, y, x + width, y + height, enabled ? 0xB910121B : 0x7510121B);
        int accent = withAlpha(ClientModules.getThemeEndColor(), enabled ? 255 : 100);
        if (rightSide) graphics.fill(x + width - 2, y, x + width, y + height, accent);
        else graphics.fill(x, y, x + 2, y + height, accent);

        if (label.isEmpty()) {
            graphics.drawString(client.font, value, x + 8, y + 5,
                    enabled ? 0xFFE9E6F0 : 0xFF97939F, false);
        } else {
            graphics.drawString(client.font, label, x + 8, y + 5,
                    ClientModules.getThemeStartColor(), false);
            graphics.drawString(client.font, value, x + 8 + client.font.width(label + "  "),
                    y + 5, enabled ? 0xFFE9E6F0 : 0xFF97939F, false);
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    private static void renderCrosshair(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        int centerX = client.getWindow().getGuiScaledWidth() / 2;
        int centerY = client.getWindow().getGuiScaledHeight() / 2;
        int color = ClientModules.getThemeStartColor();
        switch (ClientModules.getCrosshairStyle()) {
            case 1 -> graphics.fill(centerX - 1, centerY - 1, centerX + 2, centerY + 2, color);
            case 2 -> {
                graphics.fill(centerX - 5, centerY - 5, centerX - 2, centerY - 4, color);
                graphics.fill(centerX + 2, centerY - 5, centerX + 5, centerY - 4, color);
                graphics.fill(centerX - 5, centerY + 4, centerX - 2, centerY + 5, color);
                graphics.fill(centerX + 2, centerY + 4, centerX + 5, centerY + 5, color);
                graphics.fill(centerX - 5, centerY - 4, centerX - 4, centerY - 2, color);
                graphics.fill(centerX + 4, centerY - 4, centerX + 5, centerY - 2, color);
                graphics.fill(centerX - 5, centerY + 2, centerX - 4, centerY + 4, color);
                graphics.fill(centerX + 4, centerY + 2, centerX + 5, centerY + 4, color);
            }
            default -> {
                graphics.fill(centerX - 1, centerY - 6, centerX + 1, centerY - 2, color);
                graphics.fill(centerX - 1, centerY + 2, centerX + 1, centerY + 6, color);
                graphics.fill(centerX - 6, centerY - 1, centerX - 2, centerY + 1, color);
                graphics.fill(centerX + 2, centerY - 1, centerX + 6, centerY + 1, color);
            }
        }
    }
}
