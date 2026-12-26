package com.denfop.utils;
import com.denfop.api.space.BaseSpaceSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import java.util.*;
import java.text.NumberFormat;
import net.neoforged.neoforge.fluids.FluidStack;

public final class RocketFuelTooltip {
    private static final String[] TIERS = {"I–IV", "II–IV", "III–IV", "IV"};

    private RocketFuelTooltip() {}

    public static void append(ItemStack stack, List<Component> tooltip) {
        if (stack.isEmpty())
            return;
        var handler = FluidHandlerFix.getFluidHandler(stack);
        if (handler == null)
            return;
        Set<Fluid> seen = new HashSet<>();
        for (int i = 0; i < handler.getTanks(); i++) {
            FluidStack fluid = handler.getFluidInTank(i);
            if (fluid.isEmpty() || !seen.add(fluid.getFluid()))
                continue;
            appendFluid(fluid, tooltip);
        }
    }

    public static List<String> text(FluidStack fluid) {
        List<Component> lines = new ArrayList<>();
        appendFluid(fluid, lines);
        List<String> result = new ArrayList<>();
        ChatFormatting[] colors = {ChatFormatting.GRAY, ChatFormatting.GOLD, ChatFormatting.AQUA, ChatFormatting.GREEN,
                    ChatFormatting.GRAY, ChatFormatting.DARK_GRAY};
        for (int i = 0; i < lines.size(); i++)
            result.add(colors[Math.min(i, colors.length - 1)].toString() + lines.get(i).getString());
        return result;
    }

    public static void appendFluid(FluidStack fluid, List<Component> tooltip) {
        if (fluid.isEmpty())
            return;
        Integer level = BaseSpaceSystem.fluidToLevel.get(fluid.getFluid());
        if (level == null || level < 1 || level > 4)
            return;
        Double coefficient = BaseSpaceSystem.rocketFuelCoef.get(level),
                baseline = BaseSpaceSystem.rocketFuelCoef.get(1);
        if (coefficient == null || baseline == null || coefficient <= 0 || baseline <= 0)
            return;
        double ratio = coefficient / baseline;
        String language = net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected();
        NumberFormat fmt = NumberFormat.getNumberInstance(Locale.forLanguageTag(language.replace('_', '-')));
        fmt.setMaximumFractionDigits(1);
        fmt.setGroupingUsed(false);
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("iu.rocket.fuel.title", fluid.getFluid().getFluidType().getDescription()).withStyle(ChatFormatting
                .GOLD, ChatFormatting.BOLD));
        tooltip.add(Component.translatable("iu.rocket.fuel.tiers", TIERS[level - 1]).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("iu.rocket.fuel.speed", fmt.format(ratio)).withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("iu.rocket.fuel.time", fmt.format(100 * (1 - 1 / ratio))).withStyle(ChatFormatting
                .GRAY));
        tooltip.add(Component.translatable("iu.rocket.fuel.note").withStyle(ChatFormatting.DARK_GRAY));
    }
}
