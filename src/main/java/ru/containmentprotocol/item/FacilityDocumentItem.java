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
        user.setCurrentHand(hand);          // reading takes time
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    @Override public int getMaxUseTime(ItemStack stack) { return 30; }
    @Override public net.minecraft.util.UseAction getUseAction(ItemStack stack) { return net.minecraft.util.UseAction.NONE; }

    @Override
    public void usageTick(World world, net.minecraft.entity.LivingEntity user, ItemStack stack, int remaining) {
        if (!world.isClient && (30 - remaining) % 10 == 5)
            world.playSound(null, user.getBlockPos(), net.minecraft.sound.SoundEvents.ITEM_BOOK_PAGE_TURN,
                    net.minecraft.sound.SoundCategory.PLAYERS, 0.6f, 1.0f);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, net.minecraft.entity.LivingEntity user) {
        if (!world.isClient && user instanceof ServerPlayerEntity player) {
            player.sendMessage(Text.literal("§8━━━━━━━━━━━━━━━━━━━━━━━━━━━━"), false);
            player.sendMessage(Text.literal("§6[АРХИВ КОМПЛЕКСА] §f" + title), false);
            for (String line : lines) player.sendMessage(Text.literal("§7" + line), false);
            player.sendMessage(Text.literal("§8━━━━━━━━━━━━━━━━━━━━━━━━━━━━"), false);
        }
        return stack;
    }
}
