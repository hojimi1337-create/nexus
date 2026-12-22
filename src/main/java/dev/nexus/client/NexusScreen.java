package dev.nexus.client;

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
            {"FPS", "Coordinates"},
            {"AutoSprint"},
            {},
            {}
    };
    private int panelX, panelY, selectedCategory;
    private boolean positioned, dragging;
    private double dragOffsetX, dragOffsetY;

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
                g.drawString(font, CATEGORIES[i], sx + 18, ry + 4, active ? 0xFFE8DDFB : 0xFFA3A6B4, false);
            }

            int cx = panelX + 160, cy = panelY + 76;
            g.drawString(font, CATEGORIES[selectedCategory], cx, cy, 0xFFE8E3F1, false);
            g.drawString(font, "CLIENT MODULES", cx, cy + 17, 0xFF85899B, false);
            g.fill(cx, cy + 40, panelX + pw - 16, cy + 41, 0xFF303340);

            String[] modules = MODULES[selectedCategory];
            if (modules.length == 0) {
                String note = selectedCategory == 3
                        ? "Render overlays are coming next."
                        : selectedCategory == 4
                        ? "Configuration options are coming next."
                        : "No options in this section yet.";
                g.drawString(font, note, cx + 2, cy + 62, 0xFF9A9DAB, false);
            } else {
                for (int i = 0; i < modules.length; i++) {
                    int ry = cy + 50 + i * 39;
                    if (ry + 30 > panelY + ph - 8) break;
                    boolean enabled = ClientModules.isEnabled(modules[i]);
                    g.fill(cx, ry, panelX + pw - 16, ry + 32, 0xFF1B1E29);
                    g.drawString(font, modules[i], cx + 11, ry + 8, 0xFFE3DFEA, false);
                    int bx = panelX + pw - 76;
                    g.fill(bx, ry + 7, bx + 49, ry + 25, enabled ? 0xFF554078 : 0xFF343744);
                    g.drawString(font, enabled ? "ON" : "OFF", bx + 14, ry + 12,
                            enabled ? 0xFFF0E6FF : 0xFFB0B2BD, false);
                }
            }
        } else {
            g.drawString(font, "Resize game window for full GUI", panelX + 14, panelY + 76, 0xFFD8D3E2, false);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0 && panelW() >= 380) {
            int sx = panelX + 12, sy = panelY + 68;
            for (int i = 0; i < CATEGORIES.length; i++) {
                int ry = sy + 10 + i * 38;
                if (mx >= sx + 7 && mx <= sx + 125 && my >= ry - 5 && my <= ry + 24) {
                    selectedCategory = i;
                    return true;
                }
            }

            int cx = panelX + 160, cy = panelY + 76;
            String[] modules = MODULES[selectedCategory];
            for (int i = 0; i < modules.length; i++) {
                int ry = cy + 50 + i * 39;
                if (mx >= cx && mx <= panelX + panelW() - 16 && my >= ry && my <= ry + 32) {
                    ClientModules.toggle(modules[i], Minecraft.getInstance());
                    return true;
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
        if (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public void onClose() { super.onClose(); }
    @Override public boolean isPauseScreen() { return false; }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
}
