package dev.nexus.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

public final class NexusHud {
    private NexusHud() {}

    public static void register() {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(NexusClient.MOD_ID, "client_hud"),
                (graphics, deltaTracker) -> {
                    Minecraft client = Minecraft.getInstance();
                    if (client.player == null || client.options.hideGui) return;
                    int y = 8;
                    if (ClientModules.isEnabled("FPS")) {
                        drawPanel(graphics, client, "FPS", Integer.toString(client.getFps()), y,
                                ClientModules.isHudRight("FPS"));
                        y += 22;
                    }
                    if (ClientModules.isEnabled("Coordinates")) {
                        var pos = client.player.blockPosition();
                        String coords = pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
                        drawPanel(graphics, client, "XYZ", coords, y,
                                ClientModules.isHudRight("Coordinates"));
                    }
                    if (ClientModules.isEnabled("ArrayList")) {
                        int listY = 8;
                        for (String module : ClientModules.getEnabledModules()) {
                            String bind = ClientModules.getBindName(module);
                            String value = bind.equals("NONE") ? module : module + "  [" + bind + "]";
                            drawPanel(graphics, client, "", value, listY, true);
                            listY += 20;
                        }
                    }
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

    private static void drawPanel(GuiGraphics graphics, Minecraft client,
                                  String label, String value, int y, boolean rightAligned) {
        String text = label.isEmpty() ? value : label + "  " + value;
        int width = client.font.width(text) + 18;
        int x = rightAligned
                ? client.getWindow().getGuiScaledWidth() - width - 8
                : 8;
        graphics.fill(x, y, x + width, y + 18, 0xB910121B);
        if (rightAligned) graphics.fill(x + width - 2, y, x + width, y + 18, ClientModules.getThemeEndColor());
        else graphics.fill(x, y, x + 2, y + 18, ClientModules.getThemeEndColor());

        if (label.isEmpty()) {
            graphics.drawString(client.font, value, x + 8, y + 5, 0xFFE9E6F0, false);
        } else {
            graphics.drawString(client.font, label, x + 8, y + 5, ClientModules.getThemeStartColor(), false);
            graphics.drawString(client.font, value, x + 8 + client.font.width(label + "  "),
                    y + 5, 0xFFE9E6F0, false);
        }
    }
}
