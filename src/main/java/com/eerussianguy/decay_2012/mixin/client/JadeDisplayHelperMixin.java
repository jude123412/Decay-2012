package com.eerussianguy.decay_2012.mixin.client;

import com.eerussianguy.decay_2012.Decay2012;
import com.eerussianguy.decay_2012.DecayConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snownee.jade.overlay.DisplayHelper;

@Mixin(DisplayHelper.class)
public abstract class JadeDisplayHelperMixin
{
    @Unique
    private static ItemStack decay2012$currentStack = ItemStack.EMPTY;

    @Inject(method = "renderGuiItemDecorations", at = @At("HEAD"), remap = false)
    private static void decay2012$captureStack(GuiGraphics guiGraphics, Font font, ItemStack stack, int i, int j, @Nullable String text, CallbackInfo ci)
    {
        decay2012$currentStack = stack;
    }

    @ModifyArg(method = "renderGuiItemDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I", remap = true), index = 1, remap = false)
    private static String decay2012$hideJadeFoodCount(String value)
    {
        if (Decay2012.isFood(decay2012$currentStack) && !DecayConfig.CLIENT.enableFoodShowsStackCount.get())
        {
            return "";
        }

        return value;
    }
}
