package ru.containmentprotocol.loot;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.expedition.ExpeditionPhase;
import ru.containmentprotocol.expedition.FacilityProfile;
import ru.containmentprotocol.item.ModItems;
import ru.containmentprotocol.facility.FacilityRun;
import ru.containmentprotocol.economy.SampleRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class SampleLootSystem {
    private static final int SCAN_DURATION_TICKS = 80; // 4 seconds
    private static final Map<UUID, ScanTask> ACTIVE_SCANS = new HashMap<>();
    private static final Set<String> RESERVED_CONTAINERS = new HashSet<>();

    private SampleLootSystem() {}

    private static long key(World world,BlockPos pos) {
        return world.getRegistryKey().equals(FacilityRun.WORLD)
                ? FacilityRun.get(world.getServer()).lootKey(pos):pos.asLong();
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.PASS;
            }

            BlockEntity blockEntity = world.getBlockEntity(hit.getBlockPos());
            if (!(blockEntity instanceof Inventory inventory)) {
                return ActionResult.PASS;
            }

            boolean usingScanner = player.getStackInHand(hand).isOf(ModItems.FIELD_SCANNER);
            ProtocolState state = ProtocolState.get(serverPlayer.getServer());

            if (usingScanner) {
                if (state.getPhase() != ExpeditionPhase.EXPLORATION) {
                    ;
                    return ActionResult.SUCCESS;
                }

                long packedPos = key(world,hit.getBlockPos());
                if (state.isLootedCrate(packedPos)) {
                    ;
                    return ActionResult.SUCCESS;
                }

                String containerKey = world.getRegistryKey().getValue() + ":" + packedPos;
                if (RESERVED_CONTAINERS.contains(containerKey)) {
                    ;
                    return ActionResult.SUCCESS;
                }
                if (ACTIVE_SCANS.containsKey(serverPlayer.getUuid())) {
                    ;
                    return ActionResult.SUCCESS;
                }

                if (!state.isLootCrate(packedPos)) {
                    state.registerLootCrate(packedPos);
                }

                ScanTask task = new ScanTask(serverPlayer.getUuid(), hit.getBlockPos().toImmutable(),
                        world.getRegistryKey(), hand, containerKey);
                ACTIVE_SCANS.put(serverPlayer.getUuid(), task);
                RESERVED_CONTAINERS.add(containerKey);

                serverPlayer.swingHand(hand);
                ;
                world.playSound(null, hit.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),
                        SoundCategory.PLAYERS, 0.7F, 1.35F);
                return ActionResult.SUCCESS;
            }

            long packedPos = key(world,hit.getBlockPos());
            if (state.getPhase() != ExpeditionPhase.EXPLORATION
                    || !state.isLootCrate(packedPos) || state.isLootedCrate(packedPos)) {
                return ActionResult.PASS;
            }

            fillContainer(serverPlayer, (ServerWorld) world, inventory, hit.getBlockPos(), state);
            return ActionResult.PASS;
        });

        ServerTickEvents.END_SERVER_TICK.register(SampleLootSystem::tickScans);
    }

    private static void tickScans(MinecraftServer server) {
        if (ACTIVE_SCANS.isEmpty()) return;

        ProtocolState state = ProtocolState.get(server);
        List<UUID> completedOrCancelled = new ArrayList<>();

        for (ScanTask task : ACTIVE_SCANS.values()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(task.playerId);
            if (player == null || !player.isAlive()
                    || state.getPhase() != ExpeditionPhase.EXPLORATION
                    || !isHoldingScanner(player)
                    || !player.getServerWorld().getRegistryKey().equals(task.dimension)
                    || player.squaredDistanceTo(task.pos.getX() + 0.5, task.pos.getY() + 0.5, task.pos.getZ() + 0.5) > 16.0) {
                if (player != null) {
                    ;
                }
                completedOrCancelled.add(task.playerId);
                continue;
            }

            task.elapsed++;
            ServerWorld world = player.getServerWorld();

            if (task.elapsed % 10 == 0) {
                double x = task.pos.getX() + 0.5;
                double y = task.pos.getY() + 0.65 + (task.elapsed % 20 == 0 ? 0.18 : 0.0);
                double z = task.pos.getZ() + 0.5;
                world.spawnParticles(ParticleTypes.END_ROD, x, y, z, 3, 0.18, 0.12, 0.18, 0.005);
                player.swingHand(task.hand);
                int percent = Math.min(100, task.elapsed * 100 / SCAN_DURATION_TICKS);
                ;
            }

            if (task.elapsed >= SCAN_DURATION_TICKS) {
                BlockEntity blockEntity = world.getBlockEntity(task.pos);
                if (blockEntity instanceof Inventory inventory && !state.isLootedCrate(key(world,task.pos))) {
                    fillContainer(player, world, inventory, task.pos, state);
                    world.playSound(null, task.pos, SoundEvents.BLOCK_BEACON_ACTIVATE,
                            SoundCategory.PLAYERS, 0.45F, 1.6F);
                } else {
                    ;
                }
                completedOrCancelled.add(task.playerId);
            }
        }

        for (UUID playerId : completedOrCancelled) {
            ScanTask removed = ACTIVE_SCANS.remove(playerId);
            if (removed != null) RESERVED_CONTAINERS.remove(removed.containerKey);
        }
    }

    private static boolean isHoldingScanner(ServerPlayerEntity player) {
        return player.getMainHandStack().isOf(ModItems.FIELD_SCANNER)
                || player.getOffHandStack().isOf(ModItems.FIELD_SCANNER);
    }

    private static void fillContainer(ServerPlayerEntity player, ServerWorld world, Inventory inventory,
                                      BlockPos pos, ProtocolState state) {
        long packedPos = key(world,pos);
        if (state.isLootedCrate(packedPos)) return;

        List<Integer> emptySlots = new ArrayList<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStack(slot).isEmpty()) emptySlots.add(slot);
        }

        if (emptySlots.isEmpty()) {
            ;
            return;
        }

        List<String> weightedPool = new ArrayList<>();
        boolean genesis = state.getFacilityProfile() == FacilityProfile.GENESIS;
        add(weightedPool, "tissue", genesis ? 3 : 5);
        add(weightedPool, "blood", genesis ? 2 : 4);
        add(weightedPool, "parasite", genesis ? 2 : 3);

        int level = state.getDifficultyLevel();
        int threat = state.getThreatLevel();

        if (level >= 3) add(weightedPool, "organ", (genesis ? 4 : 2) + threat / 35);
        if (level >= 5) add(weightedPool, "infected_core", (genesis ? 2 : 1) + threat / 40);
        if (level >= 7) add(weightedPool, "primary_culture", (genesis ? 4 : 1) + threat / 50);
        if (level >= 9) add(weightedPool, "reactor", 1 + threat / 60);

        var run=world.getRegistryKey().equals(FacilityRun.WORLD)?FacilityRun.get(world.getServer()):null;
        var rng=run==null?world.getRandom():run.lootRandom(pos);
        int minimum=run==null?0:run.minimumValue(pos);
        int value=0;
        int maxFinds = Math.min(emptySlots.size(), 1 + rng.nextInt(4));
        // Keep the normal weighted rolls. Only supplement a shortfall in an unlocked generated cache.
        for (int i = 0; i < maxFinds || value < minimum && emptySlots.size()>1; i++) {
            int slotIndex = rng.nextInt(emptySlots.size());
            int slot = emptySlots.remove(slotIndex);

            String id = weightedPool.get(rng.nextInt(weightedPool.size()));
            Item item = ModItems.getSampleItem(id);
            if (item == null) continue;

            int count = 1 + rng.nextInt(2);
            if(value<minimum && minimum-value>emptySlots.size()*200-100) count=2;
            inventory.setStack(slot, new ItemStack(item, count));
            value+=SampleRegistry.get(id).value()*count;
        }

        boolean documentFound = false;
        if (level >= 2 && !emptySlots.isEmpty() && rng.nextFloat() < (genesis ? 0.30f : 0.22f)) {
            Item[] archive = {ModItems.RESEARCH_LOG_01, ModItems.RESEARCH_LOG_02,
                    ModItems.INCIDENT_REPORT_01, ModItems.SECURITY_MEMO_01};
            Item document = archive[rng.nextInt(archive.length)];
            int slot = emptySlots.remove(rng.nextInt(emptySlots.size()));
            inventory.setStack(slot, new ItemStack(document, 1));
            documentFound = true;
        }

        inventory.markDirty();
        state.markLootedCrate(packedPos);
        ;
    }

    private static void add(List<String> pool, String id, int weight) {
        for (int i = 0; i < weight; i++) pool.add(id);
    }

    private static final class ScanTask {
        private final UUID playerId;
        private final BlockPos pos;
        private final RegistryKey<World> dimension;
        private final Hand hand;
        private final String containerKey;
        private int elapsed;

        private ScanTask(UUID playerId, BlockPos pos, RegistryKey<World> dimension, Hand hand, String containerKey) {
            this.playerId = playerId;
            this.pos = pos;
            this.dimension = dimension;
            this.hand = hand;
            this.containerKey = containerKey;
        }
    }
}
