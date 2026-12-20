package ru.containmentprotocol.client;

import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.Identifier;
import ru.containmentprotocol.ContainmentProtocol;
import ru.containmentprotocol.expedition.FlashlightSystem;
import ru.containmentprotocol.item.ModItems;

/**
 * Item "animations": predicates choose between pre-built 3D model frames (radar sweep, blinking beacon,
 * flashlight on/off) while the item is held, so the devices look alive in the player's hand.
 */
public final class ItemAnimations {
    private ItemAnimations() {}

    public static void register() {
        ModelPredicateProviderRegistry.register(ModItems.FLASHLIGHT, id("on"),
                (stack, world, entity, seed) -> FlashlightSystem.isOn(stack) ? 1.0f : 0.0f);
        sweep(ModItems.MOTION_DETECTOR, 5, 2);
        sweep(ModItems.FIELD_SCANNER, 7, 3);
        ModelPredicateProviderRegistry.register(ModItems.NOISE_LURE, id("sweep"),
                (stack, world, entity, seed) -> entity != null && entity.isHolding(ModItems.NOISE_LURE) && (entity.age / 8) % 2 == 0 ? 0.1f : 0.0f);
    }

    private static void sweep(Item item, int idleTicks, int busyTicks) {
        ModelPredicateProviderRegistry.register(item, id("sweep"), (stack, world, entity, seed) -> {
            if (entity == null || !entity.isHolding(item)) return 0.0f;
            boolean busy = entity instanceof PlayerEntity p && p.getItemCooldownManager().isCoolingDown(item);
            int frame = (entity.age / (busy ? busyTicks : idleTicks)) % 4;
            return (frame + 1) / 10.0f;
        });
    }

    private static Identifier id(String path) { return new Identifier(ContainmentProtocol.MOD_ID, path); }
}
