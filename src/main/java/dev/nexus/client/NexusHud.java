package dev.nexus.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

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
                    boolean editing = client.screen instanceof ChatScreen || client.screen instanceof InventoryScreen;
                    renderMovableHud(graphics, client, getEditorBounds(client, editing));
                    if (!editing) renderTargetHud(graphics, client);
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
                case "FPS" -> drawScaledPanel(graphics, client, "FPS",
                        box.enabled() ? Integer.toString(client.getFps()) : "120",
                        box.x(), box.y(), box.enabled(), ClientModules.getHudScale(box.id()));
                case "Coordinates" -> {
                    var pos = client.player.blockPosition();
                    String coords = box.enabled()
                            ? pos.getX() + "  " + pos.getY() + "  " + pos.getZ()
                            : "X  Y  Z";
                    drawScaledPanel(graphics, client, "XYZ", coords,
                            box.x(), box.y(), box.enabled(), ClientModules.getHudScale(box.id()));
                }
                case "ArrayList" -> {
                    List<String> entries = getArrayListEntries(box.enabled());
                    float scale = ClientModules.getHudScale(box.id());
                    int baseWidth = 0;
                    for (String value : entries) baseWidth = Math.max(baseWidth, client.font.width(value) + 18);
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(box.x(), box.y());
                    graphics.pose().scale(scale, scale);
                    int rowY = 0;
                    for (String value : entries) {
                        int rowWidth = client.font.width(value) + 18;
                        int rowX = baseWidth - rowWidth;
                        drawPanel(graphics, client, "", value, rowX, rowY, box.enabled());
                        rowY += 20;
                    }
                    graphics.pose().popMatrix();
                }
            }
        }
    }


    private static void renderTargetHud(GuiGraphics graphics, Minecraft client) {
        if (!ClientModules.isEnabled("TargetHUD")) return;
        if (!(client.hitResult instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof LivingEntity target)
                || target == client.player || !target.isAlive()) return;

        // Compact horizontal card, centered slightly below the crosshair.
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        int panelWidth = 260;
        int panelHeight = 78;
        int x = Math.max(6, (screenWidth - panelWidth) / 2);
        int y = Math.max(6, Math.min(screenHeight - panelHeight - 6, screenHeight / 2 + 30));

        drawRoundedFill(graphics, x, y, panelWidth, panelHeight, 9, 0xE90D0F18);
        drawGradientLine(graphics, x + 9, y + 1, panelWidth - 18, 2,
                0xFF925BFF, 0xFFFF5FAF);
        drawGradientLine(graphics, x + 9, y + panelHeight - 2, panelWidth - 18, 1,
                0xFF925BFF, 0xFFFF5FAF);
        graphics.fill(x + 1, y + 9, x + 3, y + panelHeight - 9, 0xFF925BFF);
        graphics.fill(x + panelWidth - 3, y + 9, x + panelWidth - 1,
                y + panelHeight - 9, 0xFFFF5FAF);

        float maxHealth = Math.max(1.0F, target.getMaxHealth());
        float health = Math.max(0.0F, Math.min(maxHealth, target.getHealth()));
        float ratio = health / maxHealth;
        String hpText = formatHealth(health) + " HP";
        int hpWidth = client.font.width(hpText);
        String name = trimHudText(client, target.getName().getString(),
                panelWidth - 24 - hpWidth - 16);

        graphics.drawString(client.font, name, x + 12, y + 9, 0xFFF5F1FF, false);
        graphics.drawString(client.font, hpText, x + panelWidth - 12 - hpWidth,
                y + 9, 0xFFE9E3F2, false);

        int barX = x + 12;
        int barY = y + 26;
        int barWidth = panelWidth - 24;
        drawRoundedFill(graphics, barX, barY, barWidth, 5, 2, 0xFF302B3A);
        int healthColor = ratio > 0.6F ? 0xFF62E6A3
                : ratio > 0.3F ? 0xFFFFC45C : 0xFFFF657E;
        int filled = Math.round(barWidth * ratio);
        if (filled > 0) {
            drawRoundedFill(graphics, barX, barY, Math.max(2, filled), 5, 2, healthColor);
        }

        graphics.drawString(client.font, "ARMOR", x + 12, y + 39, 0xFFA9A2B6, false);
        graphics.drawString(client.font, "MAIN", x + 115, y + 39, 0xFFA9A2B6, false);
        graphics.drawString(client.font, "OFF", x + 151, y + 39, 0xFFA9A2B6, false);

        EquipmentSlot[] armorSlots = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        for (int i = 0; i < armorSlots.length; i++) {
            drawHudItem(graphics, client, target.getItemBySlot(armorSlots[i]),
                    x + 12 + i * 20, y + 51);
        }

        graphics.fill(x + 99, y + 51, x + 100, y + 69, 0x665D566B);
        drawHudItem(graphics, client, target.getMainHandItem(), x + 113, y + 51);
        drawHudItem(graphics, client, target.getOffhandItem(), x + 149, y + 51);
    }

    private static void drawHudItem(GuiGraphics graphics, Minecraft client, ItemStack stack,
                                    int x, int y) {
        drawRoundedFill(graphics, x, y, 18, 18, 4, 0xC9232531);
        if (stack.isEmpty()) {
            graphics.drawString(client.font, "-", x + 6, y + 5, 0xFF777180, false);
            return;
        }
        graphics.renderItem(stack, x + 1, y + 1);
        graphics.renderItemDecorations(client.font, stack, x + 1, y + 1);
    }

    private static void drawRoundedFill(GuiGraphics graphics, int x, int y, int width,
                                        int height, int radius, int color) {
        int r = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        for (int row = 0; row < height; row++) {
            int inset = 0;
            if (r > 0 && row < r) {
                double dy = r - row - 0.5D;
                inset = r - (int)Math.floor(Math.sqrt(Math.max(0.0D, r * r - dy * dy)));
            } else if (r > 0 && row >= height - r) {
                double dy = row - (height - r) + 0.5D;
                inset = r - (int)Math.floor(Math.sqrt(Math.max(0.0D, r * r - dy * dy)));
            }
            graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
        }
    }

    private static void drawGradientLine(GuiGraphics graphics, int x, int y, int width,
                                         int height, int startColor, int endColor) {
        int segments = Math.max(1, (width + 7) / 8);
        for (int i = 0; i < segments; i++) {
            int left = x + i * width / segments;
            int right = x + (i + 1) * width / segments;
            float amount = segments <= 1 ? 0.0F : i / (float)(segments - 1);
            graphics.fill(left, y, right, y + height, mixColor(startColor, endColor, amount));
        }
    }

    private static int mixColor(int first, int second, float amount) {
        int a = (first >>> 24) & 0xFF;
        int r1 = (first >>> 16) & 0xFF;
        int g1 = (first >>> 8) & 0xFF;
        int b1 = first & 0xFF;
        int a2 = (second >>> 24) & 0xFF;
        int r2 = (second >>> 16) & 0xFF;
        int g2 = (second >>> 8) & 0xFF;
        int b2 = second & 0xFF;
        int alpha = Math.round(a + (a2 - a) * amount);
        int red = Math.round(r1 + (r2 - r1) * amount);
        int green = Math.round(g1 + (g2 - g1) * amount);
        int blue = Math.round(b1 + (b2 - b1) * amount);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private static String trimHudText(Minecraft client, String value, int maxWidth) {
        String result = value == null ? "" : value;
        while (!result.isEmpty() && client.font.width(result) > maxWidth) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static String formatHealth(float value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    public static List<HudElementBounds> getEditorBounds(Minecraft client, boolean includeDisabled) {
        List<HudElementBounds> result = new ArrayList<>();
        if (client.player == null || client.options.hideGui) return result;

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();

        boolean fpsEnabled = ClientModules.isEnabled("FPS");
        if (fpsEnabled || includeDisabled) {
            String value = fpsEnabled ? Integer.toString(client.getFps()) : "120";
            float scale = ClientModules.getHudScale("FPS");
            int width = Math.max(1, Math.round((client.font.width("FPS  " + value) + 18) * scale));
            int height = Math.max(1, Math.round(18 * scale));
            int maxX = Math.max(0, screenWidth - width);
            int maxY = Math.max(0, screenHeight - height);
            int defaultX = ClientModules.isHudRight("FPS") ? Math.max(0, maxX - 8) : 8;
            result.add(new HudElementBounds("FPS",
                    ClientModules.getHudX("FPS", maxX, defaultX),
                    ClientModules.getHudY("FPS", maxY, 8), width, height, fpsEnabled));
        }

        boolean coordinatesEnabled = ClientModules.isEnabled("Coordinates");
        if (coordinatesEnabled || includeDisabled) {
            String value = coordinatesEnabled ? "000  000  000" : "X  Y  Z";
            float scale = ClientModules.getHudScale("Coordinates");
            int width = Math.max(1, Math.round((client.font.width("XYZ  " + value) + 18) * scale));
            int height = Math.max(1, Math.round(18 * scale));
            int maxX = Math.max(0, screenWidth - width);
            int maxY = Math.max(0, screenHeight - height);
            int defaultY = (fpsEnabled || includeDisabled) ? 30 : 8;
            int defaultX = ClientModules.isHudRight("Coordinates") ? Math.max(0, maxX - 8) : 8;
            result.add(new HudElementBounds("Coordinates",
                    ClientModules.getHudX("Coordinates", maxX, defaultX),
                    ClientModules.getHudY("Coordinates", maxY, defaultY),
                    width, height, coordinatesEnabled));
        }

        boolean arrayEnabled = ClientModules.isEnabled("ArrayList");
        if (arrayEnabled || includeDisabled) {
            List<String> entries = getArrayListEntries(arrayEnabled);
            int maxWidth = 0;
            for (String entry : entries) maxWidth = Math.max(maxWidth, client.font.width(entry) + 18);
            float scale = ClientModules.getHudScale("ArrayList");
            int baseHeight = Math.max(18, entries.size() * 20);
            int width = Math.max(1, Math.round(maxWidth * scale));
            int height = Math.max(1, Math.round(baseHeight * scale));
            int maxX = Math.max(0, screenWidth - width);
            int maxY = Math.max(0, screenHeight - height);
            int defaultX = Math.max(0, screenWidth - width - 8);
            result.add(new HudElementBounds("ArrayList",
                    ClientModules.getHudX("ArrayList", maxX, defaultX),
                    ClientModules.getHudY("ArrayList", maxY, 8),
                    width, height, arrayEnabled));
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

    private static void drawScaledPanel(GuiGraphics graphics, Minecraft client,
                                          String label, String value, int x, int y,
                                          boolean enabled, float scale) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        int rawWidth = client.font.width(label.isEmpty() ? value : label + "  " + value) + 18;
        boolean rightSide = x + rawWidth * scale / 2.0F > client.getWindow().getGuiScaledWidth() / 2.0F;
        drawPanel(graphics, client, label, value, 0, 0, enabled, rightSide);
        graphics.pose().popMatrix();
    }

    private static void drawPanel(GuiGraphics graphics, Minecraft client,
                                  String label, String value, int x, int y, boolean enabled) {
        String text = label.isEmpty() ? value : label + "  " + value;
        int width = client.font.width(text) + 18;
        boolean rightSide = x + width / 2 > client.getWindow().getGuiScaledWidth() / 2;
        drawPanel(graphics, client, label, value, x, y, enabled, rightSide);
    }

    private static void drawPanel(GuiGraphics graphics, Minecraft client,
                                  String label, String value, int x, int y,
                                  boolean enabled, boolean rightSide) {
        String text = label.isEmpty() ? value : label + "  " + value;
        int width = client.font.width(text) + 18;
        int height = 18;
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
