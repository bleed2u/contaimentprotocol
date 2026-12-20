package ru.containmentprotocol.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import ru.containmentprotocol.expedition.DownedPlayerAvoidance;
import ru.containmentprotocol.expedition.NoiseLureSystem;

public class Bio02Entity extends ZombieEntity {
    private int mimicCooldown = 80;

    public Bio02Entity(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
        setCanPickUpLoot(false);
    }

    @Override
    protected boolean burnsInDaylight() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && isAlive() && age % 10 == 0) {
            PlayerEntity isolated = getWorld().getPlayers().stream()
                    .filter(p -> p.isAlive() && !p.isSpectator() && !DownedPlayerAvoidance.shouldAvoid(this, p))
                    .filter(p -> p.squaredDistanceTo(this) <= 32.0 * 32.0)
                    .filter(p -> getWorld().getPlayers().stream()
                            .noneMatch(other -> other != p && other.isAlive() && !other.isSpectator()
                                    && other.squaredDistanceTo(p) < 12.0 * 12.0))
                    .min((a, b) -> Double.compare(squaredDistanceTo(a), squaredDistanceTo(b)))
                    .orElse(null);

            if (isolated == null) {
                setTarget(null);
            } else {
                setTarget(isolated);
                if (--mimicCooldown <= 0) {
                    BlockPos soundPos = isolated.getBlockPos().add(
                            getWorld().random.nextBetween(-5, 5), 0,
                            getWorld().random.nextBetween(-5, 5));
                    getWorld().playSound(null, soundPos, SoundEvents.ENTITY_PLAYER_HURT,
                            SoundCategory.HOSTILE, 0.75f, 0.85f + getWorld().random.nextFloat() * 0.3f);
                    // A false radio call in a teammate's name. It never contains the expedition code word:
                    // a real teammate can be verified by asking for it.
                    PlayerEntity victim = isolated;
                    PlayerEntity fake = getWorld().getPlayers().stream()
                            .filter(o -> o != victim && o.isAlive() && !o.isSpectator()).findAny().orElse(null);
                    if (fake != null && victim instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                        String[] lines = {"Я нашёл проход, идите сюда.", "Здесь безопасно. Быстрее.", "Помогите, я ранен!", "Кто-нибудь слышит? Я у выхода.", "Отойди от группы, я кое-что нашёл."};
                        sp.sendMessage(net.minecraft.text.Text.literal("§8[РАЦИЯ] §7<" + fake.getName().getString() + "> "
                                + lines[getWorld().random.nextInt(lines.length)]), false);
                    }
                    mimicCooldown = 100 + getWorld().random.nextInt(100);
                }
            }
        }
        DownedPlayerAvoidance.tick(this);
        NoiseLureSystem.redirect(this);
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (DownedPlayerAvoidance.shouldAvoid(this, target)) return false;
        return super.tryAttack(target);
    }
}
