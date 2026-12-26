package com.denfop.items.panel;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.solar.EnumSolarType;
import com.denfop.api.solar.ISolarItem;
import com.denfop.blocks.ISubEnum;
import com.denfop.items.ItemMain;
import com.denfop.utils.Localization;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class ItemDayNightSolarPanelGlass<T extends Enum<T> & ISubEnum> extends ItemMain<T> implements ISolarItem {
    public ItemDayNightSolarPanelGlass(T element) {
        super(new Item.Properties(), element);
    }

    @Override
    public void appendHoverText(ItemStack p_41421_, @Nullable TooltipContext p_41422_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_41422_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.literal(Localization.translate("iu.minipanel.generating") + this.getGenerationValue(this.getElement().getId()) + " EF/t"));
        p_41423_.accept(Component.literal(Localization.translate("iu.minipanel.jei")));
        p_41423_.accept(Component.literal(Localization.translate("iu.minipanel.jei1") + Localization.translate(new ItemStack(IUItem.basemachine2.getItem(91), 1).getItem().getDescriptionId())));
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ItemTab;
    }

    @Override
    public Identifier getResourceLocation(int meta) {
        return Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/daynight/" + Types.getFromID(this.getElement().getId()).getName() + ".png"
        );
    }

    @Override
    public EnumSolarType getType() {
        return EnumSolarType.DAY_NIGHT;
    }

    @Override
    public double getGenerationValue(final int damage) {
        return 0.25 * Math.pow(2, damage);
    }

    public enum Types implements ISubEnum {
        adv(0),
        hyb(1),
        ult(2),
        qua(3),
        spe(4),
        pro(5),
        sin(6),
        adm(7),
        pho(8),
        neu(9),
        bar(10),
        adr(11),
        gra(12),
        kvr(13),
        ;

        private final String name;
        private final int ID;

        Types(final int ID) {
            this.name = this.name().toLowerCase(Locale.US);
            this.ID = ID;
        }

        public static Types getFromID(final int ID) {
            return values()[ID % values().length];
        }

        public String getName() {
            return this.name;
        }

        @Override
        public String getMainPath() {
            return "daynight_solar_panel_glass";
        }

        public int getId() {
            return this.ID;
        }
    }
}
