package dev.nexus.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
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

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("nexus")
                    .executes(context -> openMenu()));
            dispatcher.register(ClientCommandManager.literal("nexusgui")
                    .executes(context -> openMenu()));
        });

        ClientModules.load(Minecraft.getInstance());
        HudLayoutEditor.register();
        NexusHud.register();
        NexusWorldRender.register();
        NexusVisualEffects.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientModules.tick(client);
            NexusVisualEffects.tick(client);
            BlockESPScanner.tick(client);
            while (openMenuKey.consumeClick()) {
                if (client.screen instanceof NexusScreen) client.setScreen(null);
                else if (client.screen == null) client.setScreen(new NexusScreen());
            }
        });
    }

    private static int openMenu() {
        Minecraft client = Minecraft.getInstance();
        if (client.screen instanceof NexusScreen) client.setScreen(null);
        else client.setScreen(new NexusScreen());
        return 1;
    }
}
