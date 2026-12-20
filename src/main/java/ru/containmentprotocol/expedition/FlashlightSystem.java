package ru.containmentprotocol.expedition;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import ru.containmentprotocol.item.ModItems;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Flashlight: right click toggles it. While on, it lights the spot the employee is looking at (a temporary
 * invisible light block), drains the battery once per second and flickers when nearly empty.
 */
public final class FlashlightSystem {
    private static final Map<UUID, BlockPos> LIGHTS = new HashMap<>();
    private static final Map<UUID, Integer> LIGHT_WORLD_TICK = new HashMap<>();

    private FlashlightSystem() {}

    public static boolean isOn(ItemStack stack) {
        return stack.isOf(ModItems.FLASHLIGHT) && stack.hasNbt() && stack.getNbt().getBoolean("On");
    }

    public static int charge(ItemStack stack) {
        return stack.getMaxDamage() - stack.getDamage();
    }

    public static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(ModItems.FLASHLIGHT)) return TypedActionResult.pass(stack);
            if (world.isClient) return TypedActionResult.success(stack, true);
            NbtCompound nbt = stack.getOrCreateNbt();
            boolean next = !nbt.getBoolean("On");
            if (next && charge(stack) <= 0) {
                player.sendMessage(Text.literal("§c[ФОНАРЬ] Батарея разряжена."), true);
                return TypedActionResult.fail(stack);
            }
            nbt.putBoolean("On", next);
            world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS, 0.6f, next ? 1.5f : 1.1f);
            return TypedActionResult.success(stack, false);
        });
        ServerTickEvents.END_SERVER_TICK.register(FlashlightSystem::tick);
    }

    /** A switched-on flashlight anywhere in the inventory acts as a head lamp (there is only one hand slot). */
    private static ItemStack held(ServerPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (isOn(stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static void tick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, BlockPos>> it = LIGHTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, BlockPos> e = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(e.getKey());
            if (player == null || held(player).isEmpty()) {
                if (player != null) clear(player.getServerWorld(), e.getValue());
                else for (ServerWorld w : server.getWorlds()) clear(w, e.getValue());
                it.remove();
            }
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ItemStack stack = held(player);
            if (stack.isEmpty() || player.isSpectator()) continue;
            ServerWorld world = player.getServerWorld();
            if (player.age % 20 == 0) {
                stack.setDamage(stack.getDamage() + 1);
                if (charge(stack) <= 0) {
                    stack.getOrCreateNbt().putBoolean("On", false);
                    player.sendMessage(Text.literal("§c[ФОНАРЬ] Батарея села."), true);
                    continue;
                }
            }
            // Dying battery: the beam stutters.
            if (charge(stack) < 60 && player.getRandom().nextInt(12) == 0) {
                BlockPos old = LIGHTS.remove(player.getUuid());
                if (old != null) clear(world, old);
                continue;
            }
            if (player.age % 2 != 0) continue;
            Vec3d look = player.getRotationVec(1.0f);
            HitResult hit = player.raycast(16.0, 1.0f, false);
            Vec3d at = hit.getType() == HitResult.Type.BLOCK ? hit.getPos().subtract(look.multiply(0.7)) : player.getEyePos().add(look.multiply(14.0));
            BlockPos pos = BlockPos.ofFloored(at);
            if (!world.getBlockState(pos).isAir()) pos = BlockPos.ofFloored(player.getEyePos().add(look.multiply(1.2)));
            if (!world.getBlockState(pos).isAir()) continue;
            BlockPos old = LIGHTS.get(player.getUuid());
            if (pos.equals(old)) continue;
            if (old != null) clear(world, old);
            world.setBlockState(pos, Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, 13), 2);
            LIGHTS.put(player.getUuid(), pos);
        }
    }

    private static void clear(ServerWorld world, BlockPos pos) {
        if (world.getBlockState(pos).isOf(Blocks.LIGHT)) world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
    }
}
