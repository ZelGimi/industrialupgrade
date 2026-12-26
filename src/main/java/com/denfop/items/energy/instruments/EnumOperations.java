package com.denfop.items.energy.instruments;

import com.denfop.utils.Localization;
import net.minecraft.ChatFormatting;

public enum EnumOperations {
    DEFAULT("message.ultDDrill.mode.normal", "message.description.normal", ChatFormatting.GREEN, 1, 1, 1),
    BIGHOLES("message.ultDDrill.mode.bigHoles", "message.description.bigHoles", ChatFormatting.AQUA, 3, 3,
            1),
    MEGAHOLES("message.ultDDrill.mode.bigHoles1", "message.description.bigHoles1", ChatFormatting.LIGHT_PURPLE,
            5, 5, 1),
    ULTRAHOLES("message.ultDDrill.mode.bigHoles2", "message.description.bigHoles2", ChatFormatting.DARK_PURPLE,
            7, 7, 1),

    ORE("message.ultDDrill.mode.pickaxe", "message.description.pickaxe", ChatFormatting.DARK_AQUA, 1, 1, 1),
    TREE("message.ultDDrill.mode.treemode", "message.description.treemode", ChatFormatting.DARK_GREEN, 1, 1,
            1),
    TUNNEL("message.ultDDrill.mode.tunel", "message.description.tunel", ChatFormatting.BLUE, 1, 1, 13),
    SHEARS("message.ultDDrill.mode.shears", "message.description.shears", ChatFormatting.DARK_GREEN, 1, 1,
            1);

    private final String name_mode;
    private final String description;
    private final ChatFormatting textFormatting;
    private final int area_x;
    private final int area_y;
    private final int area_z;

    EnumOperations(String localization, String description, ChatFormatting textFormatting, int area_x, int area_y,
            int area_z) {
        this.name_mode = localization;
        this.description = description;
        this.textFormatting = textFormatting;
        this.area_x = area_x;
        this.area_y = area_y;
        this.area_z = area_z;
    }

    public int getArea_x() {
        return area_x;
    }

    public int getArea_y() {
        return area_y;
    }

    public int getArea_z() {
        return area_z;
    }

    public ChatFormatting getTextFormatting() {
        return textFormatting;
    }

    public String getDescription() {
        return Localization.translate(description);
    }

    public String getName_mode() {
        return Localization.translate(name_mode);
    }
}
