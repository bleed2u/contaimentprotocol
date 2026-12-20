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
    private CarrySystem() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(CarrySystem::tick);
    }

    private static boolean packed(ItemStack s) {
        return s.hasNbt() && s.getNbt().getBoolean("ContainmentPacked");
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) return;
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
            if (heavy > 0) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, Math.min(2, (heavy - 1) / 2), true, false));
            }
            if (unpackedCore) {
                for (HostileEntity h : p.getServerWorld().getEntitiesByClass(HostileEntity.class,
                        p.getBoundingBox().expand(22.0), BioAlertSystem::isBio)) {
                    if (h.getTarget() == null && p.getRandom().nextInt(6) == 0) h.setTarget(p);
                }
            }
            if (unpackedParasite && p.getRandom().nextInt(40) == 0) {
                p.damage(p.getServerWorld().getDamageSources().magic(), 1.0f);
                p.sendMessage(Text.literal("§c[ОБРАЗЕЦ] Паразит прогрызает обычную упаковку! Нужен усиленный контейнер."), true);
            }
        }
    }
}
