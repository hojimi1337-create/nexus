package dev.nexus.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class NexusScreen extends Screen {
    private static final int PANEL_WIDTH = 560;
    private static final int PANEL_HEIGHT = 330;
    private static final String[] CATEGORIES = {"Visuals", "HUD", "Movement", "Render", "Settings"};
    private int panelX, panelY, selectedCategory;
    private boolean positioned, dragging;
    private double dragOffsetX, dragOffsetY;

    public NexusScreen() { super(Component.literal("NEXUS Client")); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (!positioned) {
            panelX = (width - PANEL_WIDTH) / 2;
            panelY = (height - PANEL_HEIGHT) / 2;
            positioned = true;
        }
        g.fill(0, 0, width, height, 0x99060910);
        g.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xF012141D);
        g.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + 3, 0xFF9B76E8);
        g.fill(panelX, panelY + 3, panelX + PANEL_WIDTH, panelY + 55, 0xFF171923);
        g.drawString(font, "N E X U S", panelX + 18, panelY + 15, 0xFFE7DDFB, false);
        g.drawString(font, "CLIENT  /  FABRIC 1.21.11", panelX + 18, panelY + 32, 0xFF85899B, false);
        g.drawString(font, "RIGHT SHIFT  ·  ESC", panelX + PANEL_WIDTH - 142, panelY + 23, 0xFF8F91A1, false);

        int sx = panelX + 12, sy = panelY + 68;
        g.fill(sx, sy, sx + 132, panelY + PANEL_HEIGHT - 14, 0xFF191C27);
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
        g.drawString(font, "NEXUS CLIENT  /  WORKSPACE", cx, cy + 17, 0xFF85899B, false);
        g.fill(cx, cy + 40, panelX + PANEL_WIDTH - 16, cy + 41, 0xFF303340);
        g.fill(cx, cy + 54, panelX + PANEL_WIDTH - 16, cy + 112, 0xFF1B1E29);
        g.drawString(font, "The interface foundation is ready.", cx + 13, cy + 69, 0xFFD8D3E2, false);
        g.drawString(font, "Feature modules will be added and tested one by one.", cx + 13, cy + 87, 0xFF9296A5, false);
        g.drawString(font, "Drag the top bar to move this window.", cx, panelY + PANEL_HEIGHT - 25, 0xFF777D8E, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            int sx = panelX + 12, sy = panelY + 68;
            for (int i = 0; i < CATEGORIES.length; i++) {
                int ry = sy + 10 + i * 38;
                if (mx >= sx + 7 && mx <= sx + 125 && my >= ry - 5 && my <= ry + 24) {
                    selectedCategory = i;
                    return true;
                }
            }
            if (mx >= panelX && mx <= panelX + PANEL_WIDTH && my >= panelY && my <= panelY + 55) {
                dragging = true;
                dragOffsetX = mx - panelX;
                dragOffsetY = my - panelY;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (click.button() == 0) dragging = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging && click.button() == 0) {
            panelX = clamp((int)(click.x() - dragOffsetX), 0, Math.max(0, width - PANEL_WIDTH));
            panelY = clamp((int)(click.y() - dragOffsetY), 0, Math.max(0, height - PANEL_HEIGHT));
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public boolean isPauseScreen() { return false; }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
}
