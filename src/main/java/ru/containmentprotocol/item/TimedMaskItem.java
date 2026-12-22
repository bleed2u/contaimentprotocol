package ru.containmentprotocol.item;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.util.UseAction;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** The protective mask is put on over ~1.5 seconds instead of instantly. */
public class TimedMaskItem extends ArmorItem {
    public TimedMaskItem(ArmorMaterial material, Settings settings) { super(material, Type.HELMET, settings); }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!user.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) return TypedActionResult.fail(stack);
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override public int getMaxUseTime(ItemStack stack) { return 30; }
    @Override public UseAction getUseAction(ItemStack stack) { return UseAction.NONE; }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remaining) {
        if (!world.isClient && (30 - remaining) % 10 == 0)
            world.playSound(null, user.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, SoundCategory.PLAYERS, 0.6f, 0.9f);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient && user.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) {
            user.equipStack(EquipmentSlot.HEAD, stack.copyWithCount(1));
            world.playSound(null, user.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_IRON, SoundCategory.PLAYERS, 0.8f, 0.8f);
            stack.decrement(1);
        }
        return stack;
    }
}
