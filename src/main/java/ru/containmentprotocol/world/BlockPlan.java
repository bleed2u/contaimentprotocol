package ru.containmentprotocol.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** A structure described in local coordinates; applied to the world in slices so generation never stalls the server. */
public final class BlockPlan {
    public final BlockPos origin;
    private final Map<Long, BlockState> map = new LinkedHashMap<>();
    /** Actions run once all blocks are placed (loot registration, entity spawns...). Receive the world. */
    public final List<Consumer<ServerWorld>> post = new ArrayList<>();
    private long[] keys;
    private BlockState[] states;
    private int cursor;

    public BlockPlan(BlockPos origin) { this.origin = origin; }

    public BlockPos abs(int x, int y, int z) { return origin.add(x, y, z); }

    public void set(int x, int y, int z, BlockState s) { map.put(abs(x, y, z).asLong(), s); }

    public BlockState get(int x, int y, int z) { return map.get(abs(x, y, z).asLong()); }

    public void box(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                    set(x, y, z, s);
    }

    public void air(int x1, int y1, int z1, int x2, int y2, int z2) { box(x1, y1, z1, x2, y2, z2, Blocks.AIR.getDefaultState()); }

    /** Walls/floor/ceiling of {@code wall}, air inside. */
    public void hollow(int x1, int y1, int z1, int x2, int y2, int z2, BlockState wall) {
        box(x1, y1, z1, x2, y2, z2, wall);
        air(Math.min(x1, x2) + 1, Math.min(y1, y2) + 1, Math.min(z1, z2) + 1, Math.max(x1, x2) - 1, Math.max(y1, y2) - 1, Math.max(z1, z2) - 1);
    }

    public int size() { return map.size(); }

    // ---- sliced application
    public void begin() {
        keys = new long[map.size()];
        states = new BlockState[map.size()];
        int i = 0;
        for (Map.Entry<Long, BlockState> e : map.entrySet()) { keys[i] = e.getKey(); states[i] = e.getValue(); i++; }
        map.clear();
        cursor = 0;
    }

    /** Places up to {@code budget} blocks; returns true when everything is placed (and post actions have run). */
    public boolean step(ServerWorld world, int budget) {
        if (keys == null) begin();
        int end = Math.min(keys.length, cursor + budget);
        for (; cursor < end; cursor++) {
            BlockPos p = BlockPos.fromLong(keys[cursor]);
            BlockState s = states[cursor];
            if (s.isAir() && world.getBlockState(p).isAir()) continue;
            world.setBlockState(p, s, 2);
        }
        if (cursor < keys.length) return false;
        for (Consumer<ServerWorld> c : post) c.accept(world);
        post.clear();
        return true;
    }

    public float progress() { return keys == null || keys.length == 0 ? 0f : (float) cursor / keys.length; }
}
