package com.eerussianguy.decay_2012.mixin.common.recipes;

import com.eerussianguy.decay_2012.Decay2012;
import com.eerussianguy.decay_2012.DecayConfig;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.recipes.FoodCombiningCraftingRecipe;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FoodCombiningCraftingRecipe.class, remap = false)
public abstract class FoodCombiningCraftingRecipeMixin
{
    @Inject(method = "assemble", at = @At("HEAD"), cancellable = true)
    private void decay2012$combineFood(CraftingContainer inv, RegistryAccess access, CallbackInfoReturnable<ItemStack> cir)
    {
        ItemStack resultStack = ItemStack.EMPTY;
        int outputAmount = 0;

        float totalDecay = 0f;
        float totalWeight = 0f;

        final float maxOunces = DecayConfig.CLIENT.maxOunces.get();

        if (!Float.isFinite(maxOunces) || maxOunces <= 0f)
        {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        for (int i = 0; i < inv.getContainerSize(); i++)
        {
            final ItemStack stack = inv.getItem(i);

            if (stack.isEmpty())
                continue;

            final IFood food = FoodCapability.get(stack);

            if (food == null || !Decay2012.isFood(stack))
            {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }

            if (!resultStack.isEmpty() && !FoodCapability.areStacksStackableExceptCreationDate(stack, resultStack))
            {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }

            final int maxStackSize = stack.getMaxStackSize();

            if (maxStackSize <= 0)
            {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }

            final float itemWeight = maxOunces / maxStackSize;
            final float decay = Decay2012.getPercentDecayed(food, false);

            if (!Float.isFinite(itemWeight) || itemWeight <= 0f || !Float.isFinite(decay))
            {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }

            totalDecay += decay * itemWeight;
            totalWeight += itemWeight;

            outputAmount++;

            if (resultStack.isEmpty())
                resultStack = stack.copy();
        }

        if (resultStack.isEmpty() || outputAmount < 2 || !Float.isFinite(totalWeight) || totalWeight <= 0f)
        {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        if (outputAmount > resultStack.getMaxStackSize())
        {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        final IFood resultFood = FoodCapability.get(resultStack);

        if (resultFood == null || !Decay2012.isModifiable(resultFood))
        {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        final float combinedDecay = totalDecay / totalWeight;
        final float duration = Decay2012.getDecayDuration(resultFood);

        if (!Float.isFinite(combinedDecay) || !Float.isFinite(duration) || duration <= 0f)
        {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        final long now = Calendars.get(false).getTicks();
        final float progress = (float) Math.sqrt(combinedDecay);

        final long creationDate = now - (long) (progress * duration);

        resultStack.setCount(outputAmount);
        resultFood.setCreationDate(creationDate);

        cir.setReturnValue(resultStack);
    }
}
