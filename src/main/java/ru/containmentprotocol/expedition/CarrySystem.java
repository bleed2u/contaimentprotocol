package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.entity.BioAlertSystem;
import ru.containmentprotocol.item.ModItems;

/**
 * "Физика добычи" from the design document: heavy samples slow their carrier, unpacked hazardous samples are
 * dangerous (a live parasite gnaws its way out, an infected core attracts organisms).
 */
public final class CarrySystem {
    private static final java.util.Map<java.util.UUID, Float> FALL = new java.util.HashMap<>();

    private CarrySystem() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(CarrySystem::tick);
    }

    private static boolean packed(ItemStack s) {
        return s.hasNbt() && s.getNbt().getBoolean("ContainmentPacked");
    }

    /** Fragile samples (blood, organ, live parasite) can break when their carrier lands from a fall. */
    private static void fragile(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            float prev = FALL.getOrDefault(p.getUuid(), 0f);
            if (p.isOnGround()) {
                if (prev > 3.5f && !packedAll(p)) breakOne(p);
                FALL.remove(p.getUuid());
            } else if (p.fallDistance > prev) FALL.put(p.getUuid(), p.fallDistance);
        }
    }

    private static boolean packedAll(ServerPlayerEntity p) { return false; }

    private static void breakOne(ServerPlayerEntity p) {
        for (int i = 0; i < p.getInventory().size(); i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.isEmpty() || packed(s)) continue;
            if (s.isOf(ModItems.SAMPLE_BLOOD) || s.isOf(ModItems.SAMPLE_ORGAN) || s.isOf(ModItems.SAMPLE_PARASITE)) {
                s.decrement(1);
                p.sendMessage(Text.literal("§c[ЭЙДОС] Хрупкий образец разбился при падении. Используйте усиленный контейнер."), true);
                p.getWorld().playSound(null, p.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_GLASS_BREAK, net.minecraft.sound.SoundCategory.PLAYERS, 1f, 0.9f);
                return;
            }
        }
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) {
            if (ProtocolState.get(server).getPhase() == ExpeditionPhase.EXPLORATION || ProtocolState.get(server).getPhase() == ExpeditionPhase.EXTRACTION) fragile(server);
            return;
        }
        ProtocolState state = ProtocolState.get(server);
        if (state.getPhase() != ExpeditionPhase.EXPLORATION && state.getPhase() != ExpeditionPhase.EXTRACTION) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            int heavy = 0;
            boolean unpackedCore = false, unpackedParasite = false;
            for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack s = p.getInventory().getStack(i);
                if (s.isEmpty()) continue;
                if (s.isOf(ModItems.SAMPLE_REACTOR)) heavy += 2 * s.getCount();
                else if (s.isOf(ModItems.SAMPLE_PRIMARY_CULTURE)) heavy += s.getCount();
                else if (s.isOf(ModItems.SAMPLE_ORGAN)) heavy += (s.getCount() + 1) / 2;
                else if (s.isOf(ModItems.SAMPLE_INFECTED_CORE)) { heavy += s.getCount(); if (!packed(s)) unpackedCore = true; }
                else if (s.isOf(ModItems.SAMPLE_PARASITE) && !packed(s)) unpackedParasite = true;
            }
            int slow = Math.min(2, (heavy - 1) / 2) - ProtocolState.get(server).upgradeLevel("carry");
            if (heavy > 0 && slow >= 0) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, slow, true, false));
            }
            if (unpackedCore) {
                for (HostileEntity h : p.getServerWorld().getEntitiesByClass(HostileEntity.class,
                        p.getBoundingBox().expand(22.0), BioAlertSystem::isBio)) {
                    if (p.getRandom().nextInt(6) == 0) { if (h instanceof ru.containmentprotocol.entity.BioBase b) b.alertTo(p.getPos()); else if (h.getTarget() == null) h.setTarget(p); }
                }
            }
            if (unpackedParasite && p.getRandom().nextInt(40) == 0) {
                p.damage(p.getServerWorld().getDamageSources().magic(), 1.0f);
                ;
            }
        }
    }
}
