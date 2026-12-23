package ru.containmentprotocol.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

/**
 * Builds "Сектор-0": central hall (spawn), arsenal, analysis lab, living quarters and the transport bay with the
 * elevator cabin. All coordinates local to {@link FacilityDimension#HUB_ORIGIN} (floor = y 0).
 */
public final class HubBuilder {
    private HubBuilder() {}

    /** Elevator door columns (x=17, z -1..1, y 1..4) and the cabin interior. */
    public static final int DOOR_X = 17;
    public static final Box CABIN = new Box(18, 65, -3, 25, 72, 4);
    public static final BlockPos SPAWN = FacilityDimension.HUB_ORIGIN.add(0, 1, 0);
    public static final BlockPos CABIN_TERMINAL = FacilityDimension.HUB_ORIGIN.add(24, 1, 0);

    // zones (absolute boxes) for hints
    public static Box zone(int x1, int z1, int x2, int z2) {
        BlockPos o = FacilityDimension.HUB_ORIGIN;
        return new Box(o.getX() + x1, o.getY(), o.getZ() + z1, o.getX() + x2 + 1, o.getY() + 9, o.getZ() + z2 + 1);
    }
    public static final Box LAB_ZONE = zone(-8, -27, 8, -17);
    public static final Box QUARTERS_ZONE = zone(-10, 17, 10, 27);
    public static final Box ARSENAL_ZONE = zone(-27, -8, -17, 8);

    public static BlockPlan build() {
        BlockPlan p = new BlockPlan(FacilityDimension.HUB_ORIGIN);
        BlockState wall = Blocks.GRAY_CONCRETE.getDefaultState();
        BlockState dark = Blocks.BLACK_CONCRETE.getDefaultState();
        BlockState floorA = Blocks.POLISHED_DEEPSLATE.getDefaultState();
        BlockState floorB = Blocks.SMOOTH_STONE.getDefaultState();
        BlockState amber = Blocks.ORANGE_CONCRETE.getDefaultState();
        BlockState copper = Blocks.WAXED_CUT_COPPER.getDefaultState();
        BlockState light = Blocks.SHROOMLIGHT.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();

        // clear region
        p.air(-30, 0, -30, 34, 12, 30);

        // ---- hall
        p.hollow(-16, 0, -16, 16, 9, 16, wall);
        p.box(-15, 0, -15, 15, 0, 15, floorA);
        p.box(-1, 0, -15, 1, 0, 15, floorB);
        p.box(-15, 0, -1, 15, 0, 1, floorB);
        p.box(-15, 9, -15, 15, 9, 15, dark);
        for (int i = -15; i <= 15; i++) {            // skirting + amber stripe on the walls
            for (int s : new int[]{-15, 15}) {
                p.set(i, 1, s, dark); p.set(s, 1, i, dark);
                p.set(i, 4, s, amber); p.set(s, 4, i, amber);
            }
        }
        for (int x = -12; x <= 12; x += 6) for (int z = -12; z <= 12; z += 6) {      // ceiling light panels
            p.box(x, 9, z, x + 1, 9, z + 1, light);
        }
        for (int sx : new int[]{-8, 8}) for (int sz : new int[]{-8, 8}) {              // copper pillars
            p.box(sx, 1, sz, sx, 8, sz, copper);
            p.box(sx - 1, 1, sz - 1, sx + 1, 1, sz + 1, dark);
        }
        p.box(0, 1, -1, 15, 1, 1, Blocks.ORANGE_CARPET.getDefaultState());           // guide carpet to the elevator

        // ---- arsenal (west)
        p.hollow(-27, 0, -8, -16, 9, 8, wall);
        p.box(-26, 0, -7, -17, 0, 7, floorB);
        p.air(-16, 1, -2, -16, 4, 2);
        p.box(-26, 9, -7, -17, 9, 7, dark);
        p.box(-22, 9, -1, -21, 9, 1, light);
        for (int z = -6; z <= 6; z += 3) {                                           // counters + stocked shelves
            p.box(-26, 1, z, -25, 1, z, Blocks.IRON_BLOCK.getDefaultState());
            p.set(-26, 2, z, Blocks.CHISELED_BOOKSHELF.getDefaultState());
            p.set(-25, 2, z, Blocks.IRON_BARS.getDefaultState());
        }
        PlanUtil.terminal(p, -18, 1, -4);
        PlanUtil.terminal(p, -18, 1, 4);

        // ---- analysis lab (north)
        p.hollow(-8, 0, -27, 8, 9, -16, wall);
        p.box(-7, 0, -26, 7, 0, -17, Blocks.WHITE_CONCRETE.getDefaultState());
        p.air(-2, 1, -16, 2, 4, -16);
        p.box(-7, 9, -26, 7, 9, -17, dark);
        p.box(-1, 9, -22, 1, 9, -21, Blocks.SEA_LANTERN.getDefaultState());
        for (int x : new int[]{-5, -1, 3}) {                                          // lab benches
            p.box(x, 1, -24, x + 1, 1, -24, Blocks.SMOOTH_STONE_SLAB.getDefaultState());
            p.set(x, 2, -24, Blocks.BREWING_STAND.getDefaultState());
            p.set(x + 1, 2, -24, Blocks.CAULDRON.getDefaultState());
        }
        p.set(-6, 1, -19, Blocks.CARTOGRAPHY_TABLE.getDefaultState());
        p.set(6, 1, -19, Blocks.LECTERN.getDefaultState());

        // ---- living quarters (south)
        p.hollow(-10, 0, 16, 10, 9, 27, wall);
        p.box(-9, 0, 17, 9, 0, 26, Blocks.GRAY_CONCRETE_POWDER.getDefaultState());
        p.air(-2, 1, 16, 2, 4, 16);
        p.box(-9, 9, 17, 9, 9, 26, dark);
        p.box(-1, 9, 21, 1, 9, 22, light);
        for (int x = -8; x <= 8; x += 4) {
            PlanUtil.bed(p, x, 1, 24, Blocks.GRAY_BED);
            p.set(x + 1, 1, 26, PlanUtil.barrel(Direction.NORTH));
        }
        p.set(0, 1, 18, Blocks.CHISELED_BOOKSHELF.getDefaultState());

        // ---- transport bay + elevator cabin
        p.air(16, 1, -1, 17, 4, 1);                                                   // passage hall -> cabin
        p.hollow(17, 0, -4, 25, 9, 4, wall);
        p.box(18, 0, -3, 24, 0, 3, floorA);
        p.box(18, 9, -3, 24, 9, 3, dark);
        p.box(20, 9, -1, 22, 9, 1, light);
        p.box(18, 4, -3, 24, 4, -3, amber); p.box(18, 4, 3, 24, 4, 3, amber);
        p.air(17, 1, -1, 17, 4, 1);
        p.set(18, 4, -2, Blocks.AIR.getDefaultState());
        PlanUtil.terminal(p, 24, 1, 0);
        p.box(24, 1, -2, 24, 1, -1, Blocks.IRON_BLOCK.getDefaultState());
        p.box(24, 1, 1, 24, 1, 2, Blocks.IRON_BLOCK.getDefaultState());
        // elevator doors start open (air); closing is animated by ExpeditionFlow

        // frame around the cabin entrance
        for (int y = 1; y <= 5; y++) { p.set(16, y, -2, copper); p.set(16, y, 2, copper); }
        p.box(16, 5, -2, 16, 5, 2, copper);
        return p;
    }
}
