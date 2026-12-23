package ru.containmentprotocol.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.entity.ModEntities;
import ru.containmentprotocol.expedition.FacilityProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Procedural facility level: a 6x6 grid of rooms joined by a random spanning tree (always passable without keys) plus
 * extra loops guarded by card-locked doors, observation windows between rooms, an entry and an exit elevator cabin.
 * Every complex has its own palette and room set.
 */
public final class LevelGenerator {
    public static final int G = 6, P = 12, H = 6;
    public static final int SPAN = G * P;

    public static final class Doors {
        /** Three columns (outer, centre, outer) of four blocks each. */
        public final List<List<BlockPos>> columns = new ArrayList<>();
    }

    public static final class Result {
        public BlockPlan plan;
        public BlockPos entrySpawn;
        public Box entryCabin, exitCabin;
        public Doors entryDoors = new Doors(), exitDoors = new Doors();
        public BlockPos exitTerminal;
        public Box region;
    }

    private enum Kind { ENTRY, EXIT, POWER, SECURITY, STORAGE, LAB, CELLS, HALL, OFFICE, BIOMASS, NEST, WARD, VOID }

    private static final class Pal {
        BlockState wall, wall2, floor, ceil, trim, light, pillar, accent;
    }

    private static Pal palette(FacilityProfile f) {
        Pal p = new Pal();
        switch (f) {
            case GENESIS -> { p.wall = Blocks.MOSSY_STONE_BRICKS.getDefaultState(); p.wall2 = Blocks.STONE_BRICKS.getDefaultState();
                p.floor = Blocks.DEEPSLATE_TILES.getDefaultState(); p.ceil = Blocks.DARK_OAK_PLANKS.getDefaultState();
                p.trim = Blocks.GREEN_CONCRETE.getDefaultState(); p.light = Blocks.VERDANT_FROGLIGHT.getDefaultState();
                p.pillar = Blocks.STRIPPED_DARK_OAK_LOG.getDefaultState(); p.accent = Blocks.MOSS_BLOCK.getDefaultState(); }
            case MEDEA -> { p.wall = Blocks.QUARTZ_BRICKS.getDefaultState(); p.wall2 = Blocks.WHITE_CONCRETE.getDefaultState();
                p.floor = Blocks.SMOOTH_QUARTZ.getDefaultState(); p.ceil = Blocks.WHITE_CONCRETE.getDefaultState();
                p.trim = Blocks.RED_CONCRETE.getDefaultState(); p.light = Blocks.PEARLESCENT_FROGLIGHT.getDefaultState();
                p.pillar = Blocks.QUARTZ_PILLAR.getDefaultState(); p.accent = Blocks.RED_TERRACOTTA.getDefaultState(); }
            case ZERO -> { p.wall = Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(); p.wall2 = Blocks.BLACKSTONE.getDefaultState();
                p.floor = Blocks.SMOOTH_BASALT.getDefaultState(); p.ceil = Blocks.DEEPSLATE_BRICKS.getDefaultState();
                p.trim = Blocks.RED_NETHER_BRICKS.getDefaultState(); p.light = Blocks.SHROOMLIGHT.getDefaultState();
                p.pillar = Blocks.POLISHED_BASALT.getDefaultState(); p.accent = Blocks.SCULK.getDefaultState(); }
            default -> { p.wall = Blocks.WHITE_CONCRETE.getDefaultState(); p.wall2 = Blocks.LIGHT_GRAY_CONCRETE.getDefaultState();
                p.floor = Blocks.POLISHED_ANDESITE.getDefaultState(); p.ceil = Blocks.SMOOTH_STONE.getDefaultState();
                p.trim = Blocks.ORANGE_CONCRETE.getDefaultState(); p.light = Blocks.SEA_LANTERN.getDefaultState();
                p.pillar = Blocks.IRON_BLOCK.getDefaultState(); p.accent = Blocks.BLACK_CONCRETE.getDefaultState(); }
        }
        return p;
    }

