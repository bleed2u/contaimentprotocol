package ru.containmentprotocol.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.SilverfishEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.expedition.ExpeditionPhase;
import ru.containmentprotocol.expedition.FacilityProfile;
import net.minecraft.util.math.random.Random;

/** The distributed BIO-06 colony: spreading biomass, traps and parasite release. */
public class GenesisBiomassBlock extends Block {
    private static final Direction[] DIRECTIONS = Direction.values();
    private final boolean node;

    public GenesisBiomassBlock(boolean node, Settings settings) {
        super(settings);
        this.node = node;
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        ProtocolState protocol = ProtocolState.get(world.getServer());
        if (protocol.getPhase() != ExpeditionPhase.EXPLORATION
                || protocol.getFacilityProfile() != FacilityProfile.GENESIS
                || protocol.isGenesisPurificationActive()) return;

        Box reactionArea = new Box(pos).expand(8.0);
        boolean movement = !world.getEntitiesByClass(PlayerEntity.class, reactionArea,
                p -> p.isAlive() && !p.isSpectator()
                        && (p.isSprinting() || p.getVelocity().horizontalLengthSquared() > 0.012)).isEmpty();
        boolean heat = !world.getEntitiesByClass(PlayerEntity.class, reactionArea,
                p -> p.isAlive() && !p.isSpectator()
                        && (p.getMainHandStack().isOf(net.minecraft.item.Items.TORCH)
                        || p.getOffHandStack().isOf(net.minecraft.item.Items.TORCH)
                        || p.getMainHandStack().isOf(net.minecraft.item.Items.LANTERN)
                        || p.getOffHandStack().isOf(net.minecraft.item.Items.LANTERN))).isEmpty();

        // Motion and carried heat sources provoke a faster colony response.
        int spreadChance = movement || heat ? (node ? 2 : 3) : (node ? 4 : 7);
        if (random.nextInt(spreadChance) == 0) spread(world, pos, random);

        // A living node periodically releases a small parasite when employees approach.
        if (node && (movement || heat) && random.nextInt(18) == 0) releaseParasite(world, pos, random);
    }

    private void spread(ServerWorld world, BlockPos pos, Random random) {
        int radius = node ? 6 : 4;
        int cap = node ? 30 : 18;
        int count = 0;
        for (BlockPos check : BlockPos.iterate(pos.add(-radius, -radius, -radius),
                pos.add(radius, radius, radius))) {
            if (world.getBlockState(check).isOf(ModBlocks.BIOMASS_GROWTH)
                    || world.getBlockState(check).isOf(ModBlocks.BIOMASS_NODE)) count++;
            if (count >= cap) return;
        }

        Direction direction = DIRECTIONS[random.nextInt(DIRECTIONS.length)];
        BlockPos target = pos.offset(direction);
        if (!world.getBlockState(target).isAir()) return;
        boolean supported = direction == Direction.DOWN
                || world.getBlockState(target.down()).isSolidBlock(world, target.down())
                || world.getBlockState(target.down()).isOf(ModBlocks.BIOMASS_GROWTH)
                || world.getBlockState(target.down()).isOf(ModBlocks.BIOMASS_NODE);
        if (!supported && direction != Direction.UP) return;
        if (direction == Direction.UP && !world.getBlockState(pos.up()).isAir()) return;
        world.setBlockState(target, ModBlocks.BIOMASS_GROWTH.getDefaultState(), Block.NOTIFY_ALL);
    }

    private void releaseParasite(ServerWorld world, BlockPos pos, Random random) {
        BlockPos spawn = pos.offset(DIRECTIONS[random.nextInt(DIRECTIONS.length)]);
        if (!world.getBlockState(spawn).isAir() || !world.getBlockState(spawn.up()).isAir()) return;
        if (world.getEntitiesByClass(ru.containmentprotocol.entity.BioParasiteEntity.class,
                new net.minecraft.util.math.Box(pos).expand(16.0), e -> e.isAlive()).size() >= 3) return;
        ru.containmentprotocol.entity.BioParasiteEntity parasite = ru.containmentprotocol.entity.ModEntities.BIO_PARASITE.create(world);
        if (parasite == null) return;
        parasite.refreshPositionAndAngles(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                random.nextFloat() * 360.0f, 0.0f);
        world.spawnEntity(parasite);
    }

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        super.onEntityCollision(state, world, pos, entity);
        if (world.isClient || !(entity instanceof PlayerEntity player) || !player.isAlive()) return;
        if (ProtocolState.get(world.getServer()).isGenesisPurificationActive()) return;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 0, true, false));
        if (node) player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 30, 0, true, false));
    }
}
