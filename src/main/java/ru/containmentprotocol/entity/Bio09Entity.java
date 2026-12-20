package ru.containmentprotocol.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import ru.containmentprotocol.block.FacilityPowerSwitchBlock;
import ru.containmentprotocol.block.ModBlocks;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.item.ModItems;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * BIO-09 «ПЕРВОИСТОЧНИК» — the final boss. It never moves; the fight is a multi-stage puzzle:
 * <ol>
 *   <li>The organism is shielded while any facility power relay (power switch block) near it is energised.</li>
 *   <li>Switching all relays off exposes the core; the organism fights back with lashes, blackouts,
 *       parasites and biomass that seals passages.</li>
 *   <li>At 66% and 33% health it re-energises the relays and regenerates, forcing the team to repeat the cycle.</li>
 * </ol>
 */
public class Bio09Entity extends HostileEntity {
    public static final int RELAY_RADIUS = 40;
    private static final int MAX_BLOCKS = 14;

    private final ServerBossBar bossBar = new ServerBossBar(Text.literal("§4ПЕРВОИСТОЧНИК"),
            BossBar.Color.RED, BossBar.Style.NOTCHED_10);
    private final Deque<BlockPos> sealed = new ArrayDeque<>();
    private int lashTimer = 100;
    private int blackoutTimer = 500;
    private int spawnTimer = 200;
    private int sealTimer = 300;
    private int relaysTotal;
    private int relaysPowered;
    private boolean shielded = true;
    private int rearmStage;

