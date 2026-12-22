package ru.containmentprotocol.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.UseAction;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * An item whose use takes time: hold the use key for {@code ticks}. The effect applies only when the channel
 * completes; getting hurt or releasing the key cancels it. The first-person animation follows the progress.
 */
public class TimedUseItem extends Item {
    public interface Check { boolean canStart(World world, PlayerEntity player, ItemStack stack); }
    public interface Effect { void finish(World world, LivingEntity user, ItemStack stack); }

    private final int ticks;
    private final Check check;
    private final Effect effect;
    private final SoundEvent loop;
    private final float pitch;

    public TimedUseItem(Settings settings, int ticks, Check check, Effect effect, SoundEvent loop, float pitch) {
        super(settings);
        this.ticks = ticks;
        this.check = check;
        this.effect = effect;
        this.loop = loop;
        this.pitch = pitch;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!check.canStart(world, user, stack)) return TypedActionResult.fail(stack);
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override public int getMaxUseTime(ItemStack stack) { return ticks; }
    @Override public UseAction getUseAction(ItemStack stack) { return UseAction.NONE; }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remaining) {
        if (world.isClient) return;
        user.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 4, 1, true, false));   // focused work: slower
        if (user.hurtTime > 0) { user.stopUsingItem(); return; }                                        // interrupted by damage
        if (loop != null && (ticks - remaining) % 12 == 0)
            world.playSound(null, user.getBlockPos(), loop, SoundCategory.PLAYERS, 0.5f, pitch + 0.1f * ((ticks - remaining) / 12));
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient) effect.finish(world, user, stack);
        return stack;
    }
}
