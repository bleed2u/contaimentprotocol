package ru.containmentprotocol.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.expedition.ExpeditionPhase;
import ru.containmentprotocol.expedition.FacilityProfile;

import net.minecraft.util.math.random.Random;

/** Organic growth used by the GENESIS complex. */
public class GenesisBiomassBlock extends Block {
    private static final Direction[] HORIZONTAL = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };
    private final boolean node;

    public GenesisBiomassBlock(boolean node, Settings settings) {
        super(settings);
        this.node = node;
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (random.nextInt(node ? 3 : 6) != 0) return;
        ProtocolState protocol = ProtocolState.get(world.getServer());
        if (protocol.getPhase() != ExpeditionPhase.EXPLORATION
                || protocol.getFacilityProfile() != FacilityProfile.GENESIS
                || protocol.isGenesisPurificationActive()) return;

        int radius = node ? 5 : 3;
        int biomassCount = 0;
        for (BlockPos check : BlockPos.iterate(pos.add(-radius, -2, -radius), pos.add(radius, 2, radius))) {
            if (world.getBlockState(check).isOf(ModBlocks.BIOMASS_GROWTH)
                    || world.getBlockState(check).isOf(ModBlocks.BIOMASS_NODE)) biomassCount++;
            if (biomassCount >= (node ? 22 : 14)) return;
        }

        Direction direction = HORIZONTAL[random.nextInt(HORIZONTAL.length)];
        BlockPos target = pos.offset(direction);
        if (!world.getBlockState(target).isAir()) return;
        BlockPos support = target.down();
        if (!world.getBlockState(support).isSolidBlock(world, support)
                && !world.getBlockState(support).isOf(ModBlocks.BIOMASS_GROWTH)
                && !world.getBlockState(support).isOf(ModBlocks.BIOMASS_NODE)) return;

        world.setBlockState(target, ModBlocks.BIOMASS_GROWTH.getDefaultState(), Block.NOTIFY_ALL);
    }
}