    public Bio09Entity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        setAiDisabled(true);
        setPersistent();
        experiencePoints = 100;
    }

    @Override
    protected void initGoals() { }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public void takeKnockback(double strength, double x, double z) { }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) { return false; }

    public boolean isShielded() { return shielded; }
    public int getRelaysPowered() { return relaysPowered; }
    public int getRelaysTotal() { return relaysTotal; }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (shielded && !source.isOf(DamageTypes.GENERIC_KILL)) {
            if (!getWorld().isClient && age % 10 == 0) {
                getWorld().playSound(null, getBlockPos(), SoundEvents.BLOCK_ANVIL_LAND,
                        SoundCategory.HOSTILE, 0.4f, 1.6f);
            }
            return false;
        }
        return super.damage(source, amount);
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(getWorld() instanceof ServerWorld world) || !isAlive()) return;
        setAiDisabled(true);
        setVelocity(Vec3d.ZERO);
        bossBar.setPercent(getHealth() / getMaxHealth());
        bossBar.setName(Text.literal(shielded
                ? "§4ПЕРВОИСТОЧНИК §8| §6ЗАЩИЩЁН: реле питания " + relaysPowered + "/" + relaysTotal
                : "§4ПЕРВОИСТОЧНИК §8| §aЯДРО ОТКРЫТО"));
        setAttacking(lashTimer < 12);

        if (age % 40 == 0) scanRelays(world);
        checkRearm(world);

        List<ServerPlayerEntity> nearby = world.getPlayers(p -> p.isAlive() && !p.isSpectator()
                && p.squaredDistanceTo(this) <= 40.0 * 40.0);
        if (nearby.isEmpty()) return;

        if (--lashTimer <= 0) { lash(world); lashTimer = 70 + random.nextInt(60); }
        if (--spawnTimer <= 0) { spawnParasites(world, shielded ? 2 : 3); spawnTimer = 240 + random.nextInt(120); }
        if (--blackoutTimer <= 0) { blackout(world, nearby); blackoutTimer = 520 + random.nextInt(260); }
        if (--sealTimer <= 0) { sealPassage(world, nearby); sealTimer = 260 + random.nextInt(160); }

        if (age % 20 == 0) {
            world.spawnParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 2.5, getZ(), 6, 1.6, 1.8, 1.6, 0.01);
        }
    }

    /** Called when a player activates field equipment nearby; the organism reacts. */
    public static void onEquipmentActivated(World world, PlayerEntity player) {
        if (world.isClient) return;
        for (Bio09Entity boss : world.getEntitiesByClass(Bio09Entity.class,
                player.getBoundingBox().expand(40.0), Bio09Entity::isAlive)) {
            boss.lashTimer = Math.min(boss.lashTimer, 12);
        }
    }

    private void scanRelays(ServerWorld world) {
        int total = 0, powered = 0;
        BlockPos c = getBlockPos();
        for (BlockPos p : BlockPos.iterate(c.add(-RELAY_RADIUS, -10, -RELAY_RADIUS), c.add(RELAY_RADIUS, 10, RELAY_RADIUS))) {
            if (!world.isChunkLoaded(p)) continue;
            BlockState s = world.getBlockState(p);
            if (s.isOf(ModBlocks.FACILITY_POWER_SWITCH)) {
                total++;
                if (s.get(FacilityPowerSwitchBlock.POWERED)) powered++;
            }
        }
        relaysTotal = total;
        relaysPowered = powered;
        boolean wasShielded = shielded;
        shielded = total > 0 && powered > 0;
        if (wasShielded && !shielded) {
            world.getServer().getPlayerManager().broadcast(Text.literal(
                    "§a[ПЕРВОИСТОЧНИК] Питание защитного контура отключено. Ядро открыто — атакуйте!"), false);
            world.playSound(null, getBlockPos(), SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.HOSTILE, 2.0f, 0.5f);
        }
    }

    private void checkRearm(ServerWorld world) {
        float frac = getHealth() / getMaxHealth();
        if ((rearmStage == 0 && frac < 0.66f) || (rearmStage == 1 && frac < 0.33f)) {
            rearmStage++;
            BlockPos c = getBlockPos();
            for (BlockPos p : BlockPos.iterate(c.add(-RELAY_RADIUS, -10, -RELAY_RADIUS), c.add(RELAY_RADIUS, 10, RELAY_RADIUS))) {
                if (!world.isChunkLoaded(p)) continue;
                BlockState s = world.getBlockState(p);
                if (s.isOf(ModBlocks.FACILITY_POWER_SWITCH) && !s.get(FacilityPowerSwitchBlock.POWERED)) {
                    world.setBlockState(p, s.with(FacilityPowerSwitchBlock.POWERED, true), 3);
                }
            }
            heal(getMaxHealth() * 0.12f);
            shielded = true;
            spawnParasites(world, 4);
            world.getServer().getPlayerManager().broadcast(Text.literal(
                    "§4[ПЕРВОИСТОЧНИК] Организм восстанавливает защитный контур и регенерирует! Отключите реле снова."), false);
            world.playSound(null, getBlockPos(), SoundEvents.ENTITY_WARDEN_ROAR, SoundCategory.HOSTILE, 3.0f, 0.6f);
        }
    }

    private void lash(ServerWorld world) {
        boolean hit = false;
        for (ServerPlayerEntity p : world.getPlayers(pl -> pl.isAlive() && !pl.isSpectator()
                && pl.squaredDistanceTo(this) <= 11.0 * 11.0)) {
            p.damage(world.getDamageSources().mobAttack(this), 7.0f);
            Vec3d push = p.getPos().subtract(getPos()).normalize().multiply(1.1);
            p.addVelocity(push.x, 0.45, push.z);
            p.velocityModified = true;
            hit = true;
        }
        world.playSound(null, getBlockPos(), hit ? SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT : SoundEvents.ENTITY_WARDEN_TENDRIL_CLICKS,
                SoundCategory.HOSTILE, 2.5f, 0.7f);
        world.spawnParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.2, getZ(), 6, 3.0, 0.4, 3.0, 0.0);
    }

    private void spawnParasites(ServerWorld world, int count) {
        long active = world.getEntitiesByClass(BioParasiteEntity.class, getBoundingBox().expand(30.0), Entity_isAlive()).size();
        if (active > 10) return;
        for (int i = 0; i < count; i++) {
            for (int attempt = 0; attempt < 10; attempt++) {
                BlockPos pos = getBlockPos().add(random.nextBetween(-9, 9), 0, random.nextBetween(-9, 9));
                if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                        || !world.getBlockState(pos).isAir() || !world.getBlockState(pos.up()).isAir()) continue;
                BioParasiteEntity parasite = ModEntities.BIO_PARASITE.create(world);
                if (parasite == null) break;
                parasite.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360f, 0f);
                world.spawnEntity(parasite);
                break;
            }
        }
    }

    private static java.util.function.Predicate<BioParasiteEntity> Entity_isAlive() { return e -> e.isAlive(); }

    private void blackout(ServerWorld world, List<ServerPlayerEntity> players) {
        for (ServerPlayerEntity p : players) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 140, 0, true, false));
            p.sendMessage(Text.literal("§8[ПЕРВОИСТОЧНИК] Свет гаснет..."), true);
        }
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 3.0f, 0.5f);
    }

    private void sealPassage(ServerWorld world, List<ServerPlayerEntity> players) {
        ServerPlayerEntity target = players.get(random.nextInt(players.size()));
        for (int attempt = 0; attempt < 12; attempt++) {
            BlockPos pos = target.getBlockPos().add(random.nextBetween(-8, 8), 0, random.nextBetween(-8, 8));
            if (pos.getSquaredDistance(target.getBlockPos()) < 16
                    || !world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                    || !world.getBlockState(pos).isAir() || !world.getBlockState(pos.up()).isAir()) continue;
            Box box = new Box(pos);
            if (!world.getEntitiesByClass(net.minecraft.entity.LivingEntity.class, box, e -> true).isEmpty()) continue;
            world.setBlockState(pos, ModBlocks.BIOMASS_GROWTH.getDefaultState(), 3);
            world.setBlockState(pos.up(), ModBlocks.BIOMASS_GROWTH.getDefaultState(), 3);
            sealed.addLast(pos);
            if (sealed.size() > MAX_BLOCKS) clearSealed(world, 1);
            return;
        }
    }

    private void clearSealed(ServerWorld world, int count) {
        for (int i = 0; i < count && !sealed.isEmpty(); i++) {
            BlockPos pos = sealed.pollFirst();
            if (world.getBlockState(pos).isOf(ModBlocks.BIOMASS_GROWTH)) world.setBlockState(pos, net.minecraft.block.Blocks.AIR.getDefaultState(), 3);
            if (world.getBlockState(pos.up()).isOf(ModBlocks.BIOMASS_GROWTH)) world.setBlockState(pos.up(), net.minecraft.block.Blocks.AIR.getDefaultState(), 3);
        }
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!(getWorld() instanceof ServerWorld world)) return;
        clearSealed(world, sealed.size());
        bossBar.clearPlayers();
        ItemStack core = new ItemStack(ModItems.SAMPLE_PRIMARY_CULTURE, 3);
        core.setCustomName(Text.literal("§dЦентральное ядро Первичной культуры"));
        dropStack(core);
        ProtocolState state = ProtocolState.get(world.getServer());
        state.setBossDefeated(true);
        world.getServer().getPlayerManager().broadcast(Text.literal(
                "§d[ПЕРВОИСТОЧНИК] Организм пал. Ядро извлечено. Решите судьбу Первичной культуры: "
                        + "§f/ending purge §7(очистка)§f, /ending preserve §7(сохранение)§f, /ending spread §7(распространение)"), false);
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_WARDEN_DEATH, SoundCategory.HOSTILE, 3.0f, 0.5f);
    }

    @Override
    public void remove(RemovalReason reason) {
        bossBar.clearPlayers();
        super.remove(reason);
    }
}
