package com.denfop.toast;

import com.denfop.api.guidebook.Quest;
import com.denfop.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class GuideToast implements Toast {

    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("toast/advancement");
    private final Quest quest;
    private Visibility wantedVisibility = Visibility.SHOW;

    public GuideToast(Quest quest) {
        this.quest = quest;
    }

    @Override
    public Visibility getWantedVisibility() {
        return wantedVisibility;
    }

    @Override
    public void update(ToastManager manager, long time) {
        wantedVisibility = time >= 5000L ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long time) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, this.width(), this.height());
        ItemStack icon = quest.icon;
        graphics.fakeItem(icon, 8, 8);
        graphics.text(font, ChatFormatting.GOLD + Localization.translate("iu.quest.completed"), 30, 7, -1, false);
        graphics.text(font, quest.getLocalizedName(), 30, 18, -1, false);
    }
}
