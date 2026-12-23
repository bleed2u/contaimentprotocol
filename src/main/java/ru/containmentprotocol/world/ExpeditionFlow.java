package ru.containmentprotocol.world;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.GameMode;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.entity.BioAlertSystem;
import ru.containmentprotocol.expedition.ExpeditionPhase;
import ru.containmentprotocol.expedition.FacilityProfile;
import ru.containmentprotocol.expedition.LabSystem;
import ru.containmentprotocol.item.ModItems;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * The expedition loop in the world: hub (Сектор-0) -> elevator cabin -> generated level -> exit elevator -> hub, where
 * the samples are handed in at the cabin terminal.
 */
public final class ExpeditionFlow {
    private enum Stage { NONE, GENERATING, ACTIVE }

    private static final class Task { long at; Runnable run; Task(long at, Runnable run) { this.at = at; this.run = run; } }

    private static Stage stage = Stage.NONE;
    private static LevelGenerator.Result level;
    private static List<java.util.UUID> passengers = new ArrayList<>();
    private static final List<Task> TASKS = new ArrayList<>();
    private static long clock;
    private static int genTicks;
    private static final LevelGenerator.Doors HUB_DOORS = new LevelGenerator.Doors();

    static {
        BlockPos o = FacilityDimension.HUB_ORIGIN;
        for (int dz = -1; dz <= 1; dz++) {
            List<BlockPos> col = new ArrayList<>();
            for (int y = 1; y <= 4; y++) col.add(o.add(HubBuilder.DOOR_X, y, dz));
            HUB_DOORS.columns.add(col);
        }
    }

    private ExpeditionFlow() {}

    public static boolean isLevelActive() { return stage == Stage.ACTIVE; }

