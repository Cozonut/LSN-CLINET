package dev.lsn.client.module;

import dev.lsn.client.Theme;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayList;
import java.util.List;

/** Boxes honey blocks, dispensers and beacons; outlines item frames and armour stands. */
public final class TrapEsp {
    public static boolean enabled;
    public static int chunkRange = 4;
    private static final List<BlockPos> blocks = new ArrayList<>();
    private static int timer;

    private TrapEsp() {}

    public static boolean isMarked(Entity entity) {
        EntityType<?> type = entity.getType();
        return enabled && (type == EntityType.ITEM_FRAME || type == EntityType.GLOW_ITEM_FRAME
                || type == EntityType.ARMOR_STAND);
    }

    private static boolean isTrap(BlockState state) {
        return state.isOf(Blocks.HONEY_BLOCK) || state.isOf(Blocks.DISPENSER) || state.isOf(Blocks.BEACON);
    }

    public static void onTick(MinecraftClient mc) {
        if (!enabled || mc.world == null || mc.player == null) {
            blocks.clear();
            timer = 0;
            return;
        }
        if (timer-- <= 0) {
            timer = 19;   // rescan once a second
            scan(mc);
        }
        try (var scope = mc.newGizmoScope()) {
            DrawStyle style = DrawStyle.stroked(Theme.get(Theme.TRAP), 2.5f);
            for (BlockPos pos : blocks) GizmoDrawing.box(pos, style).ignoreOcclusion();
        }
    }

    private static void scan(MinecraftClient mc) {
        blocks.clear();
        var centre = mc.player.getChunkPos();
        for (int cx = centre.x - chunkRange; cx <= centre.x + chunkRange; cx++) {
            for (int cz = centre.z - chunkRange; cz <= centre.z + chunkRange; cz++) {
                WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) continue;
                ChunkSection[] sections = chunk.getSectionArray();
                for (int s = 0; s < sections.length; s++) {
                    // Skips whole 16x16x16 sections with none of these blocks
                    if (sections[s].isEmpty() || !sections[s].hasAny(TrapEsp::isTrap)) continue;
                    int baseY = ChunkSectionPos.getBlockCoord(chunk.sectionIndexToCoord(s));
                    for (int i = 0; i < 4096 && blocks.size() < 1000; i++) {
                        int x = i & 15, z = (i >> 4) & 15, y = i >> 8;
                        if (isTrap(sections[s].getBlockState(x, y, z))) {
                            blocks.add(new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z));
                        }
                    }
                }
            }
        }
    }
}
