package dev.nexus.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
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
                        drawPanel(graphics, client, "FPS", Integer.toString(client.getFps()), y);
                        y += 22;
                    }
                    if (ClientModules.isEnabled("Coordinates")) {
                        var pos = client.player.blockPosition();
                        String coords = pos.getX() + "  " + pos.getY() + "  " + pos.getZ();
                        drawPanel(graphics, client, "XYZ", coords, y);
                    }
                }
        );
    }

    private static void drawPanel(net.minecraft.client.gui.GuiGraphics graphics,
                                  Minecraft client, String label, String value, int y) {
        int x = 8;
        int width = client.font.width(label + "  " + value) + 18;
        graphics.fill(x, y, x + width, y + 18, 0xB910121B);
        graphics.fill(x, y, x + 2, y + 18, 0xFFAA86E8);
        graphics.drawString(client.font, label, x + 8, y + 5, 0xFFBFA4F2, false);
        graphics.drawString(client.font, value, x + 8 + client.font.width(label + "  "),
                y + 5, 0xFFE9E6F0, false);
    }
}
