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
import java.util.Comparator;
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
                    renderMovableHud(graphics, client, getEditorBounds(client, editing), editing);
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
                                         List<HudElementBounds> bounds, boolean editing) {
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
                    List<String> entries = getArrayListEntries(client, box.enabled());
                    float scale = ClientModules.getHudScale(box.id());
                    int baseWidth = 0;
                    for (String value : entries) baseWidth = Math.max(baseWidth, NexusUiFont.width(client.font, value) + 18);
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(box.x(), box.y());
                    graphics.pose().scale(scale, scale);
                    int rowY = 0;
                    for (String value : entries) {
                        int rowWidth = NexusUiFont.width(client.font, value) + 18;
                        int rowX = baseWidth - rowWidth;
                        drawPanel(graphics, client, "", value, rowX, rowY, box.enabled());
                        rowY += 20;
                    }
                    graphics.pose().popMatrix();
                }
                case "TargetHUD" -> {
                    LivingEntity target = null;
                    if (editing) {
                        target = client.player;
                    } else if (client.hitResult instanceof EntityHitResult hit
                            && hit.getEntity() instanceof LivingEntity living
                            && living != client.player && living.isAlive()) {
                        target = living;
                    }
                    if (target != null) renderTargetHud(graphics, client, target, box, editing);
                }
            }
        }
    }


    private static void renderTargetHud(GuiGraphics graphics, Minecraft client,
                                         LivingEntity target, HudElementBounds bounds,
                                         boolean preview) {
        int panelWidth = 232;
        int panelHeight = 82;
        float scale = targetHudEffectiveScale(client);

        graphics.pose().pushMatrix();
        graphics.pose().translate(bounds.x(), bounds.y());
        graphics.pose().scale(scale, scale);

        // Layered rounded surfaces create a soft shadow and a subtle edge.
        drawRoundedFill(graphics, 2, 3, panelWidth, panelHeight, 13, 0x55000000);
        drawRoundedFill(graphics, 0, 0, panelWidth, panelHeight, 13, 0xFF343044);
        drawRoundedFill(graphics, 1, 1, panelWidth - 2, panelHeight - 2,
                12, 0xF20E111A);
        drawGradientLine(graphics, 14, 1, panelWidth - 28, 2,
                0xFF9B70FF, 0xFFFF70B8);

        float maxHealth = Math.max(1.0F, target.getMaxHealth());
        float health = Math.max(0.0F, Math.min(maxHealth, target.getHealth()));
        float ratio = health / maxHealth;

        String displayName = preview ? "Target preview" : target.getName().getString();
        String name = trimHudText(client, displayName, panelWidth - 24);
        NexusUiFont.draw(graphics, client.font, name, 12, 8, 0xFFF6F3FC, false);

        boolean playerTarget = target instanceof net.minecraft.world.entity.player.Player;
        String targetType = preview ? "PREVIEW" : playerTarget ? "PLAYER" : "MOB";
        int typeWidth = NexusUiFont.width(client.font, targetType) + 12;
        drawRoundedFill(graphics, 12, 23, typeWidth, 13, 6, 0xFF272431);
        NexusUiFont.draw(graphics, client.font, targetType, 18, 26,
                playerTarget ? 0xFFBFA6FF : 0xFF8FDCC2, false);

        String hpText = formatHealth(health) + " / " + formatHealth(maxHealth) + " HP";
        int hpWidth = NexusUiFont.width(client.font, hpText);
        NexusUiFont.draw(graphics, client.font, hpText, panelWidth - 12 - hpWidth,
                25, 0xFFE6E2EF, false);

        int barX = 12;
        int barY = 39;
        int barWidth = panelWidth - 24;
        drawRoundedFill(graphics, barX, barY, barWidth, 6, 3, 0xFF292633);
        int healthColor = ratio > 0.6F ? 0xFF65DDA5
                : ratio > 0.3F ? 0xFFFFC56B : 0xFFFF6B82;
        int filled = Math.round(barWidth * ratio);
        if (filled > 0) {
            drawRoundedFill(graphics, barX, barY, Math.max(3, filled), 6, 3, healthColor);
        }

        EquipmentSlot[] armorSlots = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        int armorStart = 26;
        int slotY = 58;
        int armorGroupWidth = 4 * 20 + 3 * 4;
        String armorLabel = "ARMOR";
        NexusUiFont.draw(graphics, client.font, armorLabel,
                armorStart + (armorGroupWidth - NexusUiFont.width(client.font, armorLabel)) / 2,
                47, 0xFFAAA5B8, false);

        for (int i = 0; i < armorSlots.length; i++) {
            drawHudItem(graphics, client, target.getItemBySlot(armorSlots[i]),
                    armorStart + i * 24, slotY);
        }

        int mainX = 164;
        int offX = 188;
        NexusUiFont.draw(graphics, client.font, "MAIN",
                mainX + (20 - NexusUiFont.width(client.font, "MAIN")) / 2, 47, 0xFFAAA5B8, false);
        NexusUiFont.draw(graphics, client.font, "OFF",
                offX + (20 - NexusUiFont.width(client.font, "OFF")) / 2, 47, 0xFFAAA5B8, false);
        drawHudItem(graphics, client, target.getMainHandItem(), mainX, slotY);
        drawHudItem(graphics, client, target.getOffhandItem(), offX, slotY);

        graphics.pose().popMatrix();
    }

    private static float targetHudEffectiveScale(Minecraft client) {
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        float maxWidthScale = Math.max(0.5F, (screenWidth - 16.0F) / 232.0F);
        float maxHeightScale = Math.max(0.5F, (screenHeight - 16.0F) / 82.0F);
        return Math.min(ClientModules.getHudScale("TargetHUD"),
                Math.min(maxWidthScale, maxHeightScale));
    }

    private static void drawHudItem(GuiGraphics graphics, Minecraft client, ItemStack stack,
                                    int x, int y) {
        drawRoundedFill(graphics, x, y, 20, 20, 5, 0xFF3A3B4A);
        drawRoundedFill(graphics, x + 1, y + 1, 18, 18, 4, 0xD9161924);
        if (stack.isEmpty()) {
            NexusUiFont.draw(graphics, client.font, "–", x + 8, y + 7, 0xFF777483, false);
            return;
        }
        graphics.renderItem(stack, x + 2, y + 2);
        graphics.renderItemDecorations(client.font, stack, x + 2, y + 2);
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
        while (!result.isEmpty() && NexusUiFont.width(client.font, result) > maxWidth) {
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
            int width = Math.max(1, Math.round((NexusUiFont.width(client.font, "FPS  " + value) + 18) * scale));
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
            int width = Math.max(1, Math.round((NexusUiFont.width(client.font, "XYZ  " + value) + 18) * scale));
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
            List<String> entries = getArrayListEntries(client, arrayEnabled);
            int maxWidth = 0;
            for (String entry : entries) maxWidth = Math.max(maxWidth, NexusUiFont.width(client.font, entry) + 18);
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
        boolean targetHudEnabled = ClientModules.isEnabled("TargetHUD");
        if (targetHudEnabled || includeDisabled) {
            float scale = targetHudEffectiveScale(client);
            int width = Math.max(1, Math.round(232.0F * scale));
            int height = Math.max(1, Math.round(82.0F * scale));
            int maxX = Math.max(0, screenWidth - width);
            int maxY = Math.max(0, screenHeight - height);
            int defaultX = Math.max(0, (screenWidth - width) / 2);
            int defaultY = Math.max(0, Math.min(maxY, screenHeight / 2 + 30));
            result.add(new HudElementBounds("TargetHUD",
                    ClientModules.getHudX("TargetHUD", maxX, defaultX),
                    ClientModules.getHudY("TargetHUD", maxY, defaultY),
                    width, height, targetHudEnabled));
        }

        return result;
    }

    private static List<String> getArrayListEntries(Minecraft client, boolean enabled) {
        if (!enabled) return List.of("ArrayList");
        List<String> entries = new ArrayList<>();
        for (String module : ClientModules.getEnabledModules()) {
            String bind = ClientModules.getBindName(module);
            entries.add(bind.equals("NONE") ? module : module + "  [" + bind + "]");
        }
        if (entries.isEmpty()) entries.add("NEXUS VISUAL");

        // Old-school array list order: widest module names at the top.
        entries.sort(Comparator.comparingInt((String value) -> NexusUiFont.width(client.font, value)).reversed());
        int visibleLimit = ClientModules.getArrayListMaxEntries();
        if (entries.size() > visibleLimit) {
            entries = new ArrayList<>(entries.subList(0, visibleLimit));
        }
        return entries;
    }

    private static void drawScaledPanel(GuiGraphics graphics, Minecraft client,
                                          String label, String value, int x, int y,
                                          boolean enabled, float scale) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        int rawWidth = NexusUiFont.width(client.font, label.isEmpty() ? value : label + "  " + value) + 18;
        boolean rightSide = x + rawWidth * scale / 2.0F > client.getWindow().getGuiScaledWidth() / 2.0F;
        drawPanel(graphics, client, label, value, 0, 0, enabled, rightSide);
        graphics.pose().popMatrix();
    }

    private static void drawPanel(GuiGraphics graphics, Minecraft client,
                                  String label, String value, int x, int y, boolean enabled) {
        String text = label.isEmpty() ? value : label + "  " + value;
        int width = NexusUiFont.width(client.font, text) + 18;
        boolean rightSide = x + width / 2 > client.getWindow().getGuiScaledWidth() / 2;
        drawPanel(graphics, client, label, value, x, y, enabled, rightSide);
    }

    private static void drawPanel(GuiGraphics graphics, Minecraft client,
                                  String label, String value, int x, int y,
                                  boolean enabled, boolean rightSide) {
        String text = label.isEmpty() ? value : label + "  " + value;
        int width = NexusUiFont.width(client.font, text) + 18;
        int height = 18;
        drawRoundedFill(graphics, x, y, width, height, 6,
                enabled ? 0xD910121B : 0x8A10121B);
        int accent = withAlpha(ClientModules.getThemeEndColor(), enabled ? 255 : 100);
        if (rightSide) drawRoundedFill(graphics, x + width - 4, y + 4, 2, height - 8, 1, accent);
        else drawRoundedFill(graphics, x + 2, y + 4, 2, height - 8, 1, accent);

        if (label.isEmpty()) {
            NexusUiFont.draw(graphics, client.font, value, x + 8, y + 5,
                    enabled ? 0xFFE9E6F0 : 0xFF97939F, false);
        } else {
            NexusUiFont.draw(graphics, client.font, label, x + 8, y + 5,
                    ClientModules.getThemeStartColor(), false);
            NexusUiFont.draw(graphics, client.font, value, x + 8 + NexusUiFont.width(client.font, label + "  "),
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
