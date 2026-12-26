package com.denfop.items;

import net.minecraft.world.level.Level;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface IProperties {

    String[] properties();

    float getItemProperty(ItemStack itemStack, Level level, LivingEntity entity, int p174679, String property);
}
