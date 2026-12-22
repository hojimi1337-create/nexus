package dev.nexus.client.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
    @Accessor("accumulatedDX") double nexus$getAccumulatedDX();
    @Accessor("accumulatedDX") void nexus$setAccumulatedDX(double value);
    @Accessor("accumulatedDY") double nexus$getAccumulatedDY();
    @Accessor("accumulatedDY") void nexus$setAccumulatedDY(double value);
}
