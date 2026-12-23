package com.eerussianguy.decay_2012.mixin.client;

import com.eerussianguy.decay_2012.Decay2012;
import com.eerussianguy.decay_2012.DecayConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import snownee.jade.addon.universal.ItemStorageProvider;

@Mixin(ItemStorageProvider.class)
public abstract class JadeItemStorageProviderMixin
{
    @Unique
    private static ItemStack decay2012$currentStack = ItemStack.EMPTY;

    @ModifyVariable(method = "lambda$append$1", at = @At(value = "STORE"), index = 11, remap = false)
    private static ItemStack decay2012$captureStack(ItemStack stack)
    {
        decay2012$currentStack = stack;
        return stack;
    }

    @ModifyArg(method = "lambda$append$1", at = @At(value = "INVOKE", target = "Lsnownee/jade/api/ui/IElementHelper;text(Lnet/minecraft/network/chat/Component;)Lsnownee/jade/api/ui/IElement;"), index = 0, remap = false)
    private static Component decay2012$hideJadeFoodCount(Component original)
    {
        if (Decay2012.isFood(decay2012$currentStack) && !DecayConfig.CLIENT.enableFoodShowsStackCount.get())
        {
            return decay2012$currentStack.getHoverName();
        }

        return original;
    }

    @Redirect(method = "lambda$append$1", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setCount(I)V", remap = true), remap = false)
    private static void decay2012$preserveFoodWeight(ItemStack stack, int count)
    {
        if (!Decay2012.isFood(stack))
        {
            stack.setCount(count);
        }
    }
}
