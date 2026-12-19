package com.eerussianguy.decay_2012;

import com.eerussianguy.decay_2012.client.ClientForgeEvents;
import com.eerussianguy.decay_2012.common.FoodWeight;
import java.util.function.Consumer;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.FoodHandler;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ItemStackedOnOtherEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

import static com.eerussianguy.decay_2012.common.FoodWeight.DECAY_LAST_UPDATE;
import static com.eerussianguy.decay_2012.common.FoodWeight.DECAY_PROGRESS;

@Mod(Decay2012.MOD_ID)
public class Decay2012
{
    public static final String MOD_ID = "decay_2012";

    public Decay2012()
    {
        DecayConfig.init();

        if (FMLEnvironment.dist == Dist.CLIENT)
        {
            ClientForgeEvents.init();
        }

        final IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener(Decay2012::onItemStacked);
        bus.addListener(Decay2012::onPlayerTick);
    }

    public static ResourceLocation identifier(String path)
    {
        return new ResourceLocation(Decay2012.MOD_ID, path);
    }

    public static boolean isFood(ItemStack stack)
    {
        return stack.getCapability(FoodCapability.CAPABILITY)
                .map(food -> !food.isTransientNonDecaying() || food instanceof FoodHandler.Dynamic)
                .orElse(false);
    }

    public static void ifFood(ItemStack stack, Consumer<IFood> consumer)
    {
        stack.getCapability(FoodCapability.CAPABILITY)
                .filter(food -> !food.isTransientNonDecaying() || food instanceof FoodHandler.Dynamic)
                .ifPresent(consumer);
    }

    public static int getWeightBarWidth(ItemStack stack)
    {
        return Mth.clamp(Math.round(13f * FoodWeight.getWeight(stack) / FoodWeight.getMaxWeight()), 0, 13);
    }

    public static float getDecayDuration(IFood food)
    {
        return food.getDecayDateModifier() * FoodHandler.DEFAULT_DECAY_TICKS;
    }

    public static float getPercentDecayed(ItemStack stack, IFood food, boolean isClient)
    {
        if (stack.isEmpty())
            return 0f;

        final float duration = getDecayDuration(food);

        if (!Float.isFinite(duration) || duration <= 0f)
            return 0f;

        final long now = Calendars.get(isClient).getTicks();
        final var tag = stack.getTag();

        if (tag == null || !tag.contains(DECAY_LAST_UPDATE))
            return 0f;

        final float progress = tag.getFloat(DECAY_PROGRESS);
        final long lastUpdate = tag.getLong(DECAY_LAST_UPDATE);

        final float elapsed = Math.max(0L, now - lastUpdate) / duration;
        final float actual = Mth.clamp(progress + elapsed, 0f, 1f);

        return actual * actual;
    }

    public static float getCombinedDecay(ItemStack target, IFood targetFood, ItemStack source, IFood sourceFood, boolean isClient)
    {
        final float targetDecay = getPercentDecayed(target, targetFood, isClient);
        final float sourceDecay = getPercentDecayed(source, sourceFood, isClient);

        final float targetWeight = FoodWeight.getWeight(target);
        final float sourceWeight = FoodWeight.getWeight(source);
        final float combinedWeight = targetWeight + sourceWeight;

        if (combinedWeight <= 0f)
            return 0f;

        return (targetDecay * targetWeight + sourceDecay * sourceWeight) / combinedWeight;
    }

    public static void updateDecay(ItemStack stack, IFood food, boolean isClient)
    {
        if (stack.isEmpty() || isClient)
            return;

        final float duration = getDecayDuration(food);

        if (!Float.isFinite(duration) || duration <= 0f)
            return;

        final long now = Calendars.get(false).getTicks();
        final var tag = stack.getOrCreateTag();

        if (!tag.contains(DECAY_LAST_UPDATE))
        {
            tag.putFloat(DECAY_PROGRESS, 0f);
            tag.putLong(DECAY_LAST_UPDATE, now);
            return;
        }

        final float progress = tag.getFloat(DECAY_PROGRESS);
        final long lastUpdate = tag.getLong(DECAY_LAST_UPDATE);

        final float elapsed = Math.max(0L, now - lastUpdate) / duration;

        tag.putFloat(DECAY_PROGRESS, Mth.clamp(progress + elapsed, 0f, 1f));
        tag.putLong(DECAY_LAST_UPDATE, now);
    }

    public static int getDecayBarWidth(ItemStack stack, IFood food)
    {
        final float pct = getPercentDecayed(stack, food, true);

        return Mth.clamp(Math.round(13f * (1f - pct)), 0, 13);
    }

    public static boolean isModifiable(IFood food)
    {
        return food.getCreationDate() != FoodHandler.UNKNOWN_CREATION_DATE
                && food.getRottenDate() != FoodHandler.ROTTEN_DATE
                && food.getRottenDate() != FoodHandler.NEVER_DECAY_DATE
                && !food.isTransientNonDecaying();
    }

    public static void onItemStacked(ItemStackedOnOtherEvent event)
    {
        final ItemStack other = event.getStackedOnItem();
        final ItemStack stack = event.getCarriedItem();
        final ClickAction action = event.getClickAction();
        final Slot slot = event.getSlot();
        final Player player = event.getPlayer();

        Decay2012.ifFood(stack, food -> {
            if (action == ClickAction.SECONDARY && slot.allowModification(player) && Helpers.isItem(other, TFCTags.Items.KNIVES)
                    && DecayConfig.SERVER.enableCuttingDecay.get())
            {
                final float newWeight = getWeightAfterCutting(stack, food, player.level().isClientSide);

                if (newWeight != -1f)
                {
                    if (!player.level().isClientSide)
                    {
                        FoodWeight.setWeight(stack, newWeight);

                        final var tag = stack.getOrCreateTag();

                        tag.putFloat(DECAY_PROGRESS, 0f);
                        tag.putLong(DECAY_LAST_UPDATE, Calendars.get(false).getTicks());

                        Helpers.playSound(player.level(), player.blockPosition(), SoundEvents.SHEEP_SHEAR);

                        other.hurtAndBreak(1, player, p -> {
                        });
                    }

                    event.setCanceled(true);
                }
            }

            if (action == ClickAction.SECONDARY && slot.allowModification(player) && Decay2012.isFood(other))
            {
                if (!player.level().isClientSide)
                {
                    FoodWeight.combineFood(other, stack);
                }

                event.setCanceled(true);
            }
        });
    }

    public static void onPlayerTick(TickEvent.PlayerTickEvent event)
    {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide)
            return;

        if (event.player.tickCount % 20 != 0)
            return;

        for (ItemStack stack : event.player.getInventory().items)
        {
            ifFood(stack, food -> {
                final float duration = getDecayDuration(food);

                if (!Float.isFinite(duration) || duration <= 0f)
                    return;

                final long now = Calendars.get(false).getTicks();
                final var tag = stack.getOrCreateTag();

                if (!tag.contains(DECAY_LAST_UPDATE))
                {
                    tag.putFloat(DECAY_PROGRESS, 0f);
                    tag.putLong(DECAY_LAST_UPDATE, now);
                }
            });
        }
    }

    public static float getWeightAfterCutting(ItemStack stack, IFood food, boolean isClient)
    {
        final float pct = getPercentDecayed(stack, food, isClient);
        final float weight = FoodWeight.getWeight(stack);

        if (pct <= 0f || pct >= 1f || weight <= 0f || !isModifiable(food))
            return -1f;

        final float decayedWeight = weight * pct;

        if (decayedWeight < 0.01f)
            return -1f;

        return weight - decayedWeight;
    }
}