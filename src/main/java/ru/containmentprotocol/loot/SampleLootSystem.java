package ru.containmentprotocol.loot;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.world.World;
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
            if (!(world.getBlockEntity(hit.getBlockPos()) instanceof BarrelBlockEntity barrel)) {
                return ActionResult.PASS;
            }

            ProtocolState state = ProtocolState.get(serverPlayer.getServer());
            long packedPos = hit.getBlockPos().asLong();
            if (state.getPhase() != ExpeditionPhase.EXPLORATION
                    || !state.isLootCrate(packedPos) || state.isLootedCrate(packedPos)) {
                return ActionResult.PASS;
            }

            List<String> available = new ArrayList<>();
            available.add("tissue");
            available.add("tissue");
            available.add("blood");
            available.add("blood");
            available.add("parasite");
            if (state.getDifficultyLevel() >= 3) available.add("organ");
            if (state.getDifficultyLevel() >= 5) available.add("infected_core");
            if (state.getDifficultyLevel() >= 7) available.add("primary_culture");

            int slots = 2 + world.getRandom().nextInt(4);
            int filled = 0;
            for (int i = 0; i < slots; i++) {
                int slot = world.getRandom().nextInt(barrel.size());
                if (!barrel.getStack(slot).isEmpty()) continue;

                String id = available.get(world.getRandom().nextInt(available.size()));
                Item item = ModItems.getSampleItem(id);
                if (item == null) continue;
                int count = 1 + world.getRandom().nextInt(3);
                barrel.setStack(slot, new ItemStack(item, count));
                filled++;
            }

            barrel.markDirty();
            state.markLootedCrate(packedPos);
            serverPlayer.sendMessage(Text.literal("§b[CP] В контейнере найдено образцов: " + filled), false);
            return ActionResult.PASS;
        });
    }
}
