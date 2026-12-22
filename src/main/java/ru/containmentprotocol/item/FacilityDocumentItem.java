package ru.containmentprotocol.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class FacilityDocumentItem extends Item {
    private final String title;
    private final String[] lines;

    public FacilityDocumentItem(Settings settings, String title, String... lines) {
        super(settings.maxCount(1));
        this.title = title;
        this.lines = lines;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity player) {
            player.sendMessage(Text.literal("§8━━━━━━━━━━━━━━━━━━━━━━━━━━━━"), false);
            player.sendMessage(Text.literal("§6[АРХИВ КОМПЛЕКСА] §f" + title), false);
            for (String line : lines) {
                player.sendMessage(Text.literal("§7" + line), false);
            }
            player.sendMessage(Text.literal("§8━━━━━━━━━━━━━━━━━━━━━━━━━━━━"), false);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}