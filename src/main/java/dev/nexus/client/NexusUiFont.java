package dev.nexus.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/**
 * Scoped NEXUS UI typography. The game's default font remains untouched;
 * only components passed through this helper use the pixel font.
 */
public final class NexusUiFont {
    private static final Identifier FONT_ID =
            Identifier.fromNamespaceAndPath(NexusClient.MOD_ID, "pixel");
    private static final FontDescription FONT_DESCRIPTION =
            new FontDescription.Resource(FONT_ID);

    private NexusUiFont() {}

    public static Component component(String text) {
        return Component.literal(text).withStyle(style -> style.withFont(FONT_DESCRIPTION));
    }

    public static int width(Font font, String text) {
        return font.width(component(text));
    }

    public static void draw(GuiGraphics graphics, Font font, String text,
                            int x, int y, int color, boolean shadow) {
        graphics.drawString(font, component(text), x, y, color, shadow);
    }
}
