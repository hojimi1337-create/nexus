package dev.nexus.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import java.util.List;
import java.util.Locale;

public final class HudLayoutEditor {
    private static final int PAD_WIDTH = 52, PAD_HEIGHT = 52, PANEL_WIDTH = 174, PANEL_HEIGHT = 92;
    private static String draggingHud;
    private static boolean draggingHandPad;
    private static double clickMouseX, clickMouseY;
    private static int originX, originY;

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
        if (insideHandPad(mouseX, mouseY)) {
            draggingHandPad = true;
            updateHandFromPad(mouseX, mouseY);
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
        if (draggingHandPad) {
            updateHandFromPad(mouseX, mouseY);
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
        if (button != 0 || (!draggingHandPad && draggingHud == null)) return false;
        draggingHandPad = false;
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
        if (!insideHandPad(mouseX, mouseY)) return false;
        float step = 0.035F * Math.max(1.0F, (float)Math.abs(scrollY));
        float z = ClientModules.getHandOffsetZ() + (scrollY > 0.0 ? step : -step);
        ClientModules.setHandOffsets(ClientModules.getHandOffsetX(), ClientModules.getHandOffsetY(), z);
        ClientModules.saveLayout();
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
        renderHandPad(graphics,client,ClientModules.getThemeEndColor());
        String hint="HUD EDITOR  ·  LMB DRAG  ·  WHEEL OVER HUD = SIZE  ·  HAND PAD = DEPTH";
        int tw=client.font.width(hint), sw=client.getWindow().getGuiScaledWidth();
        graphics.fill((sw-tw)/2-8,8,(sw+tw)/2+8,25,0xD9101119);
        graphics.drawString(client.font,hint,(sw-tw)/2,13,0xFFEAE7F2,false);
    }

    private static void renderHandPad(GuiGraphics g,Minecraft client,int accent) {
        int sw=client.getWindow().getGuiScaledWidth(), sh=client.getWindow().getGuiScaledHeight();
        int x=Math.max(8,sw-PANEL_WIDTH-12), y=Math.max(34,sh-PANEL_HEIGHT-30);
        g.fill(x,y,x+PANEL_WIDTH,y+PANEL_HEIGHT,0xE710111A);
        g.fill(x,y,x+PANEL_WIDTH,y+2,accent);
        g.drawString(client.font,"HAND POSITION",x+8,y+7,0xFFF0EDF7,false);
        g.drawString(client.font,"DRAG PAD  ·  WHEEL = DEPTH",x+8,y+19,0xFFAAA6B4,false);
        int px=x+8, py=y+34, cx=px+PAD_WIDTH/2, cy=py+PAD_HEIGHT/2;
        g.fill(px,py,px+PAD_WIDTH,py+PAD_HEIGHT,0xFF242631);
        g.fill(cx,py+4,cx+1,py+PAD_HEIGHT-4,0xFF555563);
        g.fill(px+4,cy,px+PAD_WIDTH-4,cy+1,0xFF555563);
        float nx=ClientModules.getHandOffsetX()/0.8F, ny=-ClientModules.getHandOffsetY()/0.8F;
        int kx=cx+Math.round(nx*(PAD_WIDTH/2-7)), ky=cy+Math.round(ny*(PAD_HEIGHT/2-7));
        g.fill(kx-4,ky-4,kx+5,ky+5,0xFFF2EDF8);
        g.fill(kx-2,ky-2,kx+3,ky+3,accent);
        g.drawString(client.font,String.format(Locale.ROOT,"X %.2f",ClientModules.getHandOffsetX()),x+70,y+39,0xFFE5E1EC,false);
        g.drawString(client.font,String.format(Locale.ROOT,"Y %.2f",ClientModules.getHandOffsetY()),x+70,y+51,0xFFE5E1EC,false);
        g.drawString(client.font,String.format(Locale.ROOT,"Z %.2f",ClientModules.getHandOffsetZ()),x+70,y+63,0xFFE5E1EC,false);
        g.drawString(client.font,"SCROLL TO MOVE",x+70,y+77,0xFF918D9B,false);
    }

    private static boolean insideHandPad(double mx,double my) {
        Minecraft c=Minecraft.getInstance();
        int x=Math.max(8,c.getWindow().getGuiScaledWidth()-PANEL_WIDTH-12)+8;
        int y=Math.max(34,c.getWindow().getGuiScaledHeight()-PANEL_HEIGHT-30)+34;
        return inside(mx,my,x,y,x+PAD_WIDTH,y+PAD_HEIGHT);
    }
    private static void updateHandFromPad(double mx,double my) {
        Minecraft c=Minecraft.getInstance();
        int x=Math.max(8,c.getWindow().getGuiScaledWidth()-PANEL_WIDTH-12)+8;
        int y=Math.max(34,c.getWindow().getGuiScaledHeight()-PANEL_HEIGHT-30)+34;
        float nx=(float)((mx-(x+PAD_WIDTH/2.0))/(PAD_WIDTH/2.0-7.0));
        float ny=(float)((my-(y+PAD_HEIGHT/2.0))/(PAD_HEIGHT/2.0-7.0));
        ClientModules.setHandOffsets(clamp(nx,-1,1)*0.8F,-clamp(ny,-1,1)*0.8F,ClientModules.getHandOffsetZ());
    }
    private static boolean inside(double x,double y,int l,int t,int r,int b){return x>=l&&x<=r&&y>=t&&y<=b;}
    private static int clamp(int v,int min,int max){return Math.max(min,Math.min(max,v));}
    private static float clamp(float v,float min,float max){return Math.max(min,Math.min(max,v));}
}
