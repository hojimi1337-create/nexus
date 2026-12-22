package dev.nexus.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public final class NexusScreen extends Screen {
    private static final String[] COLUMNS = {
            "Movement", "Player", "Render", "Misc", "Theme"
    };

    private static final String[][] MODULES = {
            {"AutoSprint"},
            {"FullBright", "Zoom", "FreeLook"},
            {"ChinaHat", "AspectRatio", "Crosshair", "FPS", "Coordinates", "ArrayList",
                    "BlockOverlay", "HitColor", "TabAnimation", "ChatAnimation", "HotbarAnimation"},
            {},
            {}
    };

    private static final String[] BIND_MODULES = {
            "FullBright", "Zoom", "AutoSprint", "ChinaHat", "AspectRatio",
            "Crosshair", "FreeLook", "FPS", "Coordinates", "ArrayList",
            "BlockOverlay", "HitColor", "TabAnimation", "ChatAnimation", "HotbarAnimation"
    };

    private static final String[] THEMES = {
            "Slight Ocean View", "Mojito", "Rose Water", "Amannisar",
            "Ultra Violet", "Quepal", "Intergalactic"
    };

    private static final int COLUMN_GAP = 12;
    private static final int TARGET_COLUMN_WIDTH = 180;
    private static final int PANEL_HEIGHT = 500;

    private int panelY;
    private int marginX;
    private int columnWidth;
    private int panelHeight;
    private int activeColumn = 2;

    private String selectedModule;
    private String bindingModule;

    private float openProgress;
    private long lastFrameNanos = System.nanoTime();
    private final Map<String, Float> hoverProgress = new HashMap<>();

    public NexusScreen() {
        super(Component.literal("NEXUS Client"));
    }

    private void updateLayout() {
        int desiredWidth = COLUMNS.length * TARGET_COLUMN_WIDTH
                + (COLUMNS.length - 1) * COLUMN_GAP;

        marginX = Math.max(12, (width - desiredWidth) / 2);
        int available = width - marginX * 2 - (COLUMNS.length - 1) * COLUMN_GAP;
        columnWidth = Math.max(110, available / COLUMNS.length);

        panelHeight = Math.min(PANEL_HEIGHT, Math.max(260, height - 150));
        panelY = Math.max(72, (height - panelHeight) / 2 + 8);
    }

    private int columnX(int index) {
        return marginX + index * (columnWidth + COLUMN_GAP);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        updateLayout();

        long now = System.nanoTime();
        float frameTime = Math.min(0.05F,
                Math.max(0.0F, (now - lastFrameNanos) / 1_000_000_000.0F));
        lastFrameNanos = now;
        openProgress = Math.min(1.0F, openProgress + frameTime * 7.0F);
        float eased = 1.0F - (float)Math.pow(1.0F - openProgress, 3.0F);

        g.pose().pushMatrix();
        g.pose().translate(0.0F, (1.0F - eased) * 7.0F);
        g.fill(0, 0, width, height, withAlpha(0x50000000, (int)(0x50 * eased)));
        renderTopBar(g);

        for (int i = 0; i < COLUMNS.length; i++) {
            g.pose().pushMatrix();
            float stagger = (1.0F - eased) * (18.0F - i * 1.6F);
            g.pose().translate(0.0F, stagger);
            renderColumn(g, i, columnX(i), panelY, columnWidth, panelHeight,
                    mouseX, mouseY, frameTime);
            g.pose().popMatrix();
        }

        if (bindingModule != null) {
            String prompt = "PRESS A KEY  ·  ESC CANCEL  ·  BACKSPACE CLEAR";
            int w = font.width(prompt) + 22;
            int x = (width - w) / 2;
            int y = Math.max(42, panelY - 38);
            g.fill(x, y, x + w, y + 25, 0xEE17181D);
            g.fill(x, y, x + 3, y + 25, ClientModules.getThemeEndColor());
            g.drawString(font, prompt, x + 11, y + 9, 0xFFF2F0F6, false);
        }
        g.pose().popMatrix();
    }

    private void renderTopBar(GuiGraphics g) {
        int accent = ClientModules.getThemeEndColor();
        drawRoundedRect(g, 7, 7, 106, 27, 8, 0xE915161B);
        g.fill(7, 7, 10, 34, accent);
        g.drawString(font, "◇", 17, 15, accent, false);
        g.drawString(font, "NEXUS", 34, 15, 0xFFF0EDF5, false);

        drawTopButton(g, 120, 7, 92, 27, "KEYBINDS", activeColumn == 3);
        drawTopButton(g, 219, 7, 92, 27,
                ClientModules.isEnabled("ArrayList") ? "ARRAYLIST ON" : "ARRAYLIST OFF",
                ClientModules.isEnabled("ArrayList"));

        String version = "FABRIC 1.21.11";
        g.drawString(font, version, 322, 16, 0xFFB4B2BC, false);

        String close = "RIGHT SHIFT  ·  CLOSE";
        g.drawString(font, close, width - font.width(close) - 12, 16,
                0xFFA8A6B0, false);
    }

    private void drawTopButton(GuiGraphics g, int x, int y, int w, int h,
                               String label, boolean active) {
        int accent = ClientModules.getThemeEndColor();
        drawRoundedRect(g, x, y, w, h, 7, active ? 0xE52B2931 : 0xE915161B);
        if (active) g.fill(x, y, x + 2, y + h, accent);
        drawCentered(g, label, x, y + 10, w,
                active ? 0xFFF0EDF5 : 0xFFAAA8B1);
    }

    private void renderColumn(GuiGraphics g, int index, int x, int y, int w, int h,
                              int mouseX, int mouseY, float frameTime) {
        int accent = ClientModules.getThemeEndColor();

        drawRoundedRect(g, x, y, w, h, 10, 0xE5111216);
        drawRoundedRect(g, x + 1, y + 1, w - 2, 42, 9, 0xF0202127);
        g.fill(x, y, x + w, y + 1, 0xAAFFFFFF);
        g.fill(x, y + h - 1, x + w, y + h, 0x80202028);

        if (index == activeColumn) {
            g.fill(x, y, x + w, y + 2, accent);
        }

        drawCentered(g, COLUMNS[index], x, y + 14, w,
                index == activeColumn ? 0xFFF4F0FA : 0xFFD4D1D9);

        if (index == 4) {
            renderThemes(g, x, y, w, h);
        } else if (index == 3) {
            renderBindList(g, x, y, w, h);
        } else if (selectedModule != null && selectedColumn() == index) {
            renderModuleSettings(g, index, x, y, w, h);
        } else {
            renderModuleList(g, index, x, y, w, h, mouseX, mouseY, frameTime);
        }
    }

    private int selectedColumn() {
        for (int i = 0; i < MODULES.length; i++) {
            for (String module : MODULES[i]) {
                if (module.equals(selectedModule)) return i;
            }
        }
        return -1;
    }

    private void renderModuleList(GuiGraphics g, int index, int x, int y, int w, int h,
                                  int mouseX, int mouseY, float frameTime) {
        String[] modules = MODULES[index];
        int rowY = y + 46;

        for (String module : modules) {
            if (rowY + 28 > y + h - 10) break;
            float target = inside(mouseX, mouseY, x + 7, rowY, x + w - 7, rowY + 28)
                    ? 1.0F : 0.0F;
            float current = hoverProgress.getOrDefault(module, 0.0F);
            current += (target - current) * Math.min(1.0F, frameTime * 16.0F);
            hoverProgress.put(module, current);
            drawModuleRow(g, x + 7, rowY, w - 14, module, current);
            rowY += 34;
        }

        if (modules.length == 0) {
            drawCentered(g, "IN DEVELOPMENT", x + 5, y + 82, w - 10, 0xFF8C8993);
            drawCentered(g, "No modules in this section yet.",
                    x + 10, y + 101, w - 20, 0xFF6D6B74);
        }
    }

    private void drawModuleRow(GuiGraphics g, int x, int y, int w, String module, float hover) {
        boolean enabled = ClientModules.isEnabled(module);
        int accent = ClientModules.getThemeEndColor();

        drawRoundedRect(g, x, y, w, 28, 7, enabled ? 0xE02B2A31 : 0xD91B1C21);
        if (hover > 0.001F) {
            g.fill(x, y, x + w, y + 28,
                    withAlpha(ClientModules.getThemeEndColor(), (int)(42.0F * hover)));
            g.fill(x, y + 26, x + w, y + 28,
                    withAlpha(ClientModules.getThemeStartColor(), (int)(105.0F * hover)));
        }
        if (enabled) g.fill(x, y, x + 2, y + 28, accent);

        String name = trimToWidth(module, w - 48);
        g.drawString(font, name, x + 8, y + 10,
                enabled ? 0xFFF5F2F9 : 0xFFB9B7C0, false);

        String bind = ClientModules.getBindName(module);
        if (!"NONE".equals(bind)) {
            int bindW = Math.min(42, font.width(bind) + 10);
            g.fill(x + w - bindW - 19, y + 6, x + w - 18, y + 22,
                    0xFF30313A);
            drawCentered(g, trimToWidth(bind, bindW - 5),
                    x + w - bindW - 19, y + 11, bindW, 0xFFC9C6D0);
        }

        g.drawString(font, "›", x + w - 12, y + 9,
                enabled ? accent : 0xFF777680, false);
    }

    private void renderBindList(GuiGraphics g, int x, int y, int w, int h) {
        g.drawString(font, "MODULE KEYBINDS", x + 10, y + 49, 0xFFAAA7B1, false);
        g.drawString(font, "CLICK TO CHANGE", x + 10, y + 63, 0xFF6F6D77, false);

        int rowY = y + 86;
        for (String module : BIND_MODULES) {
            if (rowY + 41 > y + h - 8) break;

            boolean waiting = module.equals(bindingModule);
            drawRoundedRect(g, x + 7, rowY, w - 14, 36, 7,
                    waiting ? 0xFF34303E : 0xD91B1C21);
            g.drawString(font, trimToWidth(module, w - 83),
                    x + 13, rowY + 7,
                    ClientModules.isEnabled(module) ? 0xFFF1EDF7 : 0xFFB4B1BB, false);

            String key = waiting ? "PRESS" : ClientModules.getBindName(module);
            int keyWidth = Math.max(35, Math.min(55, font.width(key) + 12));
            g.fill(x + w - keyWidth - 13, rowY + 8,
                    x + w - 13, rowY + 27,
                    waiting ? ClientModules.getThemeEndColor() : 0xFF34353D);
            drawCentered(g, key, x + w - keyWidth - 13, rowY + 14,
                    keyWidth, 0xFFF1EEF6);

            rowY += 40;
        }

        if (bindingModule != null) {
            g.drawString(font, "Waiting: " + bindingModule, x + 10,
                    y + h - 22, ClientModules.getThemeStartColor(), false);
        }
    }

    private void renderThemes(GuiGraphics g, int x, int y, int w, int h) {
        int rowY = y + 48;
        int selected = ClientModules.getThemeIndex();

        for (int i = 0; i < THEMES.length; i++) {
            if (rowY + 48 > y + h - 8) break;

            boolean active = i == selected;
            drawRoundedRect(g, x + 7, rowY, w - 14, 42, 7,
                    active ? 0xFF292830 : 0xD91B1C21);
            if (active) {
                g.fill(x + 7, rowY, x + 9, rowY + 42,
                        ClientModules.getThemeEndColor());
            }

            g.drawString(font, THEMES[i], x + 13, rowY + 7,
                    active ? 0xFFF2EFF7 : 0xFFB7B4BE, false);
            drawGradient(g, x + 13, rowY + 24, w - 26, 10,
                    themeStart(i), themeEnd(i));

            if (active) {
                g.drawString(font, "✓", x + w - 19, rowY + 7,
                        0xFFF6F2FA, false);
            }
            rowY += 48;
        }
    }

    private int themeStart(int index) {
        return ClientModules.getThemeStartColor(index);
    }

    private int themeEnd(int index) {
        return ClientModules.getThemeEndColor(index);
    }

    private void drawGradient(GuiGraphics g, int x, int y, int w, int h,
                              int startColor, int endColor) {
        int segments = Math.max(1, w / 4);
        for (int i = 0; i < segments; i++) {
            int sx = x + (w * i) / segments;
            int ex = x + (w * (i + 1)) / segments;
            int color = lerpColor(startColor, endColor, i / (float)Math.max(1, segments - 1));
            g.fill(sx, y, ex, y + h, color);
        }
    }

    private static int lerpColor(int a, int b, float t) {
        int aa = (a >>> 24) & 255, ar = (a >>> 16) & 255;
        int ag = (a >>> 8) & 255, ab = a & 255;
        int ba = (b >>> 24) & 255, br = (b >>> 16) & 255;
        int bg = (b >>> 8) & 255, bb = b & 255;
        int ra = Math.round(aa + (ba - aa) * t);
        int rr = Math.round(ar + (br - ar) * t);
        int rg = Math.round(ag + (bg - ag) * t);
        int rb = Math.round(ab + (bb - ab) * t);
        return (ra << 24) | (rr << 16) | (rg << 8) | rb;
    }

    private void renderModuleSettings(GuiGraphics g, int index,
                                      int x, int y, int w, int h) {
        int right = x + w - 8;
        int left = x + 8;

        drawPill(g, left, y + 47, w - 16, 23, "‹  BACK TO " + COLUMNS[index].toUpperCase(),
                false);
        g.drawString(font, selectedModule, left + 2, y + 83,
                0xFFF2EEF7, false);
        g.drawString(font, moduleSubtitle(selectedModule), left + 2, y + 98,
                0xFF85828D, false);

        drawSettingsRow(g, left, y + 119, right, "Enable",
                ClientModules.isEnabled(selectedModule)
                        ? "ON" : "OFF",
                ClientModules.isEnabled(selectedModule));

        drawSettingsRow(g, left, y + 162, right, "Keybind",
                bindingModule != null ? "PRESS..." : ClientModules.getBindName(selectedModule),
                bindingModule != null);

        drawRoundedRect(g, left, y + 211, right - left, 116, 9, 0xD91B1C21);
        renderOption(g, left, y + 211, right, selectedModule);
        g.drawString(font, "AUTO-SAVED", left + 3, y + 341, 0xFF77747F, false);
    }

    private void renderOption(GuiGraphics g, int x, int y, int right, String module) {
        switch (module) {
            case "FullBright" -> {
                g.drawString(font, "Brightness", x + 8, y + 12, 0xFFE7E3EB, false);
                drawCentered(g, Integer.toString(ClientModules.getBrightness()),
                        right - 35, y + 12, 28, ClientModules.getThemeStartColor());
                drawSlider(g, x + 10, y + 61, right - 10, y + 66,
                        ClientModules.getBrightness() / 16.0);
                g.drawString(font, "1", x + 9, y + 76, 0xFF77747F, false);
                drawRightText(g, "16", right - 12, y + 76, 0xFF77747F);
            }
            case "Zoom" -> {
                g.drawString(font, "Zoom FOV", x + 8, y + 12, 0xFFE7E3EB, false);
                drawRightText(g, Integer.toString(ClientModules.getZoomFov()),
                        right - 9, y + 12, ClientModules.getThemeStartColor());
                drawSlider(g, x + 10, y + 61, right - 10, y + 66,
                        (ClientModules.getZoomFov() - 10) / 60.0);
                g.drawString(font, "10", x + 9, y + 76, 0xFF77747F, false);
                drawRightText(g, "70", right - 12, y + 76, 0xFF77747F);
            }
            case "AutoSprint" -> {
                g.drawString(font, "Sprint Mode", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.isOmniSprint() ? "OMNI" : "FORWARD",
                        ClientModules.isOmniSprint());
            }
            case "FPS", "Coordinates" -> {
                g.drawString(font, "HUD Alignment", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.isHudRight(module) ? "RIGHT" : "LEFT",
                        ClientModules.isHudRight(module));
            }
            case "ArrayList" -> {
                g.drawString(font, "Show Enabled Modules", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.isEnabled("ArrayList") ? "ON" : "OFF",
                        ClientModules.isEnabled("ArrayList"));
            }
            case "ChinaHat" -> {
                g.drawString(font, "Decorative hat above your player", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "THEME COLOR", true);
                drawGradient(g, x + 8, y + 83, right - x - 16, 10,
                        ClientModules.getThemeStartColor(), ClientModules.getThemeEndColor());
            }
            case "AspectRatio" -> {
                g.drawString(font, "Screen aspect ratio", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.getAspectRatioName() + "  ·  CLICK TO CYCLE", true);
            }
            case "Crosshair" -> {
                g.drawString(font, "Crosshair style", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.getCrosshairStyleName() + "  ·  CLICK TO CYCLE", true);
            }
            case "FreeLook" -> {
                g.drawString(font, "Look around without turning your player", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "CAMERA ONLY", true);
            }
            case "BlockOverlay" -> {
                g.drawString(font, "Target block fill opacity", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.getBlockOverlayOpacity() + "  ·  CLICK TO CYCLE", true);
            }
            case "HitColor" -> {
                g.drawString(font, "Target flash on successful attack", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "THEME COLOR", true);
                drawGradient(g, x + 8, y + 83, right - x - 16, 10,
                        ClientModules.getThemeStartColor(), ClientModules.getThemeEndColor());
            }
            case "TabAnimation", "ChatAnimation", "HotbarAnimation" -> {
                g.drawString(font, "Smooth slide transition", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "SOFT SLIDE", true);
            }
            default -> g.drawString(font, "No extra settings", x + 8, y + 13, 0xFF88858F, false);
        }
    }

    private void drawSettingsRow(GuiGraphics g, int x, int y, int right,
                                 String label, String value, boolean active) {
        drawRoundedRect(g, x, y, right - x, 35, 7, 0xD91B1C21);
        g.drawString(font, label, x + 9, y + 13, 0xFFE6E2EA, false);
        int pillW = Math.max(42, Math.min(62, font.width(value) + 14));
        drawPill(g, right - pillW - 7, y + 7, pillW, 21, value, active);
    }

    private void drawSlider(GuiGraphics g, int x1, int y1, int x2, int y2, double progress) {
        drawRoundedRect(g, x1, y1, x2 - x1, y2 - y1, 3, 0xFF3B3B44);
        int fillX = x1 + (int)((x2 - x1) * Math.max(0.0, Math.min(1.0, progress)));
        drawRoundedRect(g, x1, y1, Math.max(0, fillX - x1), y2 - y1, 3,
                ClientModules.getThemeEndColor());
        g.fill(fillX - 3, y1 - 4, fillX + 3, y2 + 4, 0xFFF4F0F8);
    }

    private void drawPill(GuiGraphics g, int x, int y, int w, int h,
                          String text, boolean active) {
        int activeColor = ClientModules.getThemeEndColor();
        drawRoundedRect(g, x, y, w, h, Math.min(9, h / 2), active ? activeColor : 0xFF35353E);
        drawCentered(g, text, x, y + (h - 8) / 2, w,
                active ? 0xFFF8F5FC : 0xFFB7B4BE);
    }

    private void drawRoundedRect(GuiGraphics g, int x, int y, int w, int h,
                                 int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }

        g.fill(x + r, y, x + w - r, y + h, color);
        g.fill(x, y + r, x + r, y + h - r, color);
        g.fill(x + w - r, y + r, x + w, y + h - r, color);

        for (int row = 0; row < r; row++) {
            double dy = r - row - 0.5;
            int inset = (int)Math.ceil(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
            g.fill(x + inset, y + h - 1 - row, x + w - inset, y + h - row, color);
        }
    }

    private void drawCentered(GuiGraphics g, String text, int x, int y, int w, int color) {
        int textWidth = font.width(text);
        g.drawString(font, text, x + Math.max(2, (w - textWidth) / 2), y, color, false);
    }

    private void drawRightText(GuiGraphics g, String text, int right, int y, int color) {
        g.drawString(font, text, right - font.width(text), y, color, false);
    }

    private String trimToWidth(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text;
        String suffix = "...";
        String result = text;
        while (!result.isEmpty() && font.width(result + suffix) > maxWidth) {
            result = result.substring(0, result.length() - 1);
        }
        return result.isEmpty() ? suffix : result + suffix;
    }

    private String moduleSubtitle(String module) {
        return switch (module) {
            case "FullBright" -> "World lighting";
            case "Zoom" -> "Camera field of view";
            case "AutoSprint" -> "Movement assistance";
            case "FPS" -> "Frame rate overlay";
            case "Coordinates" -> "Position overlay";
            case "ArrayList" -> "Active module list";
            case "ChinaHat" -> "Decorative player cosmetic";
            case "AspectRatio" -> "Adjusts the world projection";
            case "Crosshair" -> "Custom in-game crosshair";
            case "FreeLook" -> "Independent camera rotation";
            case "BlockOverlay" -> "Pulse-style target block highlight";
            case "HitColor" -> "Color flash on hit";
            case "TabAnimation" -> "Animated player list";
            case "ChatAnimation" -> "Animated chat messages";
            case "HotbarAnimation" -> "Animated selected slot";
            default -> "NEXUS module";
        };
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        updateLayout();
        double mx = click.x();
        double my = click.y();

        // Top shortcuts.
        if (click.button() == 0 && my >= 7 && my <= 34) {
            if (mx >= 120 && mx <= 212) {
                activeColumn = 3;
                selectedModule = null;
                return true;
            }
            if (mx >= 219 && mx <= 311) {
                ClientModules.toggle("ArrayList", Minecraft.getInstance());
                return true;
            }
        }

        if (selectedModule != null && selectedColumn() >= 0) {
            int index = selectedColumn();
            int x = columnX(index);
            int left = x + 8;
            int right = x + columnWidth - 8;

            if (click.button() == 0 && inside(mx, my, left, panelY + 47, right, panelY + 70)) {
                selectedModule = null;
                bindingModule = null;
                return true;
            }

            if (click.button() == 0 && inside(mx, my, left, panelY + 119, right, panelY + 154)) {
                ClientModules.toggle(selectedModule, Minecraft.getInstance());
                return true;
            }

            if (click.button() == 0 && inside(mx, my, left, panelY + 162, right, panelY + 197)) {
                bindingModule = selectedModule;
                return true;
            }

            if (click.button() == 0 && inside(mx, my, left, panelY + 211, right, panelY + 327)) {
                switch (selectedModule) {
                    case "FullBright" -> {
                        double progress = clampDouble((mx - (left + 10.0)) / (right - left - 20.0), 0.0, 1.0);
                        ClientModules.setBrightness((int)Math.round(progress * 15.0) + 1,
                                Minecraft.getInstance());
                    }
                    case "Zoom" -> {
                        double progress = clampDouble((mx - (left + 10.0)) / (right - left - 20.0), 0.0, 1.0);
                        ClientModules.setZoomFov((int)Math.round(progress * 60.0) + 10,
                                Minecraft.getInstance());
                    }
                    case "AutoSprint" -> ClientModules.toggleSprintMode();
                    case "FPS", "Coordinates" -> ClientModules.toggleHudSide(selectedModule);
                    case "ArrayList" -> ClientModules.toggle("ArrayList", Minecraft.getInstance());
                    case "AspectRatio" -> ClientModules.cycleAspectRatio();
                    case "Crosshair" -> ClientModules.cycleCrosshairStyle();
                    case "BlockOverlay" -> ClientModules.cycleBlockOverlayOpacity();
                }
                return true;
            }
        }

        // Category and function interactions.
        for (int i = 0; i < COLUMNS.length; i++) {
            int x = columnX(i);
            if (!inside(mx, my, x, panelY, x + columnWidth, panelY + panelHeight)) continue;

            activeColumn = i;

            if (i == 4 && click.button() == 0) {
                int rowY = panelY + 48;
                for (int theme = 0; theme < THEMES.length; theme++) {
                    if (inside(mx, my, x + 7, rowY, x + columnWidth - 7, rowY + 42)) {
                        ClientModules.setThemeIndex(theme);
                        return true;
                    }
                    rowY += 48;
                }
                return true;
            }

            if (i == 3 && click.button() == 0) {
                int rowY = panelY + 86;
                for (String module : BIND_MODULES) {
                    if (inside(mx, my, x + 7, rowY, x + columnWidth - 7, rowY + 36)) {
                        bindingModule = module;
                        return true;
                    }
                    rowY += 40;
                }
                return true;
            }

            if (i != 3 && i != 4) {
                String[] modules = MODULES[i];
                int rowY = panelY + 46;
                for (String module : modules) {
                    if (inside(mx, my, x + 7, rowY, x + columnWidth - 7, rowY + 28)) {
                        if (click.button() == 1) {
                            selectedModule = module;
                            bindingModule = null;
                        } else if (click.button() == 0) {
                            ClientModules.toggle(module, Minecraft.getInstance());
                        }
                        return true;
                    }
                    rowY += 34;
                }
            }
            return true;
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (bindingModule != null) {
            int key = InputConstants.getKey(input).getValue();
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                bindingModule = null;
                return true;
            }
            if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
                ClientModules.setBind(bindingModule, 0);
                bindingModule = null;
                return true;
            }
            if (key != GLFW.GLFW_KEY_UNKNOWN) {
                ClientModules.setBind(bindingModule, key);
                bindingModule = null;
            }
            return true;
        }

        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (selectedModule != null) selectedModule = null;
            else onClose();
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    private static boolean inside(double x, double y, int left, int top, int right, int bottom) {
        return x >= left && x <= right && y >= top && y <= bottom;
    }

    private static int withAlpha(int color, int alpha) {
        int safeAlpha = Math.max(0, Math.min(255, alpha));
        return (safeAlpha << 24) | (color & 0x00FFFFFF);
    }

    private static double clampDouble(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override public void onClose() { super.onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
