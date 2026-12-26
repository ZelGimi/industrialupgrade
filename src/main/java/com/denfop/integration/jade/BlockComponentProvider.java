package com.denfop.integration.jade;

import com.denfop.serialization.LegacyNbt;
import com.denfop.utils.ModUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.view.ProgressView;

public final class BlockComponentProvider implements IBlockComponentProvider {

    public static final BlockComponentProvider INSTANCE = new BlockComponentProvider();

    private BlockComponentProvider() {}

    @Override
    public Identifier getUid() {
        return BlockDataProvider.ID;
    }

    @Override
    public boolean isRequired() {
        return true;
    }

    @Override
    public void appendTooltip(ITooltip iTooltip, BlockAccessor blockAccessor, IPluginConfig iPluginConfig) {
        CompoundTag data = blockAccessor.getServerData();
        if (data.contains("info")) {
            ListTag listTag = LegacyNbt.getList(data, "info", 10);
            for (int i = 0; i < listTag.size(); i++) {
                CompoundTag compoundTag = listTag.getCompoundOrEmpty(i);
                writeTooltip(compoundTag, iTooltip, blockAccessor.getLevel().registryAccess());
            }
        }
    }

    private void writeTooltip(CompoundTag data, ITooltip tooltip, RegistryAccess registryAccess) {
        Object value = decode(registryAccess, data);
        if (value instanceof String || value instanceof Double || value instanceof Integer) {
            tooltip.add(JadeUI.text(Component.literal(value.toString())));
        } else if (value instanceof Progress progress) {
            float fraction = progress.getMax() > 0 ? (float) progress.getProgress() / progress.getMax() : 0.0F;
            fraction = Math.clamp(fraction, 0.0F, 1.0F);
            Component label = Component.literal(progress.getPrefix() + ChatFormatting.WHITE + ""
                    + progress.getProgress() + " " + progress.getSuffix());
            int color = ModUtils.convertRGBAcolorToInt(progress.getR(), progress.getG(), progress.getB());
            ProgressView view = new ProgressView(ProgressView.Part.of(fraction, color), label,
                    JadeUI.progressStyle(), BoxStyle.nestedBox());
            tooltip.add(JadeUI.progress(view));
        } else if (value instanceof ItemStack stack) {
            tooltip.add(JadeUI.item(stack));
        }
    }

    private Object decode(RegistryAccess registryAccess, CompoundTag compoundTag) {
        byte type = compoundTag.getByteOr("type_field", (byte) 0);

        switch (type) {
            case 0:
                return compoundTag.getStringOr("value_field", "");
            case 1:
                return compoundTag.getIntOr("value_field", 0);
            case 2:
                return compoundTag.getDoubleOr("value_field", 0.0D);
            case 3:
                return compoundTag.read("value_field", ItemStack.OPTIONAL_CODEC,
                        registryAccess.createSerializationContext(NbtOps.INSTANCE)).orElse(ItemStack.EMPTY);
            case 4:
                return compoundTag.getShortOr("value_field", (short) 0);
            case 5:
                int progress = compoundTag.getIntOr("value_field", 0);
                int max = compoundTag.getIntOr("value_field1", 0);
                String suffix = compoundTag.getStringOr("value_field2", "");
                int r = compoundTag.getIntOr("value_field3", 0);
                int g = compoundTag.getIntOr("value_field4", 0);
                int b = compoundTag.getIntOr("value_field5", 0);
                String prefix = compoundTag.getStringOr("value_field7", "");
                return new Progress(progress, max, suffix, r, g, b, prefix);
            default:
                return null;
        }
    }
}
