package dev.nexus.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class NexusScreen extends Screen {
    private static final int PANEL_WIDTH = 560;
    private static final int PANEL_HEIGHT = 330;
    private static final String[] CATEGORIES = {"Visuals", "HUD", "Movement", "Render", "Settings"};
    private static final String[][] MODULES = {
            {"FullBright", "Zoom"},
            {"FPS", "Coordinates", "ArrayList"},
            {"AutoSprint"},
            {},
            {}
    };

    private int panelX, panelY, selectedCategory;
    private boolean positioned, dragging;
    private double dragOffsetX, dragOffsetY;
    private String selectedModule;
    private String bindingModule;

    public NexusScreen() { super(Component.literal("NEXUS Client")); }

    private int panelW() { return Math.min(PANEL_WIDTH, Math.max(220, width - 12)); }
    private int panelH() { return Math.min(PANEL_HEIGHT, Math.max(160, height - 12)); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int pw = panelW(), ph = panelH();
        if (!positioned) {
            panelX = Math.max(0, (width - pw) / 2);
            panelY = Math.max(0, (height - ph) / 2);
            positioned = true;
        }
        panelX = clamp(panelX, 0, Math.max(0, width - pw));
        panelY = clamp(panelY, 0, Math.max(0, height - ph));

        g.fill(0, 0, width, height, 0x99060910);
        g.fill(panelX, panelY, panelX + pw, panelY + ph, 0xF012141D);
        g.fill(panelX, panelY, panelX + pw, panelY + 3, 0xFF9B76E8);
        g.fill(panelX, panelY + 3, panelX + pw, panelY + 55, 0xFF171923);
        g.drawString(font, "N E X U S", panelX + 18, panelY + 15, 0xFFE7DDFB, false);
        g.drawString(font, "CLIENT  /  FABRIC 1.21.11", panelX + 18, panelY + 32, 0xFF85899B, false);

        if (pw >= 380) {
            g.drawString(font, "RIGHT SHIFT  ·  ESC", panelX + pw - 142, panelY + 23, 0xFF8F91A1, false);
            int sx = panelX + 12, sy = panelY + 68;
            g.fill(sx, sy, sx + 132, panelY + ph - 14, 0xFF191C27);
            for (int i = 0; i < CATEGORIES.length; i++) {
                int ry = sy + 10 + i * 38;
                boolean active = i == selectedCategory;
                if (active) {
                    g.fill(sx + 7, ry - 5, sx + 125, ry + 24, 0xFF302741);
                    g.fill(sx + 7, ry - 5, sx + 10, ry + 24, 0xFFB18AEF);
                }
                g.drawString(font, CATEGORIES[i], sx + 18, ry + 4,
                        active ? 0xFFE8DDFB : 0xFFA3A6B4, false);
            }

            int cx = panelX + 160, cy = panelY + 76;
            if (selectedModule == null) {
                renderModuleList(g, cx, cy, pw, ph);
            } else {
                renderModuleSettings(g, cx, cy, pw, ph);
            }
        } else {
            g.drawString(font, "Resize game window for full GUI", panelX + 14, panelY + 76, 0xFFD8D3E2, false);
        }
    }

    private void renderModuleList(GuiGraphics g, int cx, int cy, int pw, int ph) {
        g.drawString(font, CATEGORIES[selectedCategory], cx, cy, 0xFFE8E3F1, false);
        g.drawString(font, "LEFT CLICK  ENABLE     RIGHT CLICK  SETTINGS",
                cx, cy + 17, 0xFF85899B, false);
        g.fill(cx, cy + 40, panelX + pw - 16, cy + 41, 0xFF303340);

        String[] modules = MODULES[selectedCategory];
        if (modules.length == 0) {
            String note = selectedCategory == 3
                    ? "Render overlays are coming next."
                    : selectedCategory == 4
                    ? "Configuration options are coming next."
                    : "No options in this section yet.";
            g.drawString(font, note, cx + 2, cy + 62, 0xFF9A9DAB, false);
            return;
        }

        for (int i = 0; i < modules.length; i++) {
            int ry = cy + 50 + i * 43;
            if (ry + 34 > panelY + ph - 8) break;

            String name = modules[i];
            boolean enabled = ClientModules.isEnabled(name);
            g.fill(cx, ry, panelX + pw - 16, ry + 35, 0xFF1B1E29);
            g.fill(cx, ry, cx + 2, ry + 35, enabled ? 0xFFAA86E8 : 0xFF343744);
            g.drawString(font, name, cx + 11, ry + 12, 0xFFE3DFEA, false);

            int right = panelX + pw - 26;
            drawPill(g, right - 114, ry + 8, 52, 19,
                    ClientModules.getBindName(name), false);
            drawPill(g, right - 54, ry + 8, 46, 19,
                    enabled ? "ON" : "OFF", enabled);
        }
    }

    private void renderModuleSettings(GuiGraphics g, int cx, int cy, int pw, int ph) {
        int right = panelX + pw - 16;
        String name = selectedModule;

        g.drawString(font, "‹  BACK TO " + CATEGORIES[selectedCategory].toUpperCase(),
                cx, cy, 0xFFBDA5E8, false);
        g.drawString(font, name, cx, cy + 21, 0xFFE8E3F1, false);
        g.drawString(font, moduleDescription(name), cx, cy + 38, 0xFF85899B, false);
        g.fill(cx, cy + 58, right, cy + 59, 0xFF303340);

        drawSettingRow(g, cx, cy + 70, right, "Enable",
                "Turn this module on or off", ClientModules.isEnabled(name),
                ClientModules.isEnabled(name) ? "ON" : "OFF");

        drawSettingRow(g, cx, cy + 112, right, "Keybind",
                bindingModule != null ? "Press a key  ·  ESC cancels  ·  BACKSPACE clears"
                        : "Click the key button to change the bind",
                false, bindingModule != null ? "PRESS..." : ClientModules.getBindName(name));

        int optionY = cy + 154;
        g.fill(cx, optionY, right, optionY + 57, 0xFF1B1E29);
        drawOption(g, cx, optionY, right, name);

        g.drawString(font, "Changes are saved automatically",
                cx + 2, cy + 226, 0xFF777B8B, false);
    }

    private void drawSettingRow(GuiGraphics g, int x, int y, int right,
                                String title, String subtitle, boolean enabled, String value) {
        g.fill(x, y, right, y + 35, 0xFF1B1E29);
        g.drawString(font, title, x + 10, y + 6, 0xFFE6E1EE, false);
        g.drawString(font, subtitle, x + 10, y + 20, 0xFF85899B, false);
        int pillWidth = title.equals("Keybind") ? 78 : 48;
        drawPill(g, right - pillWidth - 9, y + 8, pillWidth, 19, value,
                title.equals("Enable") && enabled);
    }

    private void drawOption(GuiGraphics g, int x, int y, int right, String module) {
        switch (module) {
            case "FullBright" -> {
                g.drawString(font, "Brightness strength", x + 10, y + 8, 0xFFE6E1EE, false);
                String value = Integer.toString(ClientModules.getBrightness());
                g.drawString(font, value, right - 27, y + 8, 0xFFBFA4F2, false);
                drawSlider(g, x + 10, y + 34, right - 10, y + 39,
                        ClientModules.getBrightness() / 16.0);
            }
            case "Zoom" -> {
                g.drawString(font, "Zoom field of view", x + 10, y + 8, 0xFFE6E1EE, false);
                g.drawString(font, Integer.toString(ClientModules.getZoomFov()),
                        right - 27, y + 8, 0xFFBFA4F2, false);
                double progress = (ClientModules.getZoomFov() - 10) / 60.0;
                drawSlider(g, x + 10, y + 34, right - 10, y + 39, progress);
            }
            case "AutoSprint" -> {
                g.drawString(font, "Sprint mode", x + 10, y + 11, 0xFFE6E1EE, false);
                drawPill(g, right - 104, y + 18, 94, 24,
                        ClientModules.isOmniSprint() ? "OMNI" : "FORWARD",
                        ClientModules.isOmniSprint());
            }
            case "FPS", "Coordinates" -> {
                g.drawString(font, "HUD alignment", x + 10, y + 11, 0xFFE6E1EE, false);
                drawPill(g, right - 90, y + 18, 80, 24,
                        ClientModules.isHudRight(module) ? "RIGHT" : "LEFT",
                        ClientModules.isHudRight(module));
            }
            case "ArrayList" -> {
                g.drawString(font, "Show enabled modules at screen right",
                        x + 10, y + 11, 0xFFE6E1EE, false);
                drawPill(g, right - 55, y + 18, 45, 24,
                        ClientModules.isEnabled("ArrayList") ? "ON" : "OFF",
                        ClientModules.isEnabled("ArrayList"));
            }
            default -> g.drawString(font, "No extra settings", x + 10, y + 20, 0xFF9A9DAB, false);
        }
    }

    private void drawSlider(GuiGraphics g, int x1, int y1, int x2, int y2, double progress) {
        g.fill(x1, y1, x2, y2, 0xFF353746);
        int fillX = x1 + (int)((x2 - x1) * Math.max(0.0, Math.min(1.0, progress)));
        g.fill(x1, y1, fillX, y2, 0xFFAA86E8);
        g.fill(fillX - 3, y1 - 3, fillX + 3, y2 + 3, 0xFFE5D7FF);
    }

    private void drawPill(GuiGraphics g, int x, int y, int w, int h,
                          String text, boolean active) {
        g.fill(x, y, x + w, y + h, active ? 0xFF554078 : 0xFF343744);
        int tw = font.width(text);
        g.drawString(font, text, x + Math.max(4, (w - tw) / 2), y + (h - 8) / 2,
                active ? 0xFFF0E6FF : 0xFFB0B2BD, false);
    }

    private String moduleDescription(String name) {
        return switch (name) {
            case "FullBright" -> "Adjusts the game's brightness while enabled.";
            case "Zoom" -> "Applies a narrower field of view while enabled.";
            case "AutoSprint" -> "Automatically sprints while the player is moving.";
            case "FPS" -> "Shows the current frame rate on the HUD.";
            case "Coordinates" -> "Shows the player's block coordinates on the HUD.";
            case "ArrayList" -> "Shows enabled NEXUS modules on the right side.";
            default -> "NEXUS module settings";
        };
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mx = click.x(), my = click.y();

        if (selectedModule != null && click.button() == 0) {
            int cx = panelX + 160, cy = panelY + 76;
            int right = panelX + panelW() - 16;

            if (inside(mx, my, cx - 2, cy - 4, cx + 170, cy + 15)) {
                selectedModule = null;
                bindingModule = null;
                return true;
            }

            if (inside(mx, my, cx, cy + 70, right, cy + 105)) {
                ClientModules.toggle(selectedModule, Minecraft.getInstance());
                return true;
            }

            if (inside(mx, my, right - 90, cy + 112, right, cy + 147)) {
                bindingModule = selectedModule;
                return true;
            }

            if (inside(mx, my, cx, cy + 154, right, cy + 211)) {
                switch (selectedModule) {
                    case "FullBright" -> {
                        int sliderX = cx + 10;
                        int sliderRight = right - 10;
                        double progress = clampDouble((mx - sliderX) / (sliderRight - sliderX), 0.0, 1.0);
                        ClientModules.setBrightness((int)Math.round(progress * 15.0) + 1,
                                Minecraft.getInstance());
                    }
                    case "Zoom" -> {
                        int sliderX = cx + 10;
                        int sliderRight = right - 10;
                        double progress = clampDouble((mx - sliderX) / (sliderRight - sliderX), 0.0, 1.0);
                        ClientModules.setZoomFov((int)Math.round(progress * 60.0) + 10,
                                Minecraft.getInstance());
                    }
                    case "AutoSprint" -> ClientModules.toggleSprintMode();
                    case "FPS", "Coordinates" -> ClientModules.toggleHudSide(selectedModule);
                    case "ArrayList" -> ClientModules.toggle("ArrayList", Minecraft.getInstance());
                }
                return true;
            }
        }

        if (panelW() >= 380 && (click.button() == 0 || click.button() == 1)) {
            int sx = panelX + 12, sy = panelY + 68;
            if (click.button() == 0) {
                for (int i = 0; i < CATEGORIES.length; i++) {
                    int ry = sy + 10 + i * 38;
                    if (inside(mx, my, sx + 7, ry - 5, sx + 125, ry + 24)) {
                        selectedCategory = i;
                        selectedModule = null;
                        bindingModule = null;
                        return true;
                    }
                }
            }

            if (selectedModule == null) {
                int cx = panelX + 160, cy = panelY + 76;
                String[] modules = MODULES[selectedCategory];
                for (int i = 0; i < modules.length; i++) {
                    int ry = cy + 50 + i * 43;
                    if (inside(mx, my, cx, ry, panelX + panelW() - 16, ry + 35)) {
                        if (click.button() == 1) {
                            selectedModule = modules[i];
                            bindingModule = null;
                        } else {
                            ClientModules.toggle(modules[i], Minecraft.getInstance());
                        }
                        return true;
                    }
                }
            }
        }

        if (click.button() == 0 && mx >= panelX && mx <= panelX + panelW()
                && my >= panelY && my <= panelY + 55) {
            dragging = true;
            dragOffsetX = mx - panelX;
            dragOffsetY = my - panelY;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (click.button() == 0) dragging = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
        if (dragging && click.button() == 0) {
            panelX = clamp((int)(click.x() - dragOffsetX), 0, Math.max(0, width - panelW()));
            panelY = clamp((int)(click.y() - dragOffsetY), 0, Math.max(0, height - panelH()));
            return true;
        }
        return super.mouseDragged(click, dx, dy);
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

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clampDouble(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override public void onClose() { super.onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
