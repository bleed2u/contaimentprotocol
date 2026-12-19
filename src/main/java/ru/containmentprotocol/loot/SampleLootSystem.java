package ru.containmentprotocol.loot;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.expedition.ExpeditionPhase;
import ru.containmentprotocol.item.ModItems;

import java.util.ArrayList;
import java.util.List;

public final class SampleLootSystem {
    private SampleLootSystem() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.PASS;
            }

            BlockEntity blockEntity = world.getBlockEntity(hit.getBlockPos());
            if (!(blockEntity instanceof Inventory inventory)) {
                return ActionResult.PASS;
            }

            boolean usingScanner = player.getStackInHand(hand).isOf(ModItems.FIELD_SCANNER);
            ProtocolState state = ProtocolState.get(serverPlayer.getServer());

            if (usingScanner && state.getPhase() != ExpeditionPhase.EXPLORATION) {
                serverPlayer.sendMessage(Text.literal("§7[CP] Сканер активен только во время исследования комплекса."), true);
                return ActionResult.PASS;
            }

            long packedPos = hit.getBlockPos().asLong();
            if (usingScanner && !state.isLootCrate(packedPos)) {
                state.registerLootCrate(packedPos);
                serverPlayer.sendMessage(Text.literal("§b[CP] Сканирование завершено. Обнаружен потенциальный биоматериал."), true);
            }

            if (state.getPhase() != ExpeditionPhase.EXPLORATION
                    || !state.isLootCrate(packedPos) || state.isLootedCrate(packedPos)) {
                if (usingScanner && state.isLootedCrate(packedPos)) {
                    serverPlayer.sendMessage(Text.literal("§7[CP] Контейнер уже исследован. Новых образцов не обнаружено."), true);
                }
                return ActionResult.PASS;
            }

            List<Integer> emptySlots = new ArrayList<>();
            for (int slot = 0; slot < inventory.size(); slot++) {
                if (inventory.getStack(slot).isEmpty()) emptySlots.add(slot);
            }

            if (emptySlots.isEmpty()) {
                serverPlayer.sendMessage(Text.literal("§7[CP] Нет свободных слотов для найденных образцов. Освободите место и повторите сканирование."), false);
                return ActionResult.PASS;
            }

            List<String> weightedPool = new ArrayList<>();
            add(weightedPool, "tissue", 5);
            add(weightedPool, "blood", 4);
            add(weightedPool, "parasite", 3);

            int level = state.getDifficultyLevel();
            int threat = state.getThreatLevel();

            if (level >= 3) add(weightedPool, "organ", 2 + threat / 35);
            if (level >= 5) add(weightedPool, "infected_core", 1 + threat / 40);
            if (level >= 7) add(weightedPool, "primary_culture", 1 + threat / 50);

            int maxFinds = Math.min(emptySlots.size(), 1 + world.getRandom().nextInt(4));
            int filled = 0;
            for (int i = 0; i < maxFinds; i++) {
                int slotIndex = world.getRandom().nextInt(emptySlots.size());
                int slot = emptySlots.remove(slotIndex);

                String id = weightedPool.get(world.getRandom().nextInt(weightedPool.size()));
                Item item = ModItems.getSampleItem(id);
                if (item == null) continue;

                int count = 1 + world.getRandom().nextInt(2);
                inventory.setStack(slot, new ItemStack(item, count));
                filled++;
            }

            inventory.markDirty();
            state.markLootedCrate(packedPos);
            serverPlayer.sendMessage(Text.literal("§b[CP] Сканирование завершено. Найдено образцов: " + filled
                    + ". Уровень комплекса: " + level + " | Угроза: " + threat + "%"), false);
            return ActionResult.PASS;
        });
    }

    private static void add(List<String> pool, String id, int weight) {
        for (int i = 0; i < weight; i++) pool.add(id);
    }
}