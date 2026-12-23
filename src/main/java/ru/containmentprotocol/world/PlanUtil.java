package ru.containmentprotocol.world;

import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import ru.containmentprotocol.block.FacilityTerminalBlock;
import ru.containmentprotocol.block.ModBlocks;

/** Small helpers for multi-block pieces. */
public final class PlanUtil {
    private PlanUtil() {}

    public static void terminal(BlockPlan p, int x, int y, int z) {
        p.set(x, y, z, ModBlocks.FACILITY_TERMINAL.getDefaultState().with(FacilityTerminalBlock.HALF, DoubleBlockHalf.LOWER));
        p.set(x, y + 1, z, ModBlocks.FACILITY_TERMINAL.getDefaultState().with(FacilityTerminalBlock.HALF, DoubleBlockHalf.UPPER));
    }

    public static void door(BlockPlan p, int x, int y, int z, Direction facing, DoorBlock block) {
        BlockState d = block.getDefaultState().with(DoorBlock.FACING, facing);
        p.set(x, y, z, d.with(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.set(x, y + 1, z, d.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Bed whose foot is at (x,z) and head at (x,z+1) (head towards +z). */
    public static void bed(BlockPlan p, int x, int y, int z, Block bed) {
        BlockState s = bed.getDefaultState().with(BedBlock.FACING, Direction.SOUTH);
        p.set(x, y, z, s.with(BedBlock.PART, BedPart.FOOT));
        p.set(x, y, z + 1, s.with(BedBlock.PART, BedPart.HEAD));
    }

    public static BlockState barrel(Direction d) { return Blocks.BARREL.getDefaultState().with(Properties.FACING, d); }
}
