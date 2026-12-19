package com.eerussianguy.decay_2012.client;

import com.eerussianguy.decay_2012.Decay2012;
import com.eerussianguy.decay_2012.DecayConfig;
import com.eerussianguy.decay_2012.common.FoodWeight;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public class ClientForgeEvents
{
    public static void init()
    {
        final IEventBus bus = MinecraftForge.EVENT_BUS;

        bus.addListener(ClientForgeEvents::onTooltip);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(DecayBarDecorator::onItemDecorations);
    }

    private static void onTooltip(ItemTooltipEvent event)
    {
        final List<Component> tooltip = event.getToolTip();
        final ItemStack item = event.getItemStack();

        Decay2012.ifFood(item, food -> {
            final float max = FoodWeight.getMaxWeight();
            final float currentOz = FoodWeight.getWeight(item);
            final float pct = Decay2012.getPercentDecayed(food, true);

            final boolean european = DecayConfig.CLIENT.enableEuropeanMode.get();
            final float conversion = european ? 28.3495f : 1f;

            tooltip.add(Component.literal(format(currentOz * conversion) + " / " + format(max * conversion) + getWeightName().getString()));

            if (pct > 0.01f)
            {
                tooltip.add(Component.translatable("decay_2012.tooltip.decay")
                        .append(Component.literal(" " + formatPercentage(pct)))
                        .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
            }
        });
    }

    private static Component getWeightName()
    {
        return DecayConfig.CLIENT.enableEuropeanMode.get()
                ? Component.translatable("decay_2012.tooltip.grams")
                : Component.translatable("decay_2012.tooltip.ounces");
    }

    private static String format(float value)
    {
        return String.format("%.1f", value);
    }

    private static String formatPercentage(float value) {
        return String.format("%.2f%%", value * 100f);
    }
}