package com.eerussianguy.decay_2012.mixin.common;

import com.eerussianguy.decay_2012.Decay2012;
import com.eerussianguy.decay_2012.DecayConfig;
import java.util.List;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.FoodHandler;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.network.StackFoodPacket;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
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

    @Shadow
    private List<Slot> getStackableSlots(Slot targetSlot, List<Slot> slots)
    {
        throw new AssertionError();
    }

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void decay2012$stackFood(ServerPlayer player, CallbackInfo ci)
    {
        if (player == null || !(player.containerMenu instanceof InventoryMenu menu) || index < 0 || index >= menu.slots.size())
            return;

        final Slot targetSlot = menu.getSlot(index);

        if (targetSlot instanceof ResultSlot)
            return;

        final ItemStack targetStack = targetSlot.getItem();
        final IFood targetFood = FoodCapability.get(targetStack);

        if (!Decay2012.isFood(targetStack) || targetFood == null || targetFood.isRotten() || targetStack.getCount() >= targetStack.getMaxStackSize())
            return;

        ci.cancel();

        final List<Slot> stackableSlots = getStackableSlots(targetSlot, menu.slots);

        int currentAmount = targetStack.getCount();
        int remaining = targetStack.getMaxStackSize() - currentAmount;

        final long now = Calendars.get(false).getTicks();
        final float targetDecay = Decay2012.getPercentDecayed(targetFood, false);
        final float targetItemWeight = (float) DecayConfig.CLIENT.maxOunces.get() / targetStack.getMaxStackSize();

        float totalDecay = targetDecay * (currentAmount * targetItemWeight);
        float totalWeight = currentAmount * targetItemWeight;

        for (Slot slot : stackableSlots)
        {
            if (remaining <= 0)
                break;

            final ItemStack sourceStack = slot.getItem();
            final IFood sourceFood = FoodCapability.get(sourceStack);

            if (!Decay2012.isFood(sourceStack) || sourceFood == null || sourceFood.isRotten())
                continue;

            final int transferred = Math.min(remaining, sourceStack.getCount());

            if (transferred <= 0)
                continue;

            final float sourceDecay = Decay2012.getPercentDecayed(sourceFood, false);
            final float sourceItemWeight = (float) DecayConfig.CLIENT.maxOunces.get() / sourceStack.getMaxStackSize();
            final float sourceWeight = transferred * sourceItemWeight;

            totalDecay += sourceDecay * sourceWeight;
            totalWeight += sourceWeight;

            currentAmount += transferred;
            remaining -= transferred;

            sourceStack.shrink(transferred);
            slot.setChanged();
        }

        if (currentAmount <= targetStack.getCount())
            return;

        final float combinedDecay = totalDecay / totalWeight;
        final long creationDate = decay2012$getCreationDate(targetFood, combinedDecay, now);

        targetStack.setCount(currentAmount);
        targetFood.setCreationDate(creationDate);

        targetSlot.setChanged();
        menu.slotsChanged(menu.getCraftSlots());
    }

    private static long decay2012$getCreationDate(IFood food, float decay, long now)
    {
        if (food.getCreationDate() == FoodHandler.UNKNOWN_CREATION_DATE)
            return FoodHandler.UNKNOWN_CREATION_DATE;

        if (food.isRotten())
            return FoodHandler.ROTTEN_DATE;

        final float duration = Decay2012.getDecayDuration(food);

        if (!Float.isFinite(duration) || duration <= 0f || !Float.isFinite(decay))
            return food.getCreationDate();

        final float progress = (float) Math.sqrt(Mth.clamp(decay, 0f, 1f));

        return now - (long) (progress * duration);
    }
}
