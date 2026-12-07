package com.blockreplace;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

import java.util.ArrayList;
import java.util.List;

/** Replaces every non-air block in a chunk, a few layers per tick so the game doesn't lag. */
final class ChunkReplacer {
    private static final int LAYERS_PER_TICK = 12;
    /** Bedrock etc. stays so you can't fall into the void. Set false to replace literally everything. */
    private static final boolean KEEP_UNBREAKABLE = true;

    private static final class Job {
        final ServerWorld world; final ChunkPos cp; final BlockState target; int y;
        Job(ServerWorld w, ChunkPos c, BlockState t) { world = w; cp = c; target = t; y = w.getBottomY(); }
    }
    private static final List<Job> JOBS = new ArrayList<>();

    static void start(ServerWorld w, ChunkPos cp, BlockState s) { JOBS.add(new Job(w, cp, s)); }
    static void clear() { JOBS.clear(); }

    static void tick() {
        if (JOBS.isEmpty()) return;
        Job j = JOBS.get(0);
        ServerWorld w = j.world;
        int top = w.getTopY();
        int end = Math.min(j.y + LAYERS_PER_TICK, top);
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int y = j.y; y < end; y++) {
            for (int x = j.cp.getStartX(); x <= j.cp.getEndX(); x++) {
                for (int z = j.cp.getStartZ(); z <= j.cp.getEndZ(); z++) {
                    m.set(x, y, z);
                    BlockState cur = w.getBlockState(m);
                    if (cur.isAir() || cur.getBlock() == j.target.getBlock()) continue;
                    if (KEEP_UNBREAKABLE && cur.getHardness(w, m) < 0) continue;
                    w.setBlockState(m, j.target, Block.NOTIFY_LISTENERS);
                }
            }
        }
        j.y = end;
        if (j.y >= top) JOBS.remove(0);
    }
}
