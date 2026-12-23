package dev.nexus.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.HumanoidArm;

import java.util.List;
import java.util.Locale;

public final class HudLayoutEditor {
    private static final float HAND_DRAG_PIXELS = 96.0F;
    private static String draggingHud;
    private static HumanoidArm draggingHand;
    private static double clickMouseX, clickMouseY;
    private static int originX, originY;
    private static float originHandX, originHandY;

    private record HandHandle(HumanoidArm arm, int x, int y, int width, int height) {}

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
                    + (float)(mouseY - clickMouseY) / (HAND_DRAG_PIXELS * 0.75F) * 0.8F;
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
        renderHandHandles(graphics, client);
        String hint="HUD EDITOR  ·  LMB DRAG  ·  WHEEL OVER HUD = SIZE  ·  WHEEL OVER HAND = DEPTH";
        int tw=client.font.width(hint), sw=client.getWindow().getGuiScaledWidth();
        graphics.fill((sw-tw)/2-8,8,(sw+tw)/2+8,25,0xD9101119);
        graphics.drawString(client.font,hint,(sw-tw)/2,13,0xFFEAE7F2,false);
    }

    private static List<HandHandle> getHandHandles(Minecraft client) {
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        int width = 96;
        int height = 30;
        int leftBaseX = screenWidth / 2 - 112;
        int rightBaseX = screenWidth / 2 + 16;
        int baseY = screenHeight - 58;

        int leftX = leftBaseX + Math.round(
                ClientModules.getHandOffsetX(HumanoidArm.LEFT) * HAND_DRAG_PIXELS);
        int leftY = baseY + Math.round(
                ClientModules.getHandOffsetY(HumanoidArm.LEFT) * HAND_DRAG_PIXELS * 0.75F);
        int rightX = rightBaseX + Math.round(
                ClientModules.getHandOffsetX(HumanoidArm.RIGHT) * HAND_DRAG_PIXELS);
        int rightY = baseY + Math.round(
                ClientModules.getHandOffsetY(HumanoidArm.RIGHT) * HAND_DRAG_PIXELS * 0.75F);

        leftX = clamp(leftX, 4, Math.max(4, screenWidth - width - 4));
        rightX = clamp(rightX, 4, Math.max(4, screenWidth - width - 4));
        leftY = clamp(leftY, 28, Math.max(28, screenHeight - height - 4));
        rightY = clamp(rightY, 28, Math.max(28, screenHeight - height - 4));

        return List.of(
                new HandHandle(HumanoidArm.LEFT, leftX, leftY, width, height),
                new HandHandle(HumanoidArm.RIGHT, rightX, rightY, width, height)
        );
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

    private static void renderHandHandles(GuiGraphics graphics, Minecraft client) {
        for (HandHandle handle : getHandHandles(client)) {
            boolean selected = draggingHand == handle.arm();
            int accent = selected ? 0xFFFFE58A : ClientModules.getThemeEndColor();
            int x = handle.x(), y = handle.y();
            graphics.fill(x, y, x + handle.width(), y + handle.height(), 0xE710111A);
            graphics.fill(x, y, x + handle.width(), y + 2, accent);
            graphics.fill(x, y + handle.height() - 2, x + handle.width(), y + handle.height(), accent);
            graphics.fill(x, y, x + 2, y + handle.height(), accent);
            graphics.fill(x + handle.width() - 2, y, x + handle.width(), y + handle.height(), accent);
            String label = handle.arm() == HumanoidArm.LEFT ? "LEFT HAND" : "RIGHT HAND";
            graphics.drawString(client.font, label, x + 6, y + 6, 0xFFF0EDF7, false);
            String depth = String.format(Locale.ROOT, "Z %.2f",
                    ClientModules.getHandOffsetZ(handle.arm()));
            graphics.drawString(client.font, depth, x + 6, y + 17, 0xFFAAA6B4, false);
        }
    }

    private static boolean inside(double x,double y,int l,int t,int r,int b){return x>=l&&x<=r&&y>=t&&y<=b;}
    private static int clamp(int v,int min,int max){return Math.max(min,Math.min(max,v));}
    private static float clamp(float v,float min,float max){return Math.max(min,Math.min(max,v));}
}
