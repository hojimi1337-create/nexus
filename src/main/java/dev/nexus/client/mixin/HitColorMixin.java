package dev.nexus.client.mixin;

import dev.nexus.client.ClientModules;
import dev.nexus.client.NexusVisualEffects;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class HitColorMixin {
    @Inject(method = "attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"))
    private void nexus$rememberHit(Player player, Entity target, CallbackInfo ci) {
        ClientModules.markHit(target);
        NexusVisualEffects.onHit(target);
    }
}
