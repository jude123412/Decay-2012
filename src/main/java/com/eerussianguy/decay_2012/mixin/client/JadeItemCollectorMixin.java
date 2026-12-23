package com.eerussianguy.decay_2012.mixin.client;

import com.eerussianguy.decay_2012.Decay2012;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snownee.jade.addon.universal.ItemCollector;

@Mixin(ItemCollector.ItemDefinition.class)
public abstract class JadeItemCollectorMixin
{
    @Redirect(
            method = "<init>(Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;getTag()Lnet/minecraft/nbt/CompoundTag;",
                    remap = true
            ),
            remap = false
    )
    private static CompoundTag decay2012$preserveFoodData(ItemStack stack)
    {
        if (Decay2012.isFood(stack))
        {
            CompoundTag result = stack.getTag() == null ? new CompoundTag() : stack.getTag().copy();

            ItemStack copy = stack.copy();
            copy.setCount(1);

            result.put("decay2012$originalStack", copy.save(new CompoundTag()));

            return result;
        }

        return stack.getTag();
    }

    @Inject(
            method = "toStack",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private void decay2012$restoreFoodData(int count, CallbackInfoReturnable<ItemStack> cir)
    {
        ItemStack original = cir.getReturnValue();
        CompoundTag tag = original.getTag();

        if (tag != null && tag.contains("decay2012$originalStack"))
        {
            ItemStack restored = ItemStack.of(tag.getCompound("decay2012$originalStack"));
            restored.setCount(count);
            cir.setReturnValue(restored);
        }
    }
}
