package dev.nexus.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class NexusClient implements ClientModInitializer {
    public static final String MOD_ID = "nexusclient";
    private static KeyMapping openMenuKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main")
        );
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.nexusclient.open", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, category
        ));
        ClientModules.load(net.minecraft.client.Minecraft.getInstance());
        NexusHud.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientModules.tick(client);
            while (openMenuKey.consumeClick()) {
                if (client.screen instanceof NexusScreen) client.setScreen(null);
                else if (client.screen == null) client.setScreen(new NexusScreen());
            }
        });
    }
}
