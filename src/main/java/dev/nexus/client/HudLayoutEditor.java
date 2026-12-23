package dev.nexus.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;

import java.util.List;
import java.util.Locale;

public final class HudLayoutEditor {
    private static final float HAND_DRAG_PIXELS = 96.0F;
    private static final int HAND_TEXTURE_SIZE = 64;
    private static String draggingHud;
    private static HumanoidArm draggingHand;
    private static double clickMouseX, clickMouseY;
    private static int originX, originY;
    private static float originHandX, originHandY;

    private record HandHandle(HumanoidArm arm, int x, int y, int width, int height,
                              int armWidth, int unit, float depthScale) {}

    private HudLayoutEditor() {}

    public static void register() {
        ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof ChatScreen) && !(screen instanceof InventoryScreen)) return;

            // Prefer Fabric's per-screen callbacks over mixins on core screen interfaces.
            ScreenMouseEvents.allowMouseClick(screen).register((target, event) ->
                    !mouseClicked(event.x(), event.y(), event.button()));
            ScreenMouseEvents.allowMouseDrag(screen).register((target, event, deltaX, deltaY) ->
                    !mouseDragged(event.x(), event.y(), event.button()));
            ScreenMouseEvents.allowMouseRelease(screen).register((target, event) ->
                    !mouseReleased(event.button()));
            ScreenMouseEvents.allowMouseScroll(screen).register((target, mouseX, mouseY, horizontal, vertical) ->
                    !mouseScrolled(mouseX, mouseY, vertical));
            ScreenEvents.afterRender(screen).register((target, graphics, mouseX, mouseY, tickDelta) ->
                    render(graphics, client));
        });
    }

    public static boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return false;
        HandHandle handHandle = findHandHandle(mouseX, mouseY);
        if (handHandle != null) {
            draggingHand = handHandle.arm();
            clickMouseX = mouseX;
            clickMouseY = mouseY;
            originHandX = ClientModules.getHandOffsetX(draggingHand);
            originHandY = ClientModules.getHandOffsetY(draggingHand);
            return true;
        }
        List<NexusHud.HudElementBounds> bounds = NexusHud.getEditorBounds(client, true);
        for (int i = bounds.size() - 1; i >= 0; i--) {
            NexusHud.HudElementBounds box = bounds.get(i);
            if (inside(mouseX, mouseY, box.x(), box.y(), box.x()+box.width(), box.y()+box.height())) {
                draggingHud = box.id();
                clickMouseX = mouseX;
                clickMouseY = mouseY;
                originX = box.x();
                originY = box.y();
                return true;
            }
        }
        return false;
    }

    public static boolean mouseDragged(double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        Minecraft client = Minecraft.getInstance();
        if (draggingHand != null) {
            float x = originHandX
                    + (float)(mouseX - clickMouseX) / HAND_DRAG_PIXELS * 0.8F;
            float y = originHandY
                    - (float)(mouseY - clickMouseY) / (HAND_DRAG_PIXELS * 0.75F) * 0.8F;
            ClientModules.setHandOffsets(
                    draggingHand,
                    clamp(x, -0.8F, 0.8F),
                    clamp(y, -0.8F, 0.8F),
                    ClientModules.getHandOffsetZ(draggingHand)
            );
            return true;
        }
        if (draggingHud != null) {
            for (NexusHud.HudElementBounds box : NexusHud.getEditorBounds(client, true)) {
                if (!box.id().equals(draggingHud)) continue;
                int maxX = Math.max(0, client.getWindow().getGuiScaledWidth() - box.width());
                int maxY = Math.max(0, client.getWindow().getGuiScaledHeight() - box.height());
                int x = clamp(originX + (int)Math.round(mouseX-clickMouseX), 0, maxX);
                int y = clamp(originY + (int)Math.round(mouseY-clickMouseY), 0, maxY);
                ClientModules.setHudPosition(draggingHud, x, y, maxX, maxY);
                return true;
            }
            return true;
        }
        return false;
    }

    public static boolean mouseReleased(int button) {
        if (button != 0 || (draggingHand == null && draggingHud == null)) return false;
        draggingHand = null;
        draggingHud = null;
        ClientModules.saveLayout();
        return true;
    }

    public static boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (scrollY == 0.0) return false;
        Minecraft client = Minecraft.getInstance();
        List<NexusHud.HudElementBounds> bounds = NexusHud.getEditorBounds(client, true);
        for (int i = bounds.size() - 1; i >= 0; i--) {
            NexusHud.HudElementBounds box = bounds.get(i);
            if (inside(mouseX, mouseY, box.x(), box.y(),
                    box.x() + box.width(), box.y() + box.height())) {
                ClientModules.adjustHudScale(box.id(), scrollY);
                return true;
            }
        }
        HandHandle handHandle = findHandHandle(mouseX, mouseY);
        if (handHandle == null) return false;
        ClientModules.adjustHandDepth(handHandle.arm(), scrollY);
        return true;
    }

    public static void render(GuiGraphics graphics, Minecraft client) {
        if (client.player == null) return;
        for (NexusHud.HudElementBounds box : NexusHud.getEditorBounds(client, true)) {
            int color = draggingHud != null && draggingHud.equals(box.id()) ? 0xFFFFE58A : ClientModules.getThemeEndColor();
            int x=box.x(), y=box.y(), w=box.width(), h=box.height();
            graphics.fill(x-2,y-2,x+w+2,y,color);
            graphics.fill(x-2,y+h,x+w+2,y+h+2,color);
            graphics.fill(x-2,y,x,y+h,color);
            graphics.fill(x+w,y,x+w+2,y+h,color);
            String tag = box.enabled() ? box.id() : box.id()+" · PREVIEW";
            graphics.fill(x-2,y-14,x-2+client.font.width(tag)+10,y-2,0xE5101119);
            graphics.drawString(client.font,tag,x+3,y-12,0xFFF0EDF7,false);
        }
        renderHandPreviews(graphics, client);
        String hint="HUD EDITOR  ·  DRAG THE ARMS  ·  WHEEL UP = FARTHER  ·  WHEEL DOWN = CLOSER";
        int tw=client.font.width(hint), sw=client.getWindow().getGuiScaledWidth();
        graphics.fill((sw-tw)/2-8,8,(sw+tw)/2+8,25,0xD9101119);
        graphics.drawString(client.font,hint,(sw-tw)/2,13,0xFFEAE7F2,false);
    }

    private static List<HandHandle> getHandHandles(Minecraft client) {
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        boolean slim = client.player.getSkin().model() == PlayerModelType.SLIM;
        int armPixels = slim ? 3 : 4;
        float leftDepthScale = handDepthScale(ClientModules.getHandOffsetZ(HumanoidArm.LEFT));
        float rightDepthScale = handDepthScale(ClientModules.getHandOffsetZ(HumanoidArm.RIGHT));
        int leftUnit = Math.max(2, Math.round(6.0F * leftDepthScale));
        int rightUnit = Math.max(2, Math.round(6.0F * rightDepthScale));
        int leftWidth = (armPixels + 2) * leftUnit;
        int rightWidth = (armPixels + 2) * rightUnit;
        int leftHeight = 13 * leftUnit;
        int rightHeight = 13 * rightUnit;
        int baseY = screenHeight - 116;

        int leftX = screenWidth / 2 - 42 - leftWidth
                + Math.round(ClientModules.getHandOffsetX(HumanoidArm.LEFT) * HAND_DRAG_PIXELS);
        int leftY = baseY - Math.round(
                ClientModules.getHandOffsetY(HumanoidArm.LEFT) * HAND_DRAG_PIXELS * 0.9F);
        int rightX = screenWidth / 2 + 42
                + Math.round(ClientModules.getHandOffsetX(HumanoidArm.RIGHT) * HAND_DRAG_PIXELS);
        int rightY = baseY - Math.round(
                ClientModules.getHandOffsetY(HumanoidArm.RIGHT) * HAND_DRAG_PIXELS * 0.9F);

        leftX = clamp(leftX, 4, Math.max(4, screenWidth - leftWidth - 4));
        rightX = clamp(rightX, 4, Math.max(4, screenWidth - rightWidth - 4));
        leftY = clamp(leftY, 28, Math.max(28, screenHeight - leftHeight - 4));
        rightY = clamp(rightY, 28, Math.max(28, screenHeight - rightHeight - 4));

        return List.of(
                new HandHandle(HumanoidArm.LEFT, leftX, leftY, leftWidth, leftHeight,
                        armPixels, leftUnit, leftDepthScale),
                new HandHandle(HumanoidArm.RIGHT, rightX, rightY, rightWidth, rightHeight,
                        armPixels, rightUnit, rightDepthScale)
        );
    }

    private static float handDepthScale(float z) {
        // Match the visible perspective: a hand pushed farther into the world appears smaller.
        if (z < 0.0F) return clamp(1.0F / (1.0F + -z * 0.24F), 0.52F, 1.0F);
        return clamp(1.0F + z * 0.12F, 1.0F, 1.12F);
    }

    private static HandHandle findHandHandle(double mouseX, double mouseY) {
        Minecraft client = Minecraft.getInstance();
        List<HandHandle> handles = getHandHandles(client);
        for (int i = handles.size() - 1; i >= 0; i--) {
            HandHandle handle = handles.get(i);
            if (inside(mouseX, mouseY, handle.x(), handle.y(),
                    handle.x() + handle.width(), handle.y() + handle.height())) {
                return handle;
            }
        }
        return null;
    }

    private static void renderHandPreviews(GuiGraphics graphics, Minecraft client) {
        Identifier skinTexture = client.player.getSkin().body().texturePath();
        for (HandHandle handle : getHandHandles(client)) {
            drawTexturedArm(graphics, skinTexture, handle);
            int outline = draggingHand == handle.arm()
                    ? 0xFFFFE58A : ClientModules.getThemeEndColor();
            int x = handle.x(), y = handle.y();
            graphics.fill(x - 2, y - 2, x + handle.width() + 2, y, outline);
            graphics.fill(x - 2, y + handle.height(), x + handle.width() + 2,
                    y + handle.height() + 2, outline);
            graphics.fill(x - 2, y, x, y + handle.height(), outline);
            graphics.fill(x + handle.width(), y, x + handle.width() + 2,
                    y + handle.height(), outline);
        }
    }

    private static void drawTexturedArm(GuiGraphics graphics, Identifier skin,
                                        HandHandle handle) {
        boolean left = handle.arm() == HumanoidArm.LEFT;
        int baseU = left ? 36 : 44;
        int baseV = left ? 52 : 20;
        int topU = left ? 36 : 44;
        int topV = left ? 48 : 16;
        int sideLeftU = left ? 32 : 40;
        int sideRightU = left ? 40 : 48;
        int sleeveU = left ? 52 : 44;
        int sleeveSideLeftU = left ? 48 : 40;
        int sleeveSideRightU = left ? 56 : 48;
        int sleeveV = left ? 52 : 36;
        int sleeveTopU = left ? 52 : 44;
        int sleeveTopV = left ? 48 : 32;

        int unit = handle.unit();
        int sideWidth = unit;
        int frontWidth = handle.armWidth() * unit;
        int x = handle.x();
        int y = handle.y();

        // Three visible faces give the skin-textured arm a simple 3D block shape.
        blitSkin(graphics, skin, x, y + unit, sideLeftU, baseV, 1, 12,
                sideWidth, 12 * unit);
        blitSkin(graphics, skin, x + sideWidth, y + unit, baseU, baseV,
                handle.armWidth(), 12, frontWidth, 12 * unit);
        blitSkin(graphics, skin, x + sideWidth + frontWidth, y + unit,
                sideRightU, baseV, 1, 12, sideWidth, 12 * unit);
        blitSkin(graphics, skin, x + sideWidth, y, topU, topV,
                handle.armWidth(), 1, frontWidth, unit);

        // Sleeve overlay is part of the player's own skin and remains transparent where unused.
        blitSkin(graphics, skin, x, y + unit, sleeveSideLeftU, sleeveV, 1, 12,
                sideWidth, 12 * unit);
        blitSkin(graphics, skin, x + sideWidth, y + unit, sleeveU, sleeveV,
                handle.armWidth(), 12, frontWidth, 12 * unit);
        blitSkin(graphics, skin, x + sideWidth + frontWidth, y + unit,
                sleeveSideRightU, sleeveV, 1, 12, sideWidth, 12 * unit);
        blitSkin(graphics, skin, x + sideWidth, y, sleeveTopU, sleeveTopV,
                handle.armWidth(), 1, frontWidth, unit);
    }

    private static void blitSkin(GuiGraphics graphics, Identifier skin,
                                 int x, int y, int u, int v,
                                 int sourceWidth, int sourceHeight,
                                 int drawWidth, int drawHeight) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, skin,
                x, y, u, v, drawWidth, drawHeight,
                sourceWidth, sourceHeight,
                HAND_TEXTURE_SIZE, HAND_TEXTURE_SIZE);
    }

    private static boolean inside(double x,double y,int l,int t,int r,int b){return x>=l&&x<=r&&y>=t&&y<=b;}
    private static int clamp(int v,int min,int max){return Math.max(min,Math.min(max,v));}
    private static float clamp(float v,float min,float max){return Math.max(min,Math.min(max,v));}
}
