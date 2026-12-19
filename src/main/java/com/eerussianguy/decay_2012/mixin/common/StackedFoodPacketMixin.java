package com.eerussianguy.decay_2012.mixin.common;

import com.eerussianguy.decay_2012.Decay2012;
import com.eerussianguy.decay_2012.common.FoodWeight;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.network.StackFoodPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = StackFoodPacket.class, remap = false)
public abstract class StackedFoodPacketMixin
{
    @Shadow
    @Final
    private int index;

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void decay2012$stackFood(ServerPlayer player, CallbackInfo ci)
    {
        if (player == null || !(player.containerMenu instanceof InventoryMenu menu) || index < 0 || index >= menu.slots.size())
            return;

        final Slot targetSlot = menu.getSlot(index);
        final ItemStack targetStack = targetSlot.getItem();

        if (targetSlot instanceof ResultSlot || !Decay2012.isFood(targetStack))
            return;

        ci.cancel();

        final IFood targetFood = FoodCapability.get(targetStack);
        final float maxWeight = FoodWeight.getMaxWeight();
        final float currentWeight = FoodWeight.getWeight(targetStack);

        if (targetFood == null || targetFood.isRotten() || !Float.isFinite(maxWeight) || !Float.isFinite(currentWeight) || maxWeight <= 0f
                || currentWeight >= maxWeight)
            return;

        boolean transferred = false;

        for (Slot slot : menu.slots)
        {
            if (slot == targetSlot || slot instanceof ResultSlot)
                continue;

            final ItemStack sourceStack = slot.getItem();

            if (sourceStack.isEmpty() || !Decay2012.isFood(sourceStack) || !FoodWeight.areFoodsCompatible(targetStack, sourceStack))
                continue;

            final IFood sourceFood = FoodCapability.get(sourceStack);

            if (sourceFood == null || sourceFood.isRotten())
                continue;

            if (FoodWeight.combineStacks(targetStack, sourceStack))
            {
                slot.setChanged();
                transferred = true;
            }

            if (FoodWeight.getWeight(targetStack) >= maxWeight)
                break;
        }

        if (!transferred)
            return;

        targetSlot.setChanged();
        menu.slotsChanged(menu.getCraftSlots());
    }
}
