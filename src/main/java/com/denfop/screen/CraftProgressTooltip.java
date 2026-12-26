package com.denfop.screen;

import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;

import java.util.List;

final class CraftProgressTooltip {
    private CraftProgressTooltip() {}

    static void add(List<String> lines, long initial, int remaining, boolean fluid) {
        if (initial <= 0 || remaining < 0 || remaining > initial) {
            return;
        }
        String unit = fluid ? " mB" : "";
        lines.add(Localization.translate("iu.autocraft.progress.completed",
                ModUtils.getString(initial - remaining) + unit, ModUtils.getString(initial) + unit));
    }
}