    public static Result generate(FacilityProfile profile, long seed, BlockPos origin) {
        Random r = new Random(seed);
        Pal pal = palette(profile);
        Result res = new Result();
        BlockPlan plan = new BlockPlan(origin);
        res.plan = plan;
        BlockState air = Blocks.AIR.getDefaultState();
        BlockState doorFrame = Blocks.IRON_BLOCK.getDefaultState();

        plan.air(-12, 0, -4, SPAN + 12, H + 4, SPAN + 4);      // wipe whatever the previous level left here
        res.region = new Box(origin.getX() - 12, origin.getY(), origin.getZ() - 4, origin.getX() + SPAN + 13, origin.getY() + H + 5, origin.getZ() + SPAN + 5);

        // ---- layout
        int entryZ = r.nextInt(G), exitZ = r.nextInt(G);
        Kind[][] kind = new Kind[G][G];
        boolean[][] east = new boolean[G][G], south = new boolean[G][G], tree = new boolean[G][G];   // tree: east edge on tree?
        boolean[][] eastTree = new boolean[G][G], southTree = new boolean[G][G];
        boolean[][] seen = new boolean[G][G];
        java.util.ArrayDeque<int[]> stack = new java.util.ArrayDeque<>();
        stack.push(new int[]{0, entryZ}); seen[0][entryZ] = true;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!stack.isEmpty()) {
            int[] c = stack.peek();
            List<int[]> opts = new ArrayList<>();
            for (int[] d : dirs) {
                int nx = c[0] + d[0], nz = c[1] + d[1];
                if (nx >= 0 && nz >= 0 && nx < G && nz < G && !seen[nx][nz]) opts.add(new int[]{nx, nz, d[0], d[1]});
            }
            if (opts.isEmpty()) { stack.pop(); continue; }
            int[] o = opts.get(r.nextInt(opts.size()));
            seen[o[0]][o[1]] = true;
            if (o[2] == 1) { east[c[0]][c[1]] = true; eastTree[c[0]][c[1]] = true; }
            else if (o[2] == -1) { east[o[0]][o[1]] = true; eastTree[o[0]][o[1]] = true; }
            else if (o[3] == 1) { south[c[0]][c[1]] = true; southTree[c[0]][c[1]] = true; }
            else { south[o[0]][o[1]] = true; southTree[o[0]][o[1]] = true; }
            stack.push(new int[]{o[0], o[1]});
        }
        for (int x = 0; x < G; x++) for (int z = 0; z < G; z++) {          // loops
            if (x + 1 < G && !east[x][z] && r.nextFloat() < 0.22f) east[x][z] = true;
            if (z + 1 < G && !south[x][z] && r.nextFloat() < 0.22f) south[x][z] = true;
        }

        // ---- room kinds
        kind[0][entryZ] = Kind.ENTRY; kind[G - 1][exitZ] = Kind.EXIT;
        List<int[]> free = new ArrayList<>();
        for (int x = 0; x < G; x++) for (int z = 0; z < G; z++) if (kind[x][z] == null) free.add(new int[]{x, z});
        java.util.Collections.shuffle(free, r);
        kind[free.get(0)[0]][free.get(0)[1]] = Kind.POWER;
        kind[free.get(1)[0]][free.get(1)[1]] = Kind.SECURITY;
        int idx = 2;
        if (profile == FacilityProfile.GENESIS || profile == FacilityProfile.ZERO) { kind[free.get(idx)[0]][free.get(idx)[1]] = Kind.NEST; idx++; }
        for (; idx < free.size(); idx++) {
            float f = r.nextFloat();
            Kind k;
            if (profile == FacilityProfile.GENESIS && f < 0.30f) k = Kind.BIOMASS;
            else if (profile == FacilityProfile.MEDEA && f < 0.30f) k = Kind.WARD;
            else if (profile == FacilityProfile.ZERO && f < 0.25f) k = Kind.VOID;
            else if (f < 0.55f) k = Kind.STORAGE;
            else if (f < 0.68f) k = Kind.LAB;
            else if (f < 0.80f) k = Kind.CELLS;
            else if (f < 0.90f) k = Kind.HALL;
            else k = Kind.OFFICE;
            kind[free.get(idx)[0]][free.get(idx)[1]] = k;
        }

