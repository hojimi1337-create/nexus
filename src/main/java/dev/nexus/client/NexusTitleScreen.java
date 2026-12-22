package dev.nexus.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import ru.vidtu.ias.screen.AccountScreen;

public final class NexusTitleScreen extends Screen {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath(
            NexusClient.MOD_ID, "textures/gui/nexus_logo.png");

    public NexusTitleScreen() {
        super(Component.literal("NEXUS VISUAL"));
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(500, this.width - 40);
        int buttonHeight = 44;
        int gap = 10;
        int startY = Math.max(130, Math.round(this.height * 0.35F));
        if (startY + buttonHeight * 3 + gap * 2 > this.height - 110) {
            startY = Math.max(100, this.height / 2 - 75);
        }
        int x = (this.width - buttonWidth) / 2;

        this.addRenderableWidget(new NexusMenuButton(
                x, startY, buttonWidth, buttonHeight,
                Component.literal("◉   Одиночная игра"), false,
                () -> this.minecraft.setScreen(new SelectWorldScreen(this))));

        this.addRenderableWidget(new NexusMenuButton(
                x, startY + buttonHeight + gap, buttonWidth, buttonHeight,
                Component.literal("↔   Сетевая игра"), false,
                () -> {
                    Screen multiplayer = this.minecraft.options.skipMultiplayerWarning
                            ? new JoinMultiplayerScreen(this)
                            : new SafetyScreen(this);
                    this.minecraft.setScreen(multiplayer);
                }));

        this.addRenderableWidget(new NexusMenuButton(
                x, startY + (buttonHeight + gap) * 2, buttonWidth, buttonHeight,
                Component.literal("▣   Магазин"), true,
                () -> this.minecraft.setScreen(new StoreScreen(this))));

        int iconSize = 42;
        int iconGap = 10;
        int iconCount = 5;
        int iconStartX = (this.width - (iconCount * iconSize + (iconCount - 1) * iconGap)) / 2;
        int iconY = startY + (buttonHeight + gap) * 3 + 48;

        this.addRenderableWidget(new NexusMenuButton(iconStartX, iconY, iconSize, 40,
                Component.literal("⚙"), false,
                () -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options))));

        this.addRenderableWidget(new NexusMenuButton(iconStartX + (iconSize + iconGap), iconY,
                iconSize, 40, Component.literal("文"), false,
                () -> this.minecraft.setScreen(new LanguageSelectScreen(
                        this, this.minecraft.options, this.minecraft.getLanguageManager()))));

        this.addRenderableWidget(new NexusMenuButton(iconStartX + (iconSize + iconGap) * 2, iconY,
                iconSize, 40, Component.literal("≡"), false,
                () -> this.minecraft.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options))));

        this.addRenderableWidget(new NexusLogoMenuButton(
                iconStartX + (iconSize + iconGap) * 3, iconY, iconSize, 40,
                () -> this.minecraft.setScreen(new AccountScreen(this))));

        this.addRenderableWidget(new NexusMenuButton(iconStartX + (iconSize + iconGap) * 4, iconY,
                iconSize, 40, Component.literal("↪"), false,
                () -> this.minecraft.stop()));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.renderPanorama(graphics, delta);
        this.renderBlurredBackground(graphics);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // Deep graphite tint over the vanilla blurred panorama, close to the reference.
        graphics.fill(0, 0, this.width, this.height, 0xA7080A12);

        int logoSize = 38;
        String brand = "NEXUS VISUAL";
        String subtitle = "VISUAL CLIENT  ·  1.21.11";
        int brandWidth = this.font.width(brand);
        int totalWidth = logoSize + 13 + brandWidth;
        int logoX = (this.width - totalWidth) / 2;
        int logoY = Math.max(42, Math.round(this.height * 0.235F));

        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO,
                logoX, logoY, 0.0F, 0.0F, logoSize, logoSize, 128, 128);
        graphics.drawString(this.font, brand, logoX + logoSize + 13,
                logoY + 7, 0xFFF7F5FB, false);
        graphics.drawString(this.font, subtitle, logoX + logoSize + 13,
                logoY + 23, 0xFF85818F, false);

        super.render(graphics, mouseX, mouseY, delta);

        graphics.drawString(this.font, "NEXUS VISUAL  ·  FABRIC 1.21.11",
                16, this.height - 22, 0xFF777582, false);
        graphics.drawString(this.font, "CLIENT BUILD 0.1.0",
                this.width - this.font.width("CLIENT BUILD 0.1.0") - 16,
                this.height - 22, 0xFF777582, false);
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
            int inset = (int)Math.ceil(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
            graphics.fill(x + inset, y + height - 1 - row,
                    x + width - inset, y + height - row, color);
        }
    }

    private static final class NexusMenuButton extends AbstractButton {
        private final Runnable action;
        private final boolean featured;

        private NexusMenuButton(int x, int y, int width, int height,
                                Component label, boolean featured, Runnable action) {
            super(x, y, width, height, label);
            this.featured = featured;
            this.action = action;
        }

        @Override
        protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            boolean hover = this.isHovered || this.isFocused();
            int background = this.featured
                    ? (hover ? 0xFF49338E : 0xFF30215F)
                    : (hover ? 0xD9282934 : 0xB91A1B24);
            drawRounded(graphics, this.getX(), this.getY(), this.getWidth(),
                    this.getHeight(), 8, background);

            if (this.featured) {
                graphics.fill(this.getX() + 10, this.getY() + 7,
                        this.getX() + 12, this.getY() + this.getHeight() - 7,
                        0xFF9B78FF);
            } else if (hover) {
                graphics.fill(this.getX() + 10, this.getY() + 8,
                        this.getX() + 12, this.getY() + this.getHeight() - 8,
                        0xFF8060D8);
            }

            String label = this.getMessage().getString();
            int labelWidth = Minecraft.getInstance().font.width(label);
            graphics.drawString(Minecraft.getInstance().font, label,
                    this.getX() + (this.getWidth() - labelWidth) / 2,
                    this.getY() + (this.getHeight() - 8) / 2,
                    this.featured ? 0xFFE5D9FF : (hover ? 0xFFF5F2FB : 0xFF9D9AA7),
                    false);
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

    private static final class NexusLogoMenuButton extends AbstractButton {
        private final Runnable action;

        private NexusLogoMenuButton(int x, int y, int width, int height, Runnable action) {
            super(x, y, width, height, Component.literal("Аккаунты"));
            this.action = action;
        }

        @Override
        protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            boolean hover = this.isHovered || this.isFocused();
            drawRounded(graphics, this.getX(), this.getY(), this.getWidth(),
                    this.getHeight(), 8, hover ? 0xFF302A43 : 0xB91A1B24);

            if (hover) {
                graphics.fill(this.getX() + 8, this.getY() + 8,
                        this.getX() + 10, this.getY() + this.getHeight() - 8,
                        0xFF9B78FF);
            }

            int logoSize = 25;
            int logoX = this.getX() + (this.getWidth() - logoSize) / 2;
            int logoY = this.getY() + (this.getHeight() - logoSize) / 2;
            graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO,
                    logoX, logoY, 0.0F, 0.0F, logoSize, logoSize, 128, 128);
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

    private static final class StoreScreen extends Screen {
        private final Screen parent;

        private StoreScreen(Screen parent) {
            super(Component.literal("NEXUS VISUAL STORE"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            int width = Math.min(300, this.width - 32);
            this.addRenderableWidget(new NexusMenuButton(
                    (this.width - width) / 2, this.height / 2 + 46,
                    width, 42, Component.literal("НАЗАД"), false,
                    () -> this.minecraft.setScreen(this.parent)));
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            this.renderPanorama(graphics, delta);
            this.renderBlurredBackground(graphics);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            graphics.fill(0, 0, this.width, this.height, 0xAD080A12);
            String title = "МАГАЗИН NEXUS VISUAL";
            String info = "Магазин будет доступен в одном из следующих обновлений.";
            graphics.drawString(this.font, title,
                    (this.width - this.font.width(title)) / 2,
                    this.height / 2 - 25, 0xFFF4F0FA, false);
            graphics.drawString(this.font, info,
                    (this.width - this.font.width(info)) / 2,
                    this.height / 2 + 3, 0xFF96929F, false);
            super.render(graphics, mouseX, mouseY, delta);
        }

        @Override public boolean isPauseScreen() { return false; }
        @Override public boolean shouldCloseOnEsc() { return false; }
    }
}
