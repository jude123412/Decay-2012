package com.eerussianguy.decay_2012.common;

import static com.eerussianguy.decay_2012.Decay2012.getCombinedDecay;

import com.eerussianguy.decay_2012.Decay2012;
import com.eerussianguy.decay_2012.DecayConfig;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.capabilities.size.ItemSizeManager;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class FoodWeight
{
    public static final String WEIGHT_TAG = "decay_2012_weight";
    public static final String DECAY_PROGRESS = "decay_2012_progress";
    public static final String DECAY_LAST_UPDATE = "decay_2012_last_update";

    private FoodWeight()
    {
    }

    public static float getDefaultWeight(ItemStack stack)
    {
        return getMaxWeight() / getVirtualMaxStackSize(stack);
    }

    public static float getMaxWeight()
    {
        return DecayConfig.CLIENT.maxOunces.get();
    }

    public static int getVirtualMaxStackSize(ItemStack stack)
    {
        return ItemSizeManager.get(stack).getWeight(stack).stackSize;
    }

    public static float getWeight(ItemStack stack)
    {
        if (stack.isEmpty())
            return 0f;

        final var tag = stack.getTag();

        if (tag != null && tag.contains(WEIGHT_TAG))
            return tag.getFloat(WEIGHT_TAG);

        return getDefaultWeight(stack);
    }

    public static void setWeight(ItemStack stack, float weight)
    {
        if (stack.isEmpty())
            return;

        stack.getOrCreateTag().putFloat(WEIGHT_TAG, Mth.clamp(weight, 0f, getMaxWeight()));
    }

    public static float getConsumedWeight(ItemStack stack)
    {
        return Math.min(5f, getWeight(stack));
    }

    public static float getRemainingWeight( ItemStack stack)
    {
        return Math.max(0f, getWeight(stack) - getConsumedWeight(stack));
    }

    public static boolean combineFood(ItemStack target, ItemStack source)
    {
        if (target.isEmpty() || source.isEmpty() || target.getItem() != source.getItem())
        {
            return false;
        }

        final IFood targetFood = target.getCapability(FoodCapability.CAPABILITY).orElse(null);
        final IFood sourceFood = source.getCapability(FoodCapability.CAPABILITY).orElse(null);

        if (!targetFood.getTraits().equals(sourceFood.getTraits()))
        {
            return false;
        }

        final float targetWeight = FoodWeight.getWeight(target);
        final float sourceWeight = FoodWeight.getWeight(source);
        final float combinedWeight = targetWeight + sourceWeight;

        if (combinedWeight > FoodWeight.getMaxWeight())
        {
            return false;
        }

        final float combinedDecay = getCombinedDecay(target, targetFood, source, sourceFood, false);

        FoodWeight.setWeight(target, combinedWeight);

        final long now = Calendars.get(false).getTicks();
        final float duration = Decay2012.getDecayDuration(targetFood);
        final float progress = (float) Math.sqrt(combinedDecay);

        final long creationDate = now - (long) (progress * duration);

        targetFood.setCreationDate(creationDate);

        source.shrink(1);

        return true;
    }
}