        // ---- shells
        for (int cx = 0; cx < G; cx++) for (int cz = 0; cz < G; cz++) {
            int ox = cx * P, oz = cz * P;
            Kind k = kind[cx][cz];
            BlockState wall = (cx + cz) % 2 == 0 ? pal.wall : pal.wall2;
            plan.hollow(ox, 0, oz, ox + 11, H + 1, oz + 11, wall);
            plan.box(ox + 1, 0, oz + 1, ox + 10, 0, oz + 10, k == Kind.VOID ? pal.accent : pal.floor);
            plan.box(ox + 1, H + 1, oz + 1, ox + 10, H + 1, oz + 10, pal.ceil);
            for (int i = 1; i <= 10; i++) {            // skirting and a trim band
                for (int e : new int[]{1, 10}) {
                    plan.set(ox + i, 1, oz + e, pal.trim); plan.set(ox + e, 1, oz + i, pal.trim);
                }
            }
            if (r.nextFloat() < 0.65f) plan.box(ox + 5, H + 1, oz + 5, ox + 6, H + 1, oz + 6, pal.light);
            if (r.nextFloat() < 0.4f) plan.set(ox + 1, 5, oz + 5, ModBlocks.EMERGENCY_LIGHT.getDefaultState());
        }

        // ---- connections
        List<long[]> doorsToSecure = new ArrayList<>();
        for (int cx = 0; cx < G; cx++) for (int cz = 0; cz < G; cz++) {
            int ox = cx * P, oz = cz * P;
            if (east[cx][cz] && cx + 1 < G) carve(plan, r, pal, ox + 11, oz + 5, true, !eastTree[cx][cz], profile, cx + cz, doorsToSecure);
            if (south[cx][cz] && cz + 1 < G) carve(plan, r, pal, ox + 5, oz + 11, false, !southTree[cx][cz], profile, cx + cz, doorsToSecure);
            // observation windows into unconnected neighbours
            if (cx + 1 < G && !east[cx][cz] && r.nextFloat() < 0.35f)
                plan.box(ox + 11, 2, oz + 3, ox + 12, 4, oz + 8, Blocks.GLASS_PANE.getDefaultState());
            if (cz + 1 < G && !south[cx][cz] && r.nextFloat() < 0.35f)
                plan.box(ox + 3, 2, oz + 11, ox + 8, 4, oz + 12, Blocks.GLASS_PANE.getDefaultState());
        }