    // ------------------------------------------------------------------ registration
    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerWorld w = FacilityDimension.get(server);
            if (w == null) { ContainmentProtocol.LOGGER.warn("Facility dimension is missing: the hub flow is disabled."); return; }
            ProtocolState st = ProtocolState.get(server);
            if (!st.isHubBuilt()) buildHub(server);
            if (st.getPhase().isActive()) st.resetExpedition();   // a level cannot survive a server restart
        });
        ServerTickEvents.END_SERVER_TICK.register(ExpeditionFlow::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.getPlayer();
            if (FacilityDimension.get(server) == null) return;
            boolean inLevel = stage == Stage.ACTIVE && p.getWorld().getRegistryKey() == FacilityDimension.KEY && p.getX() > 500;
            if (!inLevel) toHub(server, p);
            p.setSpawnPoint(FacilityDimension.KEY, HubBuilder.SPAWN, 0f, true, false);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldP, newP, alive) -> {
            MinecraftServer server = newP.getServer();
            if (server == null || FacilityDimension.get(server) == null) return;
            if (!ProtocolState.get(server).getPhase().isActive()) toHub(server, newP);
        });
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) ->
                player.isCreative() || world.getRegistryKey() != FacilityDimension.KEY);
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> d) {
        d.register(CommandManager.literal("cp").requires(s -> s.hasPermissionLevel(2))
                .then(CommandManager.literal("hub")
                        .then(CommandManager.literal("rebuild").executes(c -> { buildHub(c.getSource().getServer()); c.getSource().sendFeedback(() -> Text.literal("Хаб перестроен."), true); return 1; }))
                        .then(CommandManager.literal("tp").executes(c -> {
                            ServerPlayerEntity p = c.getSource().getPlayer();
                            if (p == null) return 0;
                            toHub(c.getSource().getServer(), p);
                            return 1;
                        }))));
    }

    // ------------------------------------------------------------------ hub
    private static void buildHub(MinecraftServer server) {
        ServerWorld w = FacilityDimension.get(server);
        if (w == null) return;
        BlockPlan plan = HubBuilder.build();
        plan.begin();
        while (!plan.step(w, 60000)) { /* the hub is small: place it in one go at start-up */ }
        ProtocolState.get(server).markHubBuilt();
    }

    public static void toHub(MinecraftServer server, ServerPlayerEntity p) {
        ServerWorld w = FacilityDimension.get(server);
        if (w == null) return;
        BlockPos s = HubBuilder.SPAWN;
        p.teleport(w, s.getX() + 0.5 + (p.getRandom().nextFloat() - 0.5) * 4, s.getY(), s.getZ() + 0.5 + (p.getRandom().nextFloat() - 0.5) * 4, 0f, 0f);
        if (p.interactionManager.getGameMode() == GameMode.SPECTATOR && !ProtocolState.get(server).getPhase().isActive())
            p.changeGameMode(GameMode.SURVIVAL);
    }

    // ------------------------------------------------------------------ launch
    public static void launch(MinecraftServer server, ServerPlayerEntity initiator) {
        ProtocolState st = ProtocolState.get(server);
        ServerWorld w = FacilityDimension.get(server);
        if (w == null || initiator.getWorld().getRegistryKey() != FacilityDimension.KEY) { st.startExpedition(); return; }   // legacy manual maps
        if (st.getPhase().isActive() || stage != Stage.NONE) return;
        if (st.isDeliveryPending()) { initiator.sendMessage(Text.literal("§6[ЭЙДОС] Сначала сдайте образцы предыдущей экспедиции."), true); return; }

        passengers.clear();
        for (ServerPlayerEntity p : w.getPlayers()) if (!p.isSpectator() && cabinContains(p)) passengers.add(p.getUuid());
        if (passengers.isEmpty()) { initiator.sendMessage(Text.literal("§6[ЭЙДОС] Войдите в лифт: в кабине никого нет."), true); return; }

        st.startExpedition();
        FacilityProfile profile = st.getFacilityProfile();
        int slot = st.getExpeditionNumber() % 2;
        BlockPos origin = new BlockPos(1000 + slot * 400, 64, 0);
        level = LevelGenerator.generate(profile, new Random().nextLong(), origin);
        force(w, level.region, true);
        level.plan.begin();
        genTicks = 0;
        stage = Stage.GENERATING;
        closeDoors(w, HUB_DOORS);
        for (java.util.UUID id : passengers) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p != null) p.sendMessage(Text.literal("§6[ЭЙДОС] Двери закрываются. Спуск в комплекс «" + profile.displayName() + "»..."), false);
        }
    }

    private static boolean cabinContains(ServerPlayerEntity p) {
        return HubBuilder.CABIN.contains(p.getPos());
    }

    // ------------------------------------------------------------------ tick
    private static void tick(MinecraftServer server) {
        clock++;
        // tasks may schedule further tasks: run due ones from a snapshot
        List<Task> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (clock >= t.at) { it.remove(); due.add(t); }
        }
        for (Task t : due) t.run.run();
        ServerWorld w = FacilityDimension.get(server);
        if (w == null) return;
        if (stage == Stage.GENERATING && level != null) {
            genTicks++;
            boolean done = level.plan.step(w, 2500);
            if (genTicks % 12 == 0) {
                int pct = done ? 100 : (int) (level.plan.progress() * 100);
                for (java.util.UUID id : passengers) {
                    ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
                    if (p == null) continue;
                    p.sendMessage(Text.literal("§6СПУСК  §8| §7глубина " + (pct * 3) + " м"), true);
                    w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_IRON_GOLEM_STEP, SoundCategory.BLOCKS, 0.6f, 0.5f);
                }
            }
            if (done && genTicks >= 110) depart(server, w);
        }
        if (stage == Stage.ACTIVE && level != null) {
            ProtocolState st = ProtocolState.get(server);
            if (st.getPhase() == ExpeditionPhase.EXTRACTION && st.getExtractionTicks() == 60) closeDoors(w, level.exitDoors);
        }
        if (server.getTicks() % 40 == 0) hints(w);
    }

    private static void depart(MinecraftServer server, ServerWorld w) {
        ProtocolState st = ProtocolState.get(server);
        BlockPos s = level.entrySpawn;
        for (java.util.UUID id : passengers) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null) continue;
            p.teleport(w, s.getX() + 0.5 + (p.getRandom().nextFloat() - 0.5) * 2, s.getY(), s.getZ() + 0.5 + (p.getRandom().nextFloat() - 0.5) * 2, -90f, 0f);
            p.sendMessage(Text.literal("§6[ЭЙДОС] Прибытие. Сектор: " + ProtocolState.get(server).getFacilityProfile().displayName()), true);
        }
        st.beginExploration();
        stage = Stage.ACTIVE;
        LevelGenerator.Result lv = level;
        after(40, () -> openDoors(w, lv.entryDoors));
        openDoors(w, HUB_DOORS);
    }

    public static void onExtractionEnd(MinecraftServer server, ProtocolState st) {
        if (stage != Stage.ACTIVE || level == null) { st.completeExtraction(); LabSystem.onReturn(server, st); return; }
        ServerWorld lw = FacilityDimension.get(server);
        ServerWorld w = lw;
        for (ServerPlayerEntity p : new ArrayList<>(w.getPlayers())) {
            if (p.getX() < 500) continue;
            boolean inside = level.exitCabin.contains(p.getPos());
            if (!inside) {
                int lost = stripSamples(p);
                p.sendMessage(Text.literal("§c[ЭЙДОС] Вы не успели в лифт" + (lost > 0 ? ": образцы остались на объекте." : ".")), false);
            }
            backToHub(server, p);
        }
        cleanup(server);
        st.toPendingDelivery();
        openDoors(w, HUB_DOORS);
        restoreAll(server);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList())
            p.sendMessage(Text.literal("§6[ЭЙДОС] Лифт вернулся на базу. Сдайте образцы на терминале в кабине."), false);
    }

    public static void onWipe(MinecraftServer server) {
        if (stage == Stage.NONE) return;
        ServerWorld w = FacilityDimension.get(server);
        if (w != null) for (ServerPlayerEntity p : new ArrayList<>(w.getPlayers())) if (p.getX() > 500) backToHub(server, p);
        cleanup(server);
        restoreAll(server);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList())
            p.sendMessage(Text.literal("§4[ЭЙДОС] Команда потеряна. Экспедиция провалена."), false);
    }

    /** Fallen employees watched from the hub as spectators; after the run they are back on their feet. */
    private static void restoreAll(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.interactionManager.getGameMode() == GameMode.SPECTATOR) {
                p.changeGameMode(GameMode.SURVIVAL);
                if (p.getWorld().getRegistryKey() != FacilityDimension.KEY || p.getX() > 500) toHub(server, p);
            }
        }
    }

    private static void backToHub(MinecraftServer server, ServerPlayerEntity p) {
        ServerWorld w = FacilityDimension.get(server);
        BlockPos o = FacilityDimension.HUB_ORIGIN;
        p.teleport(w, o.getX() + 20.5 + p.getRandom().nextFloat() * 3, o.getY() + 1, o.getZ() - 1.5 + p.getRandom().nextFloat() * 3, 90f, 0f);
        p.changeGameMode(GameMode.SURVIVAL);
        if (!p.isAlive() || p.getHealth() < 1f) p.setHealth(p.getMaxHealth());
        p.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS);
    }

    private static int stripSamples(ServerPlayerEntity p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().size(); i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (!s.isEmpty() && ModItems.getSampleId(s.getItem()) != null) { n += s.getCount(); p.getInventory().setStack(i, ItemStack.EMPTY); }
        }
        return n;
    }

    private static void cleanup(MinecraftServer server) {
        ServerWorld w = FacilityDimension.get(server);
        if (w != null && level != null) {
            for (HostileEntity h : w.getEntitiesByClass(HostileEntity.class, level.region, BioAlertSystem::isBio)) h.discard();
            for (ItemEntity i : w.getEntitiesByClass(ItemEntity.class, level.region, e -> true)) i.discard();
            force(w, level.region, false);
        }
        level = null;
        stage = Stage.NONE;
        passengers.clear();
    }

    // ------------------------------------------------------------------ delivery
    public static void deliver(MinecraftServer server, ServerPlayerEntity p) {
        ProtocolState st = ProtocolState.get(server);
        if (!st.isDeliveryPending()) { p.sendMessage(Text.literal("§6[ЭЙДОС] Сдавать нечего."), true); return; }
        int items = st.collectPlayerInventories(server);
        st.settleDelivery();
        LabSystem.onReturn(server, st);
        String head = (st.isQuotaMet() ? "§aКВОТА ВЫПОЛНЕНА" : "§cКВОТА НЕ ВЫПОЛНЕНА") + " §7— сдано образцов: " + items + ", выручка $" + st.getLastPayout() + " из $" + st.getQuota();
        for (ServerPlayerEntity pl : server.getPlayerManager().getPlayerList()) {
            pl.sendMessage(Text.literal("§6[ЭЙДОС] " + head), false);
            if (!st.getContractResult().isEmpty()) pl.sendMessage(Text.literal("§7" + st.getContractResult()), false);
        }
    }

    // ------------------------------------------------------------------ doors
    private static void after(int ticks, Runnable r) { TASKS.add(new Task(clock + ticks, r)); }

    private static void setCols(ServerWorld w, List<List<BlockPos>> cols, int[] which, boolean closed) {
        for (int i : which) for (BlockPos p : cols.get(i))
            w.setBlockState(p, closed ? Blocks.IRON_BLOCK.getDefaultState() : Blocks.AIR.getDefaultState(), 2);
    }

    private static void closeDoors(ServerWorld w, LevelGenerator.Doors d) {
        if (d.columns.size() < 3) return;
        BlockPos c = d.columns.get(1).get(0);
        w.playSound(null, c, SoundEvents.BLOCK_PISTON_EXTEND, SoundCategory.BLOCKS, 1f, 0.7f);
        setCols(w, d.columns, new int[]{0, 2}, true);
        after(10, () -> { setCols(w, d.columns, new int[]{1}, true); w.playSound(null, c, SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 1f, 0.6f); });
    }

    private static void openDoors(ServerWorld w, LevelGenerator.Doors d) {
        if (d.columns.size() < 3) return;
        BlockPos c = d.columns.get(1).get(0);
        w.playSound(null, c, SoundEvents.BLOCK_IRON_DOOR_OPEN, SoundCategory.BLOCKS, 1f, 0.7f);
        setCols(w, d.columns, new int[]{1}, false);
        after(10, () -> { setCols(w, d.columns, new int[]{0, 2}, false); w.playSound(null, c, SoundEvents.BLOCK_PISTON_CONTRACT, SoundCategory.BLOCKS, 1f, 0.7f); });
    }

    // ------------------------------------------------------------------ misc
    private static void force(ServerWorld w, Box region, boolean on) {
        for (int cx = ((int) region.minX) >> 4; cx <= ((int) region.maxX) >> 4; cx++)
            for (int cz = ((int) region.minZ) >> 4; cz <= ((int) region.maxZ) >> 4; cz++)
                w.setChunkForced(cx, cz, on);
    }

    private static void hints(ServerWorld w) {
        for (ServerPlayerEntity p : w.getPlayers()) {
            if (p.getX() > 500) continue;
            if (HubBuilder.CABIN.contains(p.getPos()))
                p.sendMessage(Text.literal("§6ТЕРМИНАЛ ЛИФТА §8| §7выбор комплекса · арсенал · сдача образцов · запуск"), true);
            else if (HubBuilder.LAB_ZONE.contains(p.getPos()))
                p.sendMessage(Text.literal("§6ЛАБОРАТОРИЯ АНАЛИЗА §8| §7образец в руку, затем /base analyze"), true);
            else if (HubBuilder.QUARTERS_ZONE.contains(p.getPos()))
                p.sendMessage(Text.literal("§6ЖИЛОЙ СЕКТОР §8| §7/base stats — статистика сотрудников"), true);
            else if (HubBuilder.ARSENAL_ZONE.contains(p.getPos()))
                p.sendMessage(Text.literal("§6АРСЕНАЛ §8| §7терминал: оборудование и улучшения"), true);
        }
    }
}
