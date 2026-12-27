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
                    // TargetHUD is temporarily not rendered while investigating a
                    // client-side crash reported after its introduction.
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
        if (!(hit.getEntity() instanceof LivingEntity target) || target == client.player || !target.isAlive()) return;

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        int panelWidth = 218;
        int panelHeight = 142;
        int x = Math.max(6, screenWidth - panelWidth - 10);
        int y = Math.max(6, Math.min(screenHeight - panelHeight - 6, screenHeight / 2 - panelHeight / 2));

        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0xE510121B);
        graphics.fill(x, y, x + panelWidth, y + 2, ClientModules.getThemeEndColor());
        graphics.fill(x, y + 2, x + 2, y + panelHeight, 0xA030303A);

        String name = trimHudText(client, target.getName().getString(), panelWidth - 20);
        graphics.drawString(client.font, name, x + 9, y + 8, 0xFFF2EFF8, false);

        float maxHealth = Math.max(1.0F, target.getMaxHealth());
        float health = Math.max(0.0F, Math.min(maxHealth, target.getHealth()));
        float ratio = health / maxHealth;
        String hpText = "HP  " + formatHealth(health) + " / " + formatHealth(maxHealth);
        graphics.drawString(client.font, hpText, x + 9, y + 25, 0xFFE5E1EA, false);
        int barX = x + 9;
        int barY = y + 39;
        int barWidth = panelWidth - 18;
        graphics.fill(barX, barY, barX + barWidth, barY + 5, 0xFF35333D);
        int healthColor = ratio > 0.6F ? 0xFF45D58A : ratio > 0.3F ? 0xFFFFB84D : 0xFFFF626D;
        graphics.fill(barX, barY, barX + Math.round(barWidth * ratio), barY + 5, healthColor);

        graphics.drawString(client.font, "ARMOR", x + 9, y + 51, 0xFF9D99A6, false);
        EquipmentSlot[] armorSlots = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        String[] armorLabels = {"H", "C", "L", "F"};
        for (int i = 0; i < armorSlots.length; i++) {
            int cellX = x + 12 + i * 47;
            int cellY = y + 61;
            graphics.fill(cellX, cellY, cellX + 30, cellY + 31, 0xB9252731);
            ItemStack stack = target.getItemBySlot(armorSlots[i]);
            drawTargetItem(graphics, client, stack, cellX + 7, cellY + 3);
            graphics.drawString(client.font, armorLabels[i], cellX + 11, cellY + 21, 0xFF8F8B98, false);
        }

        graphics.drawString(client.font, "HANDS", x + 9, y + 96, 0xFF9D99A6, false);
        drawHandItem(graphics, client, target.getMainHandItem(), x + 9, y + 107, "MAIN");
        drawHandItem(graphics, client, target.getOffhandItem(), x + 111, y + 107, "OFF");
    }

    private static void drawHandItem(GuiGraphics graphics, Minecraft client, ItemStack stack,
                                     int x, int y, String label) {
        graphics.fill(x, y, x + 98, y + 27, 0xB9252731);
        drawTargetItem(graphics, client, stack, x + 3, y + 5);
        graphics.drawString(client.font, label, x + 23, y + 4, 0xFF8F8B98, false);
        String itemName = stack.isEmpty() ? "Empty" : stack.getHoverName().getString();
        graphics.drawString(client.font, trimHudText(client, itemName, 70),
                x + 23, y + 13, 0xFFE5E1EA, false);
    }

    private static void drawTargetItem(GuiGraphics graphics, Minecraft client, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            graphics.drawString(client.font, "-", x + 4, y + 5, 0xFF77737E, false);
            return;
        }
        graphics.renderItem(stack, x, y);
        graphics.renderItemDecorations(client.font, stack, x, y);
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