        // ---- furnishing
        final List<BlockPos> crates = new ArrayList<>();
        BlockPos nestPos = null, securityPos = null;
        for (int cx = 0; cx < G; cx++) for (int cz = 0; cz < G; cz++) {
            int ox = cx * P, oz = cz * P;
            switch (kind[cx][cz]) {
                case STORAGE -> {
                    int n = 2 + r.nextInt(2);
                    int[][] corners = {{1, 1}, {10, 1}, {1, 10}, {10, 10}};
                    for (int i = 0; i < n; i++) {
                        int[] c = corners[i];
                        plan.set(ox + c[0], 2, oz + c[1], pal.pillar);
                        plan.set(ox + c[0], 1, oz + c[1], PlanUtil.barrel(Direction.UP));
                        crates.add(plan.abs(ox + c[0], 1, oz + c[1]));
                    }
                    plan.box(ox + 2, 1, oz + 1, ox + 3, 2, oz + 1, Blocks.CHISELED_BOOKSHELF.getDefaultState());
                }
                case LAB -> {
                    for (int[] c : new int[][]{{2, 2}, {8, 2}, {2, 8}, {8, 8}}) {
                        plan.box(ox + c[0], 1, oz + c[1], ox + c[0] + 1, 1, oz + c[1], Blocks.SMOOTH_STONE_SLAB.getDefaultState());
                        plan.set(ox + c[0], 2, oz + c[1], Blocks.BREWING_STAND.getDefaultState());
                        plan.set(ox + c[0] + 1, 2, oz + c[1], Blocks.CAULDRON.getDefaultState());
                    }
                    plan.set(ox + 10, 1, oz + 10, PlanUtil.barrel(Direction.UP));
                    crates.add(plan.abs(ox + 10, 1, oz + 10));
                }
                case CELLS -> {
                    for (int[] c : new int[][]{{1, 1}, {8, 1}, {1, 8}, {8, 8}}) {
                        plan.box(ox + c[0], 1, oz + c[1], ox + c[0] + 2, 3, oz + c[1] + 2, Blocks.IRON_BARS.getDefaultState());
                        plan.air(ox + c[0] + 1, 1, oz + c[1] + 1, ox + c[0] + 1, 3, oz + c[1] + 1);
                        if (r.nextBoolean()) plan.air(ox + c[0] + 1, 1, oz + c[1] + (c[1] < 5 ? 2 : 0), ox + c[0] + 1, 2, oz + c[1] + (c[1] < 5 ? 2 : 0));   // a cell opened from inside
                        plan.set(ox + c[0] + 1, 1, oz + c[1] + 1, Blocks.COBWEB.getDefaultState());
                    }
                }
                case HALL -> {
                    for (int[] c : new int[][]{{3, 3}, {8, 3}, {3, 8}, {8, 8}}) plan.box(ox + c[0], 1, oz + c[1], ox + c[0], H, oz + c[1], pal.pillar);
                }
                case OFFICE -> {
                    plan.box(ox + 2, 1, oz + 2, ox + 4, 1, oz + 2, Blocks.SMOOTH_STONE_SLAB.getDefaultState());
                    plan.set(ox + 2, 2, oz + 2, Blocks.LECTERN.getDefaultState());
                    plan.set(ox + 9, 1, oz + 9, Blocks.CARTOGRAPHY_TABLE.getDefaultState());
                    plan.set(ox + 9, 1, oz + 2, PlanUtil.barrel(Direction.UP));
                    crates.add(plan.abs(ox + 9, 1, oz + 2));
                }
                case POWER -> {
                    plan.set(ox + 5, 1, oz + 1, ModBlocks.FACILITY_POWER_SWITCH.getDefaultState());
                    plan.box(ox + 1, 1, oz + 1, ox + 1, 4, oz + 1, Blocks.COPPER_BLOCK.getDefaultState());
                    plan.box(ox + 10, 1, oz + 1, ox + 10, 4, oz + 1, Blocks.COPPER_BLOCK.getDefaultState());
                    plan.box(ox + 2, 4, oz + 1, ox + 9, 4, oz + 1, Blocks.IRON_BARS.getDefaultState());
                }
                case SECURITY -> {
                    PlanUtil.terminal(plan, ox + 5, 1, oz + 10);
                    plan.set(ox + 1, 4, oz + 3, ModBlocks.FACILITY_CAMERA.getDefaultState());
                    plan.set(ox + 10, 4, oz + 8, ModBlocks.FACILITY_CAMERA.getDefaultState());
                    plan.set(ox + 6, 1, oz + 10, PlanUtil.barrel(Direction.UP));
                    crates.add(plan.abs(ox + 6, 1, oz + 10));
                    securityPos = plan.abs(ox + 5, 1, oz + 9);
                }
                case BIOMASS -> {
                    for (int i = 0; i < 9; i++) plan.set(ox + 1 + r.nextInt(10), 1, oz + 1 + r.nextInt(10), ModBlocks.BIOMASS_GROWTH.getDefaultState());
                    plan.set(ox + 2 + r.nextInt(7), 1, oz + 2 + r.nextInt(7), ModBlocks.BIOMASS_NODE.getDefaultState());
                    plan.set(ox + 10, 1, oz + 10, PlanUtil.barrel(Direction.UP));
                    crates.add(plan.abs(ox + 10, 1, oz + 10));
                }
                case NEST -> {
                    for (int i = 0; i < 14; i++) {
                        int x = 1 + r.nextInt(10), z = 1 + r.nextInt(10);
                        plan.set(ox + x, 1, oz + z, profile == FacilityProfile.ZERO ? pal.accent : ModBlocks.BIOMASS_GROWTH.getDefaultState());
                    }
                    plan.box(ox + 4, 0, oz + 4, ox + 7, 0, oz + 7, pal.accent);
                    nestPos = plan.abs(ox + 5, 1, oz + 5);
                }
                case WARD -> {
                    PlanUtil.bed(plan, ox + 2, 1, oz + 2, Blocks.WHITE_BED);
                    PlanUtil.bed(plan, ox + 9, 1, oz + 2, Blocks.WHITE_BED);
                    PlanUtil.bed(plan, ox + 2, 1, oz + 8, Blocks.WHITE_BED);
                    plan.box(ox + 4, 0, oz + 5, ox + 7, 0, oz + 6, pal.trim);
                    plan.set(ox + 9, 1, oz + 9, PlanUtil.barrel(Direction.UP));
                    crates.add(plan.abs(ox + 9, 1, oz + 9));
                }
                case VOID -> {
                    plan.box(ox + 3, 0, oz + 3, ox + 8, 0, oz + 8, Blocks.CRYING_OBSIDIAN.getDefaultState());
                    plan.set(ox + 5, 1, oz + 5, Blocks.CRYING_OBSIDIAN.getDefaultState());
                    plan.set(ox + 10, 1, oz + 1, PlanUtil.barrel(Direction.UP));
                    crates.add(plan.abs(ox + 10, 1, oz + 1));
                }
                default -> {}
            }
        }

