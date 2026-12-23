package dev.nexus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class NexusTitleScreen extends Screen {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath(
            NexusClient.MOD_ID, "textures/gui/nexus_logo.png");

    public NexusTitleScreen() {
        super(Component.literal("NEXUS CLIENT"));
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(410, Math.max(220, Math.round(this.width * 0.43F)));
        int buttonHeight = Math.max(38, Math.min(46, Math.round(this.height * 0.047F)));
        int gap = Math.max(7, Math.round(buttonHeight * 0.34F));
        int x = (this.width - buttonWidth) / 2;
        int startY = Math.round(this.height * 0.41F);

        this.addRenderableWidget(new NexusMenuButton(
                x, startY, buttonWidth, buttonHeight,
                Component.literal("singleplayer"),
                () -> this.minecraft.setScreen(new SelectWorldScreen(this))));

        this.addRenderableWidget(new NexusMenuButton(
                x, startY + buttonHeight + gap, buttonWidth, buttonHeight,
                Component.literal("multiplayer"),
                () -> {
                    Screen multiplayer = this.minecraft.options.skipMultiplayerWarning
                            ? new JoinMultiplayerScreen(this)
                            : new SafetyScreen(this);
                    this.minecraft.setScreen(multiplayer);
                }));

        this.addRenderableWidget(new NexusMenuButton(
                x, startY + (buttonHeight + gap) * 2, buttonWidth, buttonHeight,
                Component.literal("options"),
                () -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options))));

        int exitHeight = Math.max(34, Math.min(42, Math.round(this.height * 0.043F)));
        this.addRenderableWidget(new NexusMenuButton(
                4, this.height - exitHeight - 5, this.width - 8, exitHeight,
                Component.literal("exit"),
                () -> this.minecraft.stop()));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // The custom menu has its own static starfield; do not render the vanilla panorama.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xFF08080D);

        // A restrained purple-black vignette and a subtle oversized brand mark.
        graphics.fill(0, 0, this.width, this.height, 0x180C0718);
        int markSize = Math.min(this.height * 2, this.width);
        int markX = this.width - markSize / 2;
        int markY = Math.max(8, this.height / 16);
        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO,
                markX, markY, 0.0F, 0.0F, markSize, markSize, 128, 128);
        graphics.fill(0, 0, this.width, this.height, 0xE808080D);

        // Deterministic little cross-shaped stars, so they do not flicker between frames.
        for (int i = 0; i < 76; i++) {
            int sx = Math.floorMod(i * 193 + i * i * 17 + 41, Math.max(1, this.width));
            int sy = Math.floorMod(i * 127 + i * i * 29 + 13, Math.max(1, this.height));
            int size = 1 + (i % 5 == 0 ? 2 : (i % 3 == 0 ? 1 : 0));
            int color = i % 4 == 0 ? 0xFF777681 : 0xFF55545E;
            graphics.fill(sx - size, sy, sx + size + 1, sy + 1, color);
            graphics.fill(sx, sy - size, sx + 1, sy + size + 1, color);
            if (size >= 3) {
                graphics.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xFF777681);
            }
        }

        // Logo lockup.
        int logoHeight = Math.max(66, Math.min(112, Math.round(this.height * 0.145F)));
        int logoWidth = logoHeight;
        String brand = "NEXUS";
        String subtitle = "C  L  I  E  N  T";
        int brandWidth = this.font.width(brand);
        int subtitleWidth = this.font.width(subtitle);
        int textWidth = Math.max(brandWidth, subtitleWidth);
        int lockupWidth = logoWidth + 24 + textWidth;
        int lockupX = (this.width - lockupWidth) / 2;
        int logoY = Math.max(22, Math.round(this.height * 0.145F));

        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO,
                lockupX, logoY, 0.0F, 0.0F, logoWidth, logoHeight, 128, 128);
        graphics.drawString(this.font, brand, lockupX + logoWidth + 20,
                logoY + Math.round(logoHeight * 0.16F), 0xFFF4F2F8, false);
        graphics.drawString(this.font, subtitle, lockupX + logoWidth + 22,
                logoY + Math.round(logoHeight * 0.69F), 0xFF9864F4, false);

        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private static void drawRounded(GuiGraphics graphics, int x, int y, int width,
                                    int height, int radius, int color) {
        if (width <= 0 || height <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        if (r == 0) {
            graphics.fill(x, y, x + width, y + height, color);
            return;
        }
        graphics.fill(x + r, y, x + width - r, y + height, color);
        graphics.fill(x, y + r, x + r, y + height - r, color);
        graphics.fill(x + width - r, y + r, x + width, y + height - r, color);
        for (int row = 0; row < r; row++) {
            double dy = r - row - 0.5;
            int inset = (int) Math.ceil(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
            graphics.fill(x + inset, y + height - 1 - row,
                    x + width - inset, y + height - row, color);
        }
    }

    private static final class NexusMenuButton extends AbstractButton {
        private final Runnable action;

        private NexusMenuButton(int x, int y, int width, int height,
                                Component label, Runnable action) {
            super(x, y, width, height, label);
            this.action = action;
        }

        @Override
        protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            boolean hover = this.isHovered || this.isFocused();
            int x = this.getX();
            int y = this.getY();
            int w = this.getWidth();
            int h = this.getHeight();

            drawRounded(graphics, x, y, w, h, 9,
                    hover ? 0xFF393941 : 0xFF29292F);
            drawRounded(graphics, x + 3, y + 3, w - 6, h - 6, 7,
                    hover ? 0xFF17171D : 0xFF101014);

            String label = this.getMessage().getString();
            int labelWidth = Minecraft.getInstance().font.width(label);
            graphics.drawString(Minecraft.getInstance().font, label,
                    x + (w - labelWidth) / 2,
                    y + (h - 8) / 2,
                    hover ? 0xFFFFFFFF : 0xFFE0DEE5, false);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            this.action.run();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
