package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import ru.containmentprotocol.item.ModItems;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.entity.BioAlertSystem;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class NoiseLureSystem {
    private static final int LURE_DURATION = 160;
    private static final double ATTRACT_RADIUS_SQUARED = 32.0 * 32.0;
    private static final Map<ServerWorld, Lure> ACTIVE_LURES = new HashMap<>();

    private NoiseLureSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!player.getStackInHand(hand).isOf(ModItems.NOISE_LURE)) return ActionResult.PASS;
            if (world.isClient) return ActionResult.SUCCESS;
            if (!(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;

            if (!(world instanceof ServerWorld serverWorld)
                    || ProtocolState.get(serverPlayer.getServer()).getPhase() != ExpeditionPhase.EXPLORATION) {
                serverPlayer.sendMessage(Text.literal("§7[ШУМОВАЯ ПРИМАНКА] Использовать можно только во время исследования."), true);
                return ActionResult.FAIL;
            }
            BlockPos position = hit.getBlockPos().offset(hit.getSide());
            ACTIVE_LURES.put(serverWorld, new Lure(position.toImmutable(), LURE_DURATION));
            player.getStackInHand(hand).decrement(1);
            serverWorld.playSound(null, position, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),
                    SoundCategory.BLOCKS, 1.0f, 0.55f);
            serverWorld.spawnParticles(ParticleTypes.NOTE, position.getX() + 0.5,
                    position.getY() + 0.6, position.getZ() + 0.5, 10, 0.25, 0.15, 0.25, 0.5);
            serverPlayer.sendMessage(Text.literal("§b[ШУМОВАЯ ПРИМАНКА] Сигнал активен. BIO-объекты поблизости реагируют на звук."), true);
            return ActionResult.SUCCESS;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<Map.Entry<ServerWorld, Lure>> iterator = ACTIVE_LURES.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<ServerWorld, Lure> entry = iterator.next();
                entry.getValue().ticks--;
                if (entry.getValue().ticks <= 0) iterator.remove();
            }
        });
    }

    public static void redirect(MobEntity entity) {
        if (entity.getWorld().isClient || !(entity.getWorld() instanceof ServerWorld world)) return;
        Lure lure = ACTIVE_LURES.get(world);
        if (lure == null || !entity.isAlive() || !BioAlertSystem.isBio((net.minecraft.entity.mob.HostileEntity) entity)) return;

        BlockPos pos = lure.position;
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        if (entity.squaredDistanceTo(x, y, z) > ATTRACT_RADIUS_SQUARED) return;

        entity.setTarget(null);
        if (entity.squaredDistanceTo(x, y, z) <= 2.25) {
            entity.getNavigation().stop();
        } else {
            entity.getNavigation().startMovingTo(x, y, z, 1.15);
        }
    }

    private static final class Lure {
        private final BlockPos position;
        private int ticks;
        private Lure(BlockPos position, int ticks) {
            this.position = position;
            this.ticks = ticks;
        }
    }
}
