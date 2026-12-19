package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.item.ModItems;

public final class FacilityAccessSystem {
    private FacilityAccessSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;
            BlockPos clicked = hit.getBlockPos();
            BlockState clickedState = world.getBlockState(clicked);
            if (!(clickedState.getBlock() instanceof DoorBlock)) return ActionResult.PASS;

            BlockPos lower = clickedState.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER
                    ? clicked.down() : clicked;
            BlockPos upper = lower.up();
            ProtocolState state = ProtocolState.get(serverPlayer.getServer());
            int required = Math.max(state.getDoorAccessLevel(lower.asLong()),
                    state.getDoorAccessLevel(upper.asLong()));
            if (required <= 0) return ActionResult.PASS;

            if (state.isFacilityLockdown()) {
                BlockState lockedLower = world.getBlockState(lower);
                if (lockedLower.getBlock() instanceof DoorBlock && lockedLower.get(DoorBlock.OPEN)) {
                    world.setBlockState(lower, lockedLower.with(DoorBlock.OPEN, false), 3);
                }
                BlockState lockedUpper = world.getBlockState(upper);
                if (lockedUpper.getBlock() instanceof DoorBlock && lockedUpper.get(DoorBlock.OPEN)) {
                    world.setBlockState(upper, lockedUpper.with(DoorBlock.OPEN, false), 3);
                }
                serverPlayer.sendMessage(Text.literal("§4[ACCESS DENIED] КОМПЛЕКС ЗАБЛОКИРОВАН. Доступ временно запрещён."), true);
                world.playSound(null, clicked, net.minecraft.sound.SoundEvents.BLOCK_IRON_DOOR_CLOSE,
                        net.minecraft.sound.SoundCategory.BLOCKS, 0.6f, 0.55f);
                return ActionResult.FAIL;
            }

            if (!state.isFacilityPowerOnline()) {
                serverPlayer.sendMessage(Text.literal("§4[ACCESS DENIED] Нет питания. Электронный замок не отвечает."), true);
                return ActionResult.FAIL;
            }

            int cardLevel = getCardLevel(serverPlayer);
            if (cardLevel < required) {
                serverPlayer.sendMessage(Text.literal("§c[ACCESS DENIED] Требуется карта доступа уровня "
                        + required + ". Ваш уровень: " + (cardLevel == 0 ? "нет карты" : cardLevel) + "."), true);
                world.playSound(null, clicked, net.minecraft.sound.SoundEvents.BLOCK_IRON_DOOR_CLOSE,
                        net.minecraft.sound.SoundCategory.BLOCKS, 0.5f, 0.7f);
                return ActionResult.FAIL;
            }

            BlockState lowerState = world.getBlockState(lower);
            if (!(lowerState.getBlock() instanceof DoorBlock)) return ActionResult.FAIL;
            BlockState upperState = world.getBlockState(upper);
            boolean hasUpperHalf = upperState.getBlock() instanceof DoorBlock
                    && upperState.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER;

            // If the two halves got out of sync, prefer opening and synchronize both.
            // Close only when both halves already report OPEN.
            boolean opening = !(lowerState.get(DoorBlock.OPEN)
                    && (!hasUpperHalf || upperState.get(DoorBlock.OPEN)));

            world.setBlockState(lower, lowerState.with(DoorBlock.OPEN, opening), 3);
            if (hasUpperHalf) {
                world.setBlockState(upper, upperState.with(DoorBlock.OPEN, opening), 3);
            }
            world.playSound(null, clicked, opening ? net.minecraft.sound.SoundEvents.BLOCK_IRON_DOOR_OPEN
                            : net.minecraft.sound.SoundEvents.BLOCK_IRON_DOOR_CLOSE,
                    net.minecraft.sound.SoundCategory.BLOCKS, 1.0f, 1.0f);
            ((ServerWorld) world).spawnParticles(ParticleTypes.ELECTRIC_SPARK,
                    clicked.getX() + 0.5, clicked.getY() + 1.0, clicked.getZ() + 0.5,
                    6, 0.15, 0.2, 0.15, 0.01);
            serverPlayer.sendMessage(Text.literal(opening
                    ? "§a[ACCESS GRANTED] Дверь открыта. Уровень карты: " + cardLevel
                    : "§7[ACCESS] Дверь закрыта."), true);
            return ActionResult.SUCCESS;
        });
    }

    private static int getCardLevel(ServerPlayerEntity player) {
        if (has(player, ModItems.ACCESS_CARD_3)) return 3;
        if (has(player, ModItems.ACCESS_CARD_2)) return 2;
        if (has(player, ModItems.ACCESS_CARD_1)) return 1;
        return 0;
    }

    private static boolean has(ServerPlayerEntity player, Item item) {
        if (player.getMainHandStack().isOf(item) || player.getOffHandStack().isOf(item)) return true;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            if (player.getInventory().getStack(slot).isOf(item)) return true;
        }
        return false;
    }
}
