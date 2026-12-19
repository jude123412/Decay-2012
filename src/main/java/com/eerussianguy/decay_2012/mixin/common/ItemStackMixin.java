package com.eerussianguy.decay_2012.mixin.common;

import com.eerussianguy.decay_2012.Decay2012;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin
{
    @Inject(method = "getMaxStackSize", at = @At("RETURN"), cancellable = true)
    private void decay2012$getMaxStackSize(CallbackInfoReturnable<Integer> cir)
    {
        final ItemStack stack = (ItemStack) (Object) this;

        if (Decay2012.isFood(stack))
            cir.setReturnValue(1);
    }

    @Inject(method = "isStackable", at = @At("HEAD"), cancellable = true)
    private void decay2012$isStackable(CallbackInfoReturnable<Boolean> cir)
    {
        final ItemStack stack = (ItemStack) (Object) this;

        if (Decay2012.isFood(stack))
        {
            cir.setReturnValue(true);
        }
    }
}
