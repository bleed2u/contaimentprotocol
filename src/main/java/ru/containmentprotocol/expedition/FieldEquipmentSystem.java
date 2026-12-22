package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import ru.containmentprotocol.entity.Bio01Entity;
import ru.containmentprotocol.entity.Bio02Entity;
import ru.containmentprotocol.entity.Bio03Entity;
import ru.containmentprotocol.entity.BioAlertSystem;
import ru.containmentprotocol.item.ModItems;

import java.util.List;

public final class FieldEquipmentSystem {
    private FieldEquipmentSystem() {}

    /** Equipment is now used through {@link ru.containmentprotocol.item.TimedUseItem}; nothing to register. */
    public static void register() {}

    // ---- medkit (3 s)
    public static boolean canMedkit(World w, PlayerEntity p, ItemStack s) {
        return p.getHealth() < p.getMaxHealth();
    }

    public static void useMedkit(World w, LivingEntity user, ItemStack stack) {
        user.heal(8.0f);
        stack.decrement(1);
        w.playSound(null, user.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                net.minecraft.sound.SoundCategory.PLAYERS, 0.9f, 1.2f);
    }

    // ---- reinforced container (2 s)
    private static ItemStack unpacked(PlayerEntity p) {
        for (int i = 0; i < p.getInventory().size(); i++) {
            ItemStack cand = p.getInventory().getStack(i);
            if ((cand.isOf(ModItems.SAMPLE_PARASITE) || cand.isOf(ModItems.SAMPLE_INFECTED_CORE))
                    && !(cand.hasNbt() && cand.getNbt().getBoolean("ContainmentPacked"))) return cand;
        }
        return ItemStack.EMPTY;
    }

    public static boolean canPack(World w, PlayerEntity p, ItemStack s) { return !unpacked(p).isEmpty(); }

    public static void usePack(World w, LivingEntity user, ItemStack stack) {
        if (!(user instanceof PlayerEntity p)) return;
        ItemStack sample = unpacked(p);
        if (sample.isEmpty()) return;
        sample.getOrCreateNbt().putBoolean("ContainmentPacked", true);
        sample.setCustomName(Text.literal("§6Запечатанный " + (sample.isOf(ModItems.SAMPLE_PARASITE) ? "паразит" : "заражённое ядро")));
        stack.decrement(1);
        w.playSound(null, user.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_IRON_DOOR_CLOSE,
                net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 1.3f);
    }

    // ---- motion detector (1.25 s)
    public static boolean canScan(World w, PlayerEntity p, ItemStack s) {
        return !p.getItemCooldownManager().isCoolingDown(ModItems.MOTION_DETECTOR);
    }

    public static void useScan(World world, LivingEntity user, ItemStack stack) {
        if (!(user instanceof ServerPlayerEntity player)) return;
        player.getItemCooldownManager().set(ModItems.MOTION_DETECTOR, 100);
        ru.containmentprotocol.entity.Bio09Entity.onEquipmentActivated(world, player);
        Box area = player.getBoundingBox().expand(24.0);
        List<HostileEntity> contacts = world.getEntitiesByClass(HostileEntity.class, area, FieldEquipmentSystem::isBio);
        for (HostileEntity c : contacts) if (c instanceof ru.containmentprotocol.entity.Bio08Entity carrier) carrier.reveal(120);
        world.playSound(null, player.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),
                net.minecraft.sound.SoundCategory.PLAYERS, 0.6f, contacts.isEmpty() ? 1.7f : 0.6f);
    }

    // ---- suppression device (1 s aim, then fires at the organism in front)
    public static void useSuppression(World world, LivingEntity user, ItemStack stack) {
        net.minecraft.util.math.Vec3d eye = user.getEyePos(), look = user.getRotationVec(1f);
        HostileEntity best = null;
        double bd = 36.0;
        for (HostileEntity h : world.getEntitiesByClass(HostileEntity.class, user.getBoundingBox().expand(6.0), FieldEquipmentSystem::isBio)) {
            net.minecraft.util.math.Vec3d to = h.getPos().add(0, h.getHeight() / 2, 0).subtract(eye);
            double d = to.lengthSquared();
            if (d < bd && to.normalize().dotProduct(look) > 0.9) { bd = d; best = h; }
        }
        if (best == null) return;
        best.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 4));
        best.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 1));
        stack.decrement(1);
        world.playSound(null, best.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_BEACON_DEACTIVATE,
                net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 0.7f);
    }

    public static boolean isWearingProtectiveMask(net.minecraft.entity.LivingEntity entity) {
        return entity.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.PROTECTIVE_MASK);
    }

    private static boolean isBio(HostileEntity entity) {
        return BioAlertSystem.isBio(entity);
    }
}
