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
            "Movement", "Player", "Render", "Keybinds", "Theme"
    };

    private static final String[][] MODULES = {
            {"AutoSprint", "FreeCam"},
            {"FreeLook", "TargetESP", "TargetHUD", "HitColor",
                    "HitBubble", "HitParticles", "JumpCircles", "KillEffect"},
            {"FullBright", "Zoom", "ChinaHat", "AspectRatio", "Crosshair",
                    "FPS", "Coordinates", "ArrayList", "BlockOverlay",
                    "BlockESP", "ItemPhysic", "WorldParticles", "NoRender", "FPSBoost", "HitBox", "CustomSky"},
            {},
            {}
    };

    private static final String[] BIND_MODULES = {
            "AutoSprint", "FreeLook", "FreeCam", "FullBright", "Zoom", "ChinaHat",
            "AspectRatio", "Crosshair", "FPS", "Coordinates", "ArrayList",
            "BlockOverlay", "BlockESP", "HitColor", "TabAnimation", "ChatAnimation", "HotbarAnimation",
            "HitBubble", "ItemPhysic", "JumpCircles", "HitParticles", "TargetESP",
            "WorldParticles", "KillEffect", "NoRender", "FPSBoost", "TargetHUD", "HitBox", "CustomSky"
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
    private final int[] listScrollOffsets = new int[COLUMNS.length];
    private int binderScrollOffset;
    private int themeScrollOffset;

    public NexusScreen() {
        super(Component.literal("NEXUS VISUAL"));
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
            int w = NexusUiFont.width(font, prompt) + 22;
            int x = (width - w) / 2;
            int y = Math.max(42, panelY - 38);
            g.fill(x, y, x + w, y + 25, 0xEE17181D);
            g.fill(x, y, x + 3, y + 25, ClientModules.getThemeEndColor());
            NexusUiFont.draw(g, font, prompt, x + 11, y + 9, 0xFFF2F0F6, false);
        }
        g.pose().popMatrix();
    }

    private void renderTopBar(GuiGraphics g) {
        int accent = ClientModules.getThemeEndColor();
        drawRoundedRect(g, 7, 7, 145, 27, 8, 0xE915161B);
        g.fill(7, 7, 10, 34, accent);
        NexusUiFont.draw(g, font, "◇", 17, 15, accent, false);
        NexusUiFont.draw(g, font, "NEXUS VISUAL", 34, 15, 0xFFF0EDF5, false);

        drawTopButton(g, 160, 7, 84, 27, "KEYBINDS", activeColumn == 3);
        drawTopButton(g, 251, 7, 103, 27,
                ClientModules.isEnabled("ArrayList") ? "ARRAYLIST ON" : "ARRAYLIST OFF",
                ClientModules.isEnabled("ArrayList"));

        String version = "FABRIC 1.21.11";
        NexusUiFont.draw(g, font, version, 365, 16, 0xFFB4B2BC, false);

        String close = "RIGHT SHIFT  ·  CLOSE";
        NexusUiFont.draw(g, font, close, width - NexusUiFont.width(font, close) - 12, 16,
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
        int contentTop = y + 46;
        int contentBottom = y + h - 10;
        int visibleHeight = contentBottom - contentTop;
        int totalHeight = modules.length * 34;
        int maxScroll = Math.max(0, (totalHeight - visibleHeight + 33) / 34);
        listScrollOffsets[index] = Math.max(0, Math.min(maxScroll, listScrollOffsets[index]));

        g.enableScissor(x + 4, contentTop, x + w - 4, contentBottom);
        for (int item = 0; item < modules.length; item++) {
            String module = modules[item];
            int rowY = contentTop + item * 34 - listScrollOffsets[index] * 34;
            if (rowY + 28 < contentTop || rowY > contentBottom) continue;
            float target = inside(mouseX, mouseY, x + 7, rowY, x + w - 7, rowY + 28)
                    ? 1.0F : 0.0F;
            float current = hoverProgress.getOrDefault(module, 0.0F);
            current += (target - current) * Math.min(1.0F, frameTime * 16.0F);
            hoverProgress.put(module, current);
            drawModuleRow(g, x + 7, rowY, w - 14, module, current);
        }
        g.disableScissor();

        if (maxScroll > 0) {
            int trackTop = contentTop + 2;
            int trackHeight = Math.max(20, visibleHeight - 4);
            int thumbHeight = Math.max(18, trackHeight * visibleHeight / Math.max(visibleHeight, totalHeight));
            int thumbY = trackTop + (trackHeight - thumbHeight) * listScrollOffsets[index] / maxScroll;
            drawRoundedRect(g, x + w - 5, trackTop, 2, trackHeight, 1, 0x553F4048);
            drawRoundedRect(g, x + w - 5, thumbY, 2, thumbHeight, 1, ClientModules.getThemeEndColor());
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
        NexusUiFont.draw(g, font, name, x + 8, y + 10,
                enabled ? 0xFFF5F2F9 : 0xFFB9B7C0, false);

        String bind = ClientModules.getBindName(module);
        if (!"NONE".equals(bind)) {
            int bindW = Math.min(42, NexusUiFont.width(font, bind) + 10);
            g.fill(x + w - bindW - 19, y + 6, x + w - 18, y + 22,
                    0xFF30313A);
            drawCentered(g, trimToWidth(bind, bindW - 5),
                    x + w - bindW - 19, y + 11, bindW, 0xFFC9C6D0);
        }

        NexusUiFont.draw(g, font, "›", x + w - 12, y + 9,
                enabled ? accent : 0xFF777680, false);
    }

    private void renderBindList(GuiGraphics g, int x, int y, int w, int h) {
        NexusUiFont.draw(g, font, "MODULE KEYBINDS", x + 10, y + 49, 0xFFAAA7B1, false);
        NexusUiFont.draw(g, font, "CLICK TO CHANGE", x + 10, y + 63, 0xFF6F6D77, false);

        int contentTop = y + 82;
        int contentBottom = y + h - 8;
        int visibleHeight = contentBottom - contentTop;
        int totalHeight = BIND_MODULES.length * 25;
        int maxScroll = Math.max(0, (totalHeight - visibleHeight + 24) / 25);
        binderScrollOffset = Math.max(0, Math.min(maxScroll, binderScrollOffset));

        g.enableScissor(x + 4, contentTop, x + w - 4, contentBottom);
        for (int i = 0; i < BIND_MODULES.length; i++) {
            String module = BIND_MODULES[i];
            int rowY = contentTop + i * 25 - binderScrollOffset * 25;
            if (rowY + 23 < contentTop || rowY > contentBottom) continue;
            boolean waiting = module.equals(bindingModule);
            drawRoundedRect(g, x + 7, rowY, w - 14, 23, 6, waiting ? 0xFF34303E : 0xD91B1C21);
            NexusUiFont.draw(g, font, trimToWidth(module, w - 78), x + 12, rowY + 7,
                    ClientModules.isEnabled(module) ? 0xFFF1EDF7 : 0xFFB4B1BB, false);
            String key = waiting ? "PRESS" : ClientModules.getBindName(module);
            int keyWidth = Math.max(32, Math.min(52, NexusUiFont.width(font, key) + 10));
            drawRoundedRect(g, x + w - keyWidth - 12, rowY + 3, keyWidth, 17, 5,
                    waiting ? ClientModules.getThemeEndColor() : 0xFF34353D);
            drawCentered(g, key, x + w - keyWidth - 12, rowY + 8, keyWidth, 0xFFF1EEF6);
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int trackTop=contentTop+2, trackHeight=visibleHeight-4;
            int thumbHeight=Math.max(18,trackHeight*visibleHeight/totalHeight);
            int thumbY=trackTop+(trackHeight-thumbHeight)*binderScrollOffset/maxScroll;
            drawRoundedRect(g,x+w-5,trackTop,2,trackHeight,1,0x553F4048);
            drawRoundedRect(g,x+w-5,thumbY,2,thumbHeight,1,ClientModules.getThemeEndColor());
        }
        if (bindingModule != null) {
            NexusUiFont.draw(g, font, "Waiting: " + bindingModule, x + 10, y + h - 22,
                    ClientModules.getThemeStartColor(), false);
        }
    }

    private void renderThemes(GuiGraphics g, int x, int y, int w, int h) {
        int selected = ClientModules.getThemeIndex();
        int contentTop=y+48, contentBottom=y+h-8;
        int visibleHeight=contentBottom-contentTop, totalHeight=THEMES.length*48;
        int maxScroll=Math.max(0,(totalHeight-visibleHeight+47)/48);
        themeScrollOffset=Math.max(0,Math.min(maxScroll,themeScrollOffset));
        g.enableScissor(x+4,contentTop,x+w-4,contentBottom);
        for(int i=0;i<THEMES.length;i++) {
            int rowY=contentTop+i*48-themeScrollOffset*48;
            if(rowY+42<contentTop||rowY>contentBottom) continue;
            boolean active=i==selected;
            drawRoundedRect(g,x+7,rowY,w-14,42,7,active?0xFF292830:0xD91B1C21);
            if(active) g.fill(x+7,rowY,x+9,rowY+42,ClientModules.getThemeEndColor());
            NexusUiFont.draw(g, font,THEMES[i],x+13,rowY+7,active?0xFFF2EFF7:0xFFB7B4BE,false);
            drawGradient(g,x+13,rowY+24,w-26,10,themeStart(i),themeEnd(i));
            if(active) NexusUiFont.draw(g, font,"✓",x+w-19,rowY+7,0xFFF6F2FA,false);
        }
        g.disableScissor();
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
        NexusUiFont.draw(g, font, selectedModule, left + 2, y + 83,
                0xFFF2EEF7, false);
        NexusUiFont.draw(g, font, moduleSubtitle(selectedModule), left + 2, y + 98,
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
        NexusUiFont.draw(g, font, "AUTO-SAVED", left + 3, y + 341, 0xFF77747F, false);
    }

    private void renderOption(GuiGraphics g, int x, int y, int right, String module) {
        switch (module) {
            case "FullBright" -> {
                NexusUiFont.draw(g, font, "Brightness", x + 8, y + 12, 0xFFE7E3EB, false);
                drawCentered(g, Integer.toString(ClientModules.getBrightness()),
                        right - 35, y + 12, 28, ClientModules.getThemeStartColor());
                drawSlider(g, x + 10, y + 61, right - 10, y + 66,
                        ClientModules.getBrightness() / 16.0);
                NexusUiFont.draw(g, font, "1", x + 9, y + 76, 0xFF77747F, false);
                drawRightText(g, "16", right - 12, y + 76, 0xFF77747F);
            }
            case "Zoom" -> {
                NexusUiFont.draw(g, font, "Zoom FOV", x + 8, y + 12, 0xFFE7E3EB, false);
                drawRightText(g, Integer.toString(ClientModules.getZoomFov()),
                        right - 9, y + 12, ClientModules.getThemeStartColor());
                drawSlider(g, x + 10, y + 61, right - 10, y + 66,
                        (ClientModules.getZoomFov() - 10) / 60.0);
                NexusUiFont.draw(g, font, "10", x + 9, y + 76, 0xFF77747F, false);
                drawRightText(g, "70", right - 12, y + 76, 0xFF77747F);
            }
            case "AutoSprint" -> {
                NexusUiFont.draw(g, font, "Sprint Mode", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.isOmniSprint() ? "OMNI" : "FORWARD",
                        ClientModules.isOmniSprint());
            }
            case "FPS", "Coordinates" -> {
                NexusUiFont.draw(g, font, "HUD Alignment", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.isHudRight(module) ? "RIGHT" : "LEFT",
                        ClientModules.isHudRight(module));
            }
            case "ArrayList" -> {
                NexusUiFont.draw(g, font, "Max visible modules", x + 8, y + 12, 0xFFE7E3EB, false);
                drawRightText(g, Integer.toString(ClientModules.getArrayListMaxEntries()),
                        right - 8, y + 12, ClientModules.getThemeStartColor());
                drawSlider(g, x + 10, y + 61, right - 10, y + 66,
                        (ClientModules.getArrayListMaxEntries() - 1) / 17.0);
                NexusUiFont.draw(g, font, "1", x + 9, y + 76, 0xFF77747F, false);
                drawRightText(g, "18", right - 12, y + 76, 0xFF77747F);
                NexusUiFont.draw(g, font, "LONGEST NAMES FIRST", x + 8, y + 96, 0xFF77747F, false);
            }
            case "ChinaHat" -> {
                NexusUiFont.draw(g, font, "Hat size", x + 8, y + 12, 0xFFE7E3EB, false);
                drawRightText(g, ClientModules.getChinaHatSize() + "%", right - 8, y + 12, ClientModules.getThemeStartColor());
                drawSlider(g, x + 10, y + 61, right - 10, y + 66,
                        (ClientModules.getChinaHatSize() - 60) / 100.0);
                NexusUiFont.draw(g, font, "60%", x + 9, y + 76, 0xFF77747F, false);
                drawRightText(g, "160%", right - 12, y + 76, 0xFF77747F);
            }
            case "AspectRatio" -> {
                NexusUiFont.draw(g, font, "Screen aspect ratio", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.getAspectRatioName() + "  ·  CLICK TO CYCLE", true);
            }
            case "Crosshair" -> {
                NexusUiFont.draw(g, font, "Crosshair style", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.getCrosshairStyleName() + "  ·  CLICK TO CYCLE", true);
            }
            case "FreeLook" -> {
                NexusUiFont.draw(g, font, "Look around without turning your player", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "CAMERA ROTATION ONLY", true);
            }
            case "FreeCam" -> {
                NexusUiFont.draw(g, font, "Separate camera · player stays still", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        "WASD · SPACE/SHIFT · SPRINT BOOST", true);
            }
            case "BlockESP" -> {
                NexusUiFont.draw(g, font, "Ore + container highlights through blocks", x + 8, y + 12, 0xFFE7E3EB, false);
                drawRightText(g, ClientModules.getBlockEspRadius() + " BLOCKS", right - 8,
                        y + 12, ClientModules.getThemeStartColor());
                drawSlider(g, x + 10, y + 61, right - 10, y + 66,
                        (ClientModules.getBlockEspRadius() - 8) / 24.0);
                NexusUiFont.draw(g, font, "8", x + 9, y + 76, 0xFF77747F, false);
                drawRightText(g, "32", right - 12, y + 76, 0xFF77747F);
            }
            case "BlockOverlay" -> {
                NexusUiFont.draw(g, font, "Target block fill opacity", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.getBlockOverlayOpacity() + "  ·  CLICK TO CYCLE", true);
            }
            case "HitColor" -> {
                NexusUiFont.draw(g, font, "Target flash on successful attack", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "THEME COLOR", true);
                drawGradient(g, x + 8, y + 83, right - x - 16, 10,
                        ClientModules.getThemeStartColor(), ClientModules.getThemeEndColor());
            }
            case "KillEffect" -> {
                NexusUiFont.draw(g, font, "Effect Style", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.getKillEffectStyleName() + "  ·  CLICK TO CYCLE", true);
            }
            case "TargetHUD" -> {
                NexusUiFont.draw(g, font, "Target under crosshair", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        "PLAYERS + MOBS · ARMOR · HP · HANDS", true);
            }
            case "HitBox" -> {
                NexusUiFont.draw(g, font, "Entity bounding boxes", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        "ENTITY WIREFRAMES · 64 BLOCKS", true);
            }
            case "CustomSky" -> {
                NexusUiFont.draw(g, font, "Custom sky preset", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.getCustomSkyStyleName() + "  ·  CLICK TO CYCLE", true);
            }
            case "FPSBoost" -> {
                String[] labels = {
                        "Render distance", "Simulation distance", "Entity distance", "Shadows / AO / VSync"
                };
                String[] values = {"UP TO 8", "5 CHUNKS", "50%", "OPTIMIZED"};
                for (int i = 0; i < labels.length; i++) {
                    int rowY = y + 7 + i * 27;
                    NexusUiFont.draw(g, font, labels[i], x + 8, rowY + 8, 0xFFE7E3EB, false);
                    drawPill(g, right - 78, rowY, 70, 24, values[i], true);
                }
            }
            case "NoRender" -> {
                String[] labels = {"Fire overlay", "Weather", "Particles"};
                for (int i = 0; i < labels.length; i++) {
                    int rowY = y + 10 + i * 34;
                    NexusUiFont.draw(g, font, labels[i], x + 8, rowY + 7, 0xFFE7E3EB, false);
                    drawPill(g, right - 58, rowY, 50, 25,
                            ClientModules.isNoRenderOptionEnabled(i) ? "ON" : "OFF",
                            ClientModules.isNoRenderOptionEnabled(i));
                }
            }
            case "TargetESP" -> {
                NexusUiFont.draw(g, font, "Target effect style", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25,
                        ClientModules.getTargetEspModeName() + "  ·  CLICK TO CYCLE", true);
            }
            case "HitBubble" -> {
                NexusUiFont.draw(g, font, "Animated bubbles at hit position", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "ON HIT", true);
            }
            case "HitParticles" -> {
                NexusUiFont.draw(g, font, "Particles on successful hits", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "THEME COLORS", true);
            }
            case "JumpCircles" -> {
                NexusUiFont.draw(g, font, "Expanding ring when you jump", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "TAKEOFF EFFECT", true);
            }
            case "WorldParticles" -> {
                NexusUiFont.draw(g, font, "Particle limit", x + 8, y + 12, 0xFFE7E3EB, false);
                drawRightText(g, Integer.toString(ClientModules.getParticleLimit()),
                        right - 8, y + 12, ClientModules.getThemeStartColor());
                drawSlider(g, x + 10, y + 61, right - 10, y + 66,
                        (ClientModules.getParticleLimit() - 80) / 720.0);
                NexusUiFont.draw(g, font, "80", x + 9, y + 76, 0xFF77747F, false);
                drawRightText(g, "800", right - 12, y + 76, 0xFF77747F);
            }
            case "ItemPhysic" -> {
                NexusUiFont.draw(g, font, "Dropped item visual rotation", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "CLIENT VISUAL", true);
            }
            case "TabAnimation", "ChatAnimation", "HotbarAnimation" -> {
                NexusUiFont.draw(g, font, "Smooth slide transition", x + 8, y + 13, 0xFFE7E3EB, false);
                drawPill(g, x + 8, y + 47, right - x - 16, 25, "SOFT SLIDE", true);
            }
            default -> NexusUiFont.draw(g, font, "No extra settings", x + 8, y + 13, 0xFF88858F, false);
        }
    }

    private void drawSettingsRow(GuiGraphics g, int x, int y, int right,
                                 String label, String value, boolean active) {
        drawRoundedRect(g, x, y, right - x, 35, 7, 0xD91B1C21);
        NexusUiFont.draw(g, font, label, x + 9, y + 13, 0xFFE6E2EA, false);
        int pillW = Math.max(42, Math.min(62, NexusUiFont.width(font, value) + 14));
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
        int textWidth = NexusUiFont.width(font, text);
        NexusUiFont.draw(g, font, text, x + Math.max(2, (w - textWidth) / 2), y, color, false);
    }

    private void drawRightText(GuiGraphics g, String text, int right, int y, int color) {
        NexusUiFont.draw(g, font, text, right - NexusUiFont.width(font, text), y, color, false);
    }

    private String trimToWidth(String text, int maxWidth) {
        if (NexusUiFont.width(font, text) <= maxWidth) return text;
        String suffix = "...";
        String result = text;
        while (!result.isEmpty() && NexusUiFont.width(font, result + suffix) > maxWidth) {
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
            case "HitBubble" -> "Animated bubbles at hit position";
            case "ItemPhysic" -> "Client-side dropped item orientation";
            case "JumpCircles" -> "Expanding rings under your feet";
            case "HitParticles" -> "Particles on successful hits";
            case "TargetESP" -> "Effect around entity under your crosshair";
            case "WorldParticles" -> "Ambient decorative world particles";
            case "KillEffect" -> "Visual effect when a player you hit dies";
            case "NoRender" -> "Hide selected visual overlays and effects";
            case "FPSBoost" -> "Optimize Minecraft rendering; keep NEXUS modules active";
            case "TargetHUD" -> "Show target player's armor, health and hand items";
            case "HitBox" -> "Draw clear 3D outlines around nearby entities";
            case "FreeCam" -> "Move the camera separately from your player";
            case "BlockESP" -> "Highlight ores and containers through blocks";
            case "CustomSky" -> "Animated client-side sky gradient and color presets";
            default -> "NEXUS VISUAL module";
        };
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        updateLayout();
        double mx = click.x();
        double my = click.y();

        // Top shortcuts.
        if (click.button() == 0 && my >= 7 && my <= 34) {
            if (mx >= 160 && mx <= 244) {
                activeColumn = 3;
                selectedModule = null;
                return true;
            }
            if (mx >= 251 && mx <= 354) {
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
                if ("NoRender".equals(selectedModule)) {
                    int option = Math.max(0, Math.min(2, (int)((my - (panelY + 211)) / 34.0)));
                    ClientModules.toggleNoRenderOption(option);
                    return true;
                }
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
                    case "ArrayList" -> {
                        double progress = clampDouble((mx - (left + 10.0)) / (right - left - 20.0), 0.0, 1.0);
                        ClientModules.setArrayListMaxEntries((int)Math.round(1.0 + progress * 17.0));
                    }
                    case "AspectRatio" -> ClientModules.cycleAspectRatio();
                    case "Crosshair" -> ClientModules.cycleCrosshairStyle();
                    case "BlockOverlay" -> ClientModules.cycleBlockOverlayOpacity();
                    case "BlockESP" -> {
                        double progress = clampDouble((mx - (left + 10.0)) / (right - left - 20.0), 0.0, 1.0);
                        ClientModules.setBlockEspRadius((int)Math.round(8.0 + progress * 24.0));
                    }
                    case "TargetESP" -> ClientModules.cycleTargetEspMode();
                    case "CustomSky" -> ClientModules.cycleCustomSkyStyle();
            case "KillEffect" -> ClientModules.cycleKillEffectStyle();
                    case "ChinaHat" -> {
                        double progress = clampDouble((mx - (left + 10.0)) / (right - left - 20.0), 0.0, 1.0);
                        ClientModules.setChinaHatSize((int)Math.round(60.0 + progress * 100.0));
                    }
                    case "WorldParticles" -> {
                        double progress = clampDouble((mx - (left + 10.0)) / (right - left - 20.0), 0.0, 1.0);
                        ClientModules.setParticleLimit((int)Math.round(80.0 + progress * 720.0));
                    }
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
                int contentTop = panelY + 48;
                for (int theme = 0; theme < THEMES.length; theme++) {
                    int rowY = contentTop + theme * 48 - themeScrollOffset * 48;
                    if (inside(mx, my, x + 7, rowY, x + columnWidth - 7, rowY + 42)) {
                        ClientModules.setThemeIndex(theme);
                        return true;
                    }
                }
                return true;
            }

            if (i == 3 && click.button() == 0) {
                int contentTop = panelY + 82;
                for (int bindIndex = 0; bindIndex < BIND_MODULES.length; bindIndex++) {
                    String module = BIND_MODULES[bindIndex];
                    int rowY = contentTop + bindIndex * 25 - binderScrollOffset * 25;
                    if (inside(mx, my, x + 7, rowY, x + columnWidth - 7, rowY + 23)) {
                        bindingModule = module;
                        return true;
                    }
                }
                return true;
            }

            if (i != 3 && i != 4) {
                String[] modules = MODULES[i];
                int contentTop = panelY + 46;
                for (int moduleIndex = 0; moduleIndex < modules.length; moduleIndex++) {
                    String module = modules[moduleIndex];
                    int rowY = contentTop + moduleIndex * 34 - listScrollOffsets[i] * 34;
                    if (inside(mx, my, x + 7, rowY, x + columnWidth - 7, rowY + 28)) {
                        if (click.button() == 1) {
                            selectedModule = module;
                            bindingModule = null;
                        } else if (click.button() == 0) {
                            ClientModules.toggle(module, Minecraft.getInstance());
                        }
                        return true;
                    }
                }
            }
            return true;
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        updateLayout();
        if (verticalAmount == 0.0) return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        for (int i = 0; i < COLUMNS.length; i++) {
            int x = columnX(i);
            if (!inside(mouseX, mouseY, x, panelY + 42, x + columnWidth, panelY + panelHeight - 6)) continue;
            int direction = verticalAmount < 0.0 ? 1 : -1;
            if (i == 3) {
                int visible = Math.max(1, (panelHeight - 98) / 25);
                int max = Math.max(0, BIND_MODULES.length - visible);
                binderScrollOffset = Math.max(0, Math.min(max, binderScrollOffset + direction));
            } else if (i == 4) {
                int visible = Math.max(1, (panelHeight - 64) / 48);
                int max = Math.max(0, THEMES.length - visible);
                themeScrollOffset = Math.max(0, Math.min(max, themeScrollOffset + direction));
            } else if (selectedModule == null || selectedColumn() != i) {
                int visible = Math.max(1, (panelHeight - 56) / 34);
                int max = Math.max(0, MODULES[i].length - visible);
                listScrollOffsets[i] = Math.max(0, Math.min(max, listScrollOffsets[i] + direction));
            }
            activeColumn = i;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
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
