package ru.containmentprotocol.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * BIO-02 "Эхо". Imitates voices, false radio calls and footsteps behind the player, lures isolated employees away
 * from the group and only attacks the ones who are alone.
 */
public class Bio02Entity extends BioBase {
    public static final int HIDE = 0, MIMIC = 1, LURE = 2, HUNT = 3;
    private static final String[] LINES = {"Я нашёл проход, идите сюда.", "Здесь безопасно. Быстрее.",
            "Помогите, я ранен!", "Кто-нибудь слышит? Я у выхода.", "Отойди от группы, я кое-что нашёл."};
    private int mimicCooldown = 80;
    private int lures;

    public Bio02Entity(EntityType<? extends ZombieEntity> type, World world) { super(type, world); }

    private boolean isolated(PlayerEntity p) {
        for (PlayerEntity o : getWorld().getPlayers())
            if (o != p && o.isAlive() && !o.isSpectator() && o.squaredDistanceTo(p) < 12.0 * 12.0) return false;
        return true;
    }

    @Override
    protected void brain() {
        PlayerEntity near = nearestEmployee(34.0);
        if (near == null) { setBioState(HIDE); getNavigation().stop(); lures = 0; return; }
        boolean alone = isolated(near);
        if (!alone) {
            // A group is too risky: stay out of sight and only whisper.
            setBioState(HIDE);
            lures = 0;
            if (squaredDistanceTo(near) < 14.0 * 14.0) fleeFrom(near.getPos(), 1.1); else getNavigation().stop();
            if (--mimicCooldown <= 0) { mimicFootsteps(near); mimicCooldown = 160 + random.nextInt(120); }
            return;
        }

        if (lures >= 3) {
            setBioState(HUNT);
            goTo(near.getPos(), 1.5);
            meleeIfClose(near, 2.2, 20);
            return;
        }
        if (--mimicCooldown <= 0) {
            setBioState(MIMIC);
            mimic(near);
            lures++;
            mimicCooldown = 90 + random.nextInt(90);
        } else if (stateTicks > 30) setBioState(LURE);

        // Draw the victim onwards: keep ~9 blocks away and out of the line of sight.
        double d = Math.sqrt(squaredDistanceTo(near));
        if (d < 8.0) fleeFrom(near.getPos(), 1.05);
        else if (d > 13.0) goTo(near.getPos(), 0.9);
        else getNavigation().stop();
    }

    private void fleeFrom(Vec3d threat, double speed) {
        Vec3d away = getPos().subtract(threat).multiply(1, 0, 1);
        if (away.lengthSquared() < 0.01) return;
        Vec3d goal = getPos().add(away.normalize().multiply(8));
        goTo(goal, speed);
    }

    private void mimic(PlayerEntity victim) {
        int kind = random.nextInt(3);
        if (kind == 0) mimicFootsteps(victim);
        else if (kind == 1) {
            BlockPos at = victim.getBlockPos().add(random.nextBetween(-5, 5), 0, random.nextBetween(-5, 5));
            getWorld().playSound(null, at, SoundEvents.ENTITY_PLAYER_HURT, SoundCategory.HOSTILE, 0.75f, 0.85f + random.nextFloat() * 0.3f);
        } else {
            PlayerEntity fake = null;
            for (PlayerEntity o : getWorld().getPlayers()) if (o != victim && o.isAlive() && !o.isSpectator()) { fake = o; break; }
            // The false call never contains the expedition code word: a real teammate can be verified by asking for it.
            if (fake != null && victim instanceof ServerPlayerEntity sp)
                sp.sendMessage(Text.literal("§8[РАЦИЯ] §7<" + fake.getName().getString() + "> " + LINES[random.nextInt(LINES.length)]), false);
            else mimicFootsteps(victim);
        }
    }

    private void mimicFootsteps(PlayerEntity victim) {
        Vec3d back = victim.getPos().subtract(victim.getRotationVec(1f).multiply(1, 0, 1).normalize().multiply(3.5));
        BlockPos at = BlockPos.ofFloored(back);
        getWorld().playSound(null, at, SoundEvents.BLOCK_STONE_STEP, SoundCategory.PLAYERS, 1.0f, 0.9f + random.nextFloat() * 0.2f);
    }
}
