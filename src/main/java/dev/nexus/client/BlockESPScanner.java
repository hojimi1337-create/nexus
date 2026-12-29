package dev.nexus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight cached scan for ore and container targets.
 * The scan is rate-limited and only inspects already-loaded chunks.
 */
public final class BlockESPScanner {
    public record BlockTarget(BlockPos pos, int color) {}

    private static final int MAX_TARGETS = 320;
    private static final List<BlockTarget> EMPTY = List.of();

    private static List<BlockTarget> targets = EMPTY;
    private static ClientLevel lastLevel;
    private static BlockPos lastCenter;
    private static long lastScanTick = Long.MIN_VALUE;

    private BlockESPScanner() {}

    public static void tick(Minecraft client) {
        if (!ClientModules.isEnabled("BlockESP") || client.level == null || client.player == null) {
            clear();
            return;
        }

        BlockPos center = ClientModules.isEnabled("FreeCam")
                ? BlockPos.containing(ClientModules.getFreeCamX(),
                        ClientModules.getFreeCamY(), ClientModules.getFreeCamZ())
                : client.player.blockPosition();
        long gameTime = client.level.getGameTime();

        if (lastLevel == client.level && lastCenter != null
                && lastCenter.distSqr(center) < 16.0
                && gameTime - lastScanTick < 8L) {
            return;
        }

        scan(client.level, center, ClientModules.getBlockEspRadius());
        lastLevel = client.level;
        lastCenter = center.immutable();
        lastScanTick = gameTime;
    }

    public static List<BlockTarget> getTargets() {
        return targets;
    }

    private static void scan(ClientLevel level, BlockPos center, int radius) {
        int minY = Math.max(level.getMinY(), center.getY() - radius);
        int maxY = Math.min(level.getMaxY() - 1, center.getY() + radius);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        List<BlockTarget> found = new ArrayList<>();

        for (int x = center.getX() - radius; x <= center.getX() + radius
                && found.size() < MAX_TARGETS; x++) {
            for (int z = center.getZ() - radius; z <= center.getZ() + radius
                    && found.size() < MAX_TARGETS; z++) {
                pos.set(x, minY, z);
                if (!level.hasChunkAt(pos)) continue;

                for (int y = minY; y <= maxY && found.size() < MAX_TARGETS; y++) {
                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    int color = colorFor(state);
                    if (color != 0) found.add(new BlockTarget(pos.immutable(), color));
                }
            }
        }

        targets = List.copyOf(found);
    }

    private static int colorFor(BlockState state) {
        if (state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)) return 0xE66AD6FF;
        if (state.is(Blocks.EMERALD_ORE) || state.is(Blocks.DEEPSLATE_EMERALD_ORE)) return 0xE65FE39A;
        if (state.is(Blocks.GOLD_ORE) || state.is(Blocks.DEEPSLATE_GOLD_ORE)
                || state.is(Blocks.NETHER_GOLD_ORE)) return 0xE6FFD166;
        if (state.is(Blocks.IRON_ORE) || state.is(Blocks.DEEPSLATE_IRON_ORE)) return 0xE6D8DDE7;
        if (state.is(Blocks.COPPER_ORE) || state.is(Blocks.DEEPSLATE_COPPER_ORE)) return 0xE6E89A65;
        if (state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)) return 0xE6FF6969;
        if (state.is(Blocks.LAPIS_ORE) || state.is(Blocks.DEEPSLATE_LAPIS_ORE)) return 0xE679A8FF;
        if (state.is(Blocks.COAL_ORE) || state.is(Blocks.DEEPSLATE_COAL_ORE)) return 0xE6B8C0CC;
        if (state.is(Blocks.NETHER_QUARTZ_ORE)) return 0xE6F0D8C8;
        if (state.is(Blocks.ANCIENT_DEBRIS)) return 0xE6D49B75;

        if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)
                || state.is(Blocks.ENDER_CHEST)) return 0xE6FFB36B;
        if (state.is(Blocks.SPAWNER)) return 0xE6C39BFF;
        return 0;
    }

    private static void clear() {
        if (targets.isEmpty() && lastLevel == null) return;
        targets = EMPTY;
        lastLevel = null;
        lastCenter = null;
        lastScanTick = Long.MIN_VALUE;
    }
}
