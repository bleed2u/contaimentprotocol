package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.EquipmentSlot;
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

    public static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (stack.isOf(ModItems.REINFORCED_CONTAINER)) {
                if (world.isClient) return TypedActionResult.success(stack, true);
                ItemStack sample = ItemStack.EMPTY;
                for (int i = 0; i < player.getInventory().size() && sample.isEmpty(); i++) {
                    ItemStack cand = player.getInventory().getStack(i);
                    if ((cand.isOf(ModItems.SAMPLE_PARASITE) || cand.isOf(ModItems.SAMPLE_INFECTED_CORE))
                            && !(cand.hasNbt() && cand.getNbt().getBoolean("ContainmentPacked"))) sample = cand;
                }
                if (!sample.isEmpty()) {
                    sample.getOrCreateNbt().putBoolean("ContainmentPacked", true);
                    sample.setCustomName(Text.literal("§bЗапечатанный " + (sample.isOf(ModItems.SAMPLE_PARASITE) ? "паразит" : "заражённое ядро")));
                    stack.decrement(1);
                    player.sendMessage(Text.literal("§a[КОНТЕЙНЕР] Опасный образец герметично упакован."), true);
                } else {
                    player.sendMessage(Text.literal("§7[КОНТЕЙНЕР] В рюкзаке нет неупакованного паразита или заражённого ядра."), true);
                }
                return TypedActionResult.success(stack, world.isClient);
            }
            if (stack.isOf(ModItems.MEDKIT)) {
                if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
                    float before = player.getHealth();
                    player.heal(8.0f);
                    if (player.getHealth() > before) {
                        stack.decrement(1);
                        serverPlayer.sendMessage(Text.literal("§a[МЕДИЦИНА] Аптечка использована. Восстановлено здоровье."), true);
                    } else {
                        serverPlayer.sendMessage(Text.literal("§7[МЕДИЦИНА] Здоровье уже полностью восстановлено."), true);
                    }
                }
                return TypedActionResult.success(stack, world.isClient);
            }
            if (stack.isOf(ModItems.MOTION_DETECTOR)) {
                if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
                    if (player.getItemCooldownManager().isCoolingDown(ModItems.MOTION_DETECTOR)) {
                        serverPlayer.sendMessage(Text.literal("§7[ДАТЧИК] Сенсор перезаряжается."), true);
                        return TypedActionResult.fail(stack);
                    }
                    player.getItemCooldownManager().set(ModItems.MOTION_DETECTOR, 100);
                    ru.containmentprotocol.entity.Bio09Entity.onEquipmentActivated(world, player);
                    Box area = player.getBoundingBox().expand(24.0);
                    List<HostileEntity> contacts = world.getEntitiesByClass(HostileEntity.class, area,
                            FieldEquipmentSystem::isBio);
                    if (contacts.isEmpty()) {
                        serverPlayer.sendMessage(Text.literal("§a[ДАТЧИК] Движение не обнаружено в радиусе 24 блоков."), true);
                    } else {
                        double nearest = contacts.stream().mapToDouble(player::squaredDistanceTo).min().orElse(0);
                        serverPlayer.sendMessage(Text.literal("§c[ДАТЧИК] BIO-контакты: " + contacts.size()
                                + " | ближайший: " + String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(nearest))
                                + " блоков."), true);
                    }
                    world.playSound(null, player.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),
                            net.minecraft.sound.SoundCategory.PLAYERS, 0.6f, contacts.isEmpty() ? 1.7f : 0.6f);
                }
                return TypedActionResult.success(stack, world.isClient);
            }
            return TypedActionResult.pass(stack);
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(ModItems.SUPPRESSION_DEVICE) || !(entity instanceof HostileEntity hostile)
                    || !isBio(hostile)) return ActionResult.PASS;
            if (world.isClient) return ActionResult.SUCCESS;
            hostile.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 4));
            hostile.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 1));
            stack.decrement(1);
            player.sendMessage(Text.literal("§b[ПОДАВЛЕНИЕ] Биологический объект временно обездвижен."), true);
            world.playSound(null, entity.getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_BEACON_DEACTIVATE,
                    net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 0.7f);
            return ActionResult.SUCCESS;
        });
    }

    public static boolean isWearingProtectiveMask(net.minecraft.entity.LivingEntity entity) {
        return entity.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.PROTECTIVE_MASK);
    }

    private static boolean isBio(HostileEntity entity) {
        return BioAlertSystem.isBio(entity);
    }
}
