package com.eerussianguy.decay_2012.mixin.common;

import com.eerussianguy.decay_2012.Decay2012;
import com.eerussianguy.decay_2012.common.FoodWeight;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin
{
    @Redirect(method = "eat", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void decay2012$eat(ItemStack stack, int amount)
    {
        if (Decay2012.isFood(stack))
        {
            final float weight = FoodWeight.getWeight(stack);
            final float remaining = weight - Math.min(5f, weight);

            if (remaining <= 0)
            {
                stack.shrink(amount);
            } else
            {
                FoodWeight.setWeight(stack, remaining);
            }
        } else
        {
            stack.shrink(amount);
        }
    }
}