        // ---- entry cabin (west of the entry cell) and exit cabin (east of the exit cell)
        int eoz = entryZ * P, xoz = exitZ * P, ex = (G - 1) * P + 11;
        buildCabin(plan, pal, -8, eoz + 2, 0, eoz + 8, true, res.entryDoors, origin, eoz + 5);
        res.entrySpawn = plan.abs(-4, 1, eoz + 5);
        res.entryCabin = new Box(origin.getX() - 7, origin.getY() + 1, origin.getZ() + eoz + 3, origin.getX(), origin.getY() + 7, origin.getZ() + eoz + 8);
        buildCabin(plan, pal, ex, xoz + 2, ex + 8, xoz + 8, false, res.exitDoors, origin, xoz + 5);
        PlanUtil.terminal(plan, ex + 7, 1, xoz + 5);
        res.exitTerminal = plan.abs(ex + 7, 1, xoz + 5);
        res.exitCabin = new Box(origin.getX() + ex + 1, origin.getY() + 1, origin.getZ() + xoz + 3, origin.getX() + ex + 8, origin.getY() + 7, origin.getZ() + xoz + 8);

        // ---- post actions: loot, secured doors, initial organisms
        final BlockPos nest = nestPos, sec = securityPos;
        plan.post.add(world -> {
            ProtocolState st = ProtocolState.get(world.getServer());
            st.resetLoot();
            for (BlockPos c : crates) st.registerLootCrate(c.asLong());
            for (long[] d : doorsToSecure) st.setDoorAccessLevel(plan.abs((int) d[0], (int) d[1], (int) d[2]).asLong(), (int) d[3]);
            if (nest != null) {
                HostileEntity e = ModEntities.BIO_07.create(world);
                if (e != null) { e.refreshPositionAndAngles(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, 0f, 0f); world.spawnEntity(e); }
            }
            if (sec != null && profile == FacilityProfile.MEDEA) {
                HostileEntity e = ModEntities.BIO_08.create(world);
                if (e != null) { e.refreshPositionAndAngles(sec.getX() + 0.5, sec.getY(), sec.getZ() + 0.5, 0f, 0f); world.spawnEntity(e); }
            }
        });
        return res;
    }

    /** Opens a doorway through the two wall layers. {@code (wx, wz)} = position of the first wall layer's centre. */
    private static void carve(BlockPlan plan, Random r, Pal pal, int wx, int wz, boolean eastWest, boolean optionalLoop,
                              FacilityProfile profile, int depth, List<long[]> secured) {
        float roll = r.nextFloat();
        boolean locked = optionalLoop && roll < 0.55f;
        boolean wide = !locked && roll > 0.8f;
        int half = wide ? 2 : 1;
        if (eastWest) {
            if (locked) {
                plan.air(wx + 1, 1, wz, wx + 1, 4, wz);
                int lvl = pickLevel(r, profile);
                PlanUtil.door(plan, wx, 1, wz, Direction.EAST, doorBlock(lvl));
                secured.add(new long[]{wx, 1, wz, lvl});
            } else {
                plan.air(wx, 1, wz - half, wx + 1, 4, wz + half);
                plan.box(wx, 5, wz - half, wx + 1, 5, wz + half, pal.trim);
            }
        } else {
            if (locked) {
                plan.air(wx, 1, wz + 1, wx, 4, wz + 1);
                int lvl = pickLevel(r, profile);
                PlanUtil.door(plan, wx, 1, wz, Direction.SOUTH, doorBlock(lvl));
                secured.add(new long[]{wx, 1, wz, lvl});
            } else {
                plan.air(wx - half, 1, wz, wx + half, 4, wz + 1);
                plan.box(wx - half, 5, wz, wx + half, 5, wz + 1, pal.trim);
            }
        }
    }

    private static int pickLevel(Random r, FacilityProfile profile) {
        float f = r.nextFloat();
        int bonus = profile == FacilityProfile.BIOS ? 0 : profile == FacilityProfile.ZERO ? 2 : 1;
        int lvl = f < 0.6f ? 1 : f < 0.9f ? 2 : 3;
        return Math.min(3, lvl + (r.nextInt(3) < bonus ? 1 : 0));
    }

    private static DoorBlock doorBlock(int level) {
        return level >= 3 ? ModBlocks.CONTAINMENT_DOOR_3 : level == 2 ? ModBlocks.CONTAINMENT_DOOR_2 : ModBlocks.CONTAINMENT_DOOR_1;
    }

    /** Elevator cabin spanning x in [x1,x2], z in [z1,z2]; the door plane is the wall shared with the cell. */
    private static void buildCabin(BlockPlan plan, Pal pal, int x1, int z1, int x2, int z2, boolean entry, Doors doors, BlockPos origin, int zc) {
        plan.hollow(x1, 0, z1, x2, H + 1, z2, Blocks.GRAY_CONCRETE.getDefaultState());
        plan.box(x1 + 1, 0, z1 + 1, x2 - 1, 0, z2 - 1, Blocks.POLISHED_DEEPSLATE.getDefaultState());
        plan.box(x1 + 1, H + 1, z1 + 1, x2 - 1, H + 1, z2 - 1, Blocks.BLACK_CONCRETE.getDefaultState());
        int lx = (x1 + x2) / 2;
        plan.box(lx, H + 1, zc - 1, lx + 1, H + 1, zc + 1, Blocks.SHROOMLIGHT.getDefaultState());
        for (int x = x1 + 1; x <= x2 - 1; x++) { plan.set(x, 4, z1 + 1, Blocks.ORANGE_CONCRETE.getDefaultState()); plan.set(x, 4, z2 - 1, Blocks.ORANGE_CONCRETE.getDefaultState()); }
        int doorX = entry ? x2 : x1;
        BlockState closedOrOpen = entry ? Blocks.IRON_BLOCK.getDefaultState() : Blocks.AIR.getDefaultState();
        plan.air(doorX, 1, zc - 1, doorX, 4, zc + 1);
        for (int dz = -1; dz <= 1; dz++) {
            List<BlockPos> col = new ArrayList<>();
            for (int y = 1; y <= 4; y++) { plan.set(doorX, y, zc + dz, closedOrOpen); col.add(plan.abs(doorX, y, zc + dz)); }
            doors.columns.add(col);
        }
        for (int y = 1; y <= 5; y++) { plan.set(doorX, y, zc - 2, Blocks.WAXED_CUT_COPPER.getDefaultState()); plan.set(doorX, y, zc + 2, Blocks.WAXED_CUT_COPPER.getDefaultState()); }
        plan.box(doorX, 5, zc - 2, doorX, 5, zc + 2, Blocks.WAXED_CUT_COPPER.getDefaultState());
    }
}
