package com.denfop.items.book;

import com.denfop.api.guidebook.GuideBookCore;
import com.denfop.api.guidebook.Quest;
import com.denfop.api.guidebook.QuestProgress;
import com.denfop.events.client.EventAutoQuests;
import com.denfop.api.widget.FluidDefaultWidget;
import com.denfop.api.widget.ItemStackWidget;
import com.denfop.api.widget.ItemWidget;
import com.denfop.api.widget.QuestJeiBridge;
import com.denfop.api.widget.ScrollDirection;
import com.denfop.network.packet.PacketUpdateCompleteQuest;
import com.denfop.network.packet.PacketUpdateSkipQuest;
import com.denfop.utils.Localization;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Objects;

import static com.denfop.items.book.ScreenBook.background1;

public class GuideQuest {

    private final Quest quest;
    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private final Player player;
    private final int tab;
    private final int id;
    private int offsetX1 = 0, offsetY1 = 0;
    private int maxPage = 1;
    private int page = 1;
    private int maxItemPage = 1;
    private int itemPage = 1;
    private int lastMouseX1, lastMouseY1;
    private boolean hover = false;
    private boolean hoverBookMark = false;
    private boolean hoverButton = false;
    private boolean hoverSkip;

    public GuideQuest(Quest quest, int tab, int id) {
        this.quest = quest;
        this.x = 25;
        this.y = 25;
        this.width = 208;
        this.height = 176;
        this.tab = tab;
        this.id = id;
        this.player = null;
    }

    public GuideQuest(Quest quest, Player player, int tab, int id) {
        this.quest = quest;
        this.x = 25;
        this.y = 25;
        this.tab = tab;
        this.id = id;
        this.width = 208;
        this.height = 176;
        this.player = player;
    }

    private boolean canComplete(Player player) {
        return canAttempt(player) && (QuestProgress.informational(quest) || QuestProgress.matches(player, quest));
    }

    private boolean canAttempt(Player player) {
        return player != null && QuestProgress.canAttempt(EventAutoQuests.progress(player.getUUID()), tabKey(), quest);
    }

    private boolean containsSkip(int mouseX, int mouseY) {
        int left = x + offsetX1 + 50;
        int top = y + offsetY1 + 42;
        return mouseX >= left && mouseX < left + 138 && mouseY >= top && mouseY < top + 14;
    }

    String tabKey() {
        return GuideBookCore.instance.getGuideTabs().get(tab).unLocalized;
    }

    public void drawForegroundLayer(ScreenBook guiIU, GuiGraphicsExtractor poseStack, int x, int y) {
        int startX = x;
        int startY = y;
        hoverSkip = containsSkip(x, y);
        if (startX >= this.x + offsetX1 + 191 && startX <= this.x + offsetX1 + 191 + 13 && startY >= this.y + offsetY1 + 4 && startY <= this.y + offsetY1 + 15) {
            hover = true;
        } else {
            hover = false;
        }
        if (startX >= this.x + offsetX1 + 15 && startX <= this.x + offsetX1 + 34 && startY >= this.y + offsetY1 + 37 && startY <= this.y + offsetY1 + 55) {
            hoverButton = true;
        } else {
            hoverButton = false;
        }
        if (startX >= this.x + offsetX1 + 195 && startX <= this.x + offsetX1 + 195 + 11 && startY >= this.y + offsetY1 + 17 && startY <= this.y + offsetY1 + 17 + 11) {
            hoverBookMark = true;
        } else {
            hoverBookMark = false;
        }
        int j = -1;
        int size = quest.itemStacks.size() + quest.fluidStacks.size();
        poseStack.nextStratum();
        for (int i = (itemPage - 1) * 11; i < Math.min((itemPage) * 11, size); i++) {
            j++;
            if (i < quest.itemStacks.size()) {
                final int finalI = i;
                new ItemStackWidget(
                        guiIU,
                        this.x + offsetX1 + 6 + j * 18,
                        this.y + offsetY1 + 64,
                        () -> quest.itemStacks.get(finalI)
                ).drawForeground(poseStack,
                        x,
                        y
                );
            } else {
                final int finalI = i - quest.itemStacks.size();
                new FluidDefaultWidget(
                        guiIU,
                        this.x + offsetX1 + 6 + j * 18,
                        this.y + offsetY1 + 64,
                        quest.fluidStacks.get(finalI)
                ).drawForeground(poseStack,
                        x,
                        y
                );

            }
        }
    }

    boolean showRequirementRecipes(int mouseX, int mouseY, boolean uses) {
        if (QuestProgress.MAIN_TAB.equals(tabKey())) return false;
        int x = mouseX - (this.x + offsetX1 + 6);
        int y = mouseY - (this.y + offsetY1 + 64);
        if (x < 0 || x >= 11 * 18 || y < 0 || y >= 18) return false;
        int index = (itemPage - 1) * 11 + x / 18;
        if (index < quest.itemStacks.size()) {
            return QuestJeiBridge.showItem(quest.itemStacks.get(index), uses);
        }
        index -= quest.itemStacks.size();
        return index < quest.fluidStacks.size() && QuestJeiBridge.showFluid(quest.fluidStacks.get(index), uses);
    }

    public boolean isRemove(int x, int y) {
        int startX = x;
        int startY = y;
        return startX >= this.x + offsetX1 + 191 && startX <= this.x + offsetX1 + 191 + 13 && startY >= this.y + offsetY1 + 4 && startY <= this.y + offsetY1 + 15;
    }

    public int getLastMouseX1() {
        return lastMouseX1;
    }

    public void setLastMouseX1(final int lastMouseX1) {
        this.lastMouseX1 = lastMouseX1;
    }

    public int getLastMouseY1() {
        return lastMouseY1;
    }

    public void setLastMouseY1(final int lastMouseY1) {
        this.lastMouseY1 = lastMouseY1;
    }

    public int getOffsetX1() {
        return offsetX1;
    }

    public void setOffsetX1(final int offsetX1) {
        this.offsetX1 = offsetX1;
    }

    public int getOffsetY1() {
        return offsetY1;
    }

    public void setOffsetY1(final int offsetY1) {
        this.offsetY1 = offsetY1;
    }

    public boolean is(int x, int y) {
        int tempX = this.x + offsetX1;
        int tempy = this.y + offsetY1;
        return tempX <= x && tempy <= y && y <= tempy + height && x <= tempX + width;
    }

    public void drawBackgroundLayer(ScreenBook guiIU, GuiGraphicsExtractor poseStack, int mouseX, int mouseY, boolean isComplete) {
        guiIU.bindTexture(background1);
        guiIU.drawTexturedModalRect(poseStack, mouseX + x + offsetX1, mouseY + y + offsetY1, 0, 0, width, height);
        if (hover) {
            guiIU.drawTexturedModalRect(poseStack, mouseX + x + offsetX1 + 191, mouseY + y + offsetY1 + 4, 243, 12, 13, 12);
        } else {
            guiIU.drawTexturedModalRect(poseStack, mouseX + x + offsetX1 + 191, mouseY + y + offsetY1 + 4, 243, 0, 13, 12);

        }
        if (isComplete) {
            guiIU.drawTexturedModalRect(poseStack, mouseX + x + offsetX1 + 15, mouseY + y + offsetY1 + 37, 236, 85, 20, 19);
        } else {
            if (canComplete(player)) {
                if (!hoverButton) {
                    guiIU.drawTexturedModalRect(poseStack, mouseX + x + offsetX1 + 15, mouseY + y + offsetY1 + 37, 236, 25, 20, 19);
                } else {
                    guiIU.drawTexturedModalRect(poseStack, mouseX + x + offsetX1 + 15, mouseY + y + offsetY1 + 37, 236, 45, 20, 19);
                }
            } else {
                guiIU.drawTexturedModalRect(poseStack, mouseX + x + offsetX1 + 15, mouseY + y + offsetY1 + 37, 236, 65, 20, 19);

            }
        }

        if (canAttempt(player) && !QuestProgress.informational(quest)) {
            int left = mouseX + x + offsetX1 + 50;
            int top = mouseY + y + offsetY1 + 42;
            guiIU.drawTexturedModalRect(poseStack, left, top, 68, hoverSkip ? 201 : 182, 138, 14);
            String label = Localization.translate("iu.quest.task.skip");
            guiIU.drawString(poseStack, ChatFormatting.GREEN + label,
                    left + (138 - guiIU.getStringWidth(label)) / 2, top + 3, 0);
        }

        String name = quest.getLocalizedName();
        int textWidth = guiIU.getStringWidth(name);
        float scale = 1.0f;


        if (textWidth > 120) {
            scale = 120f / textWidth;
        }

        org.joml.Matrix3x2fStack pose = poseStack.pose();
        pose.pushMatrix();
        pose.scale(scale, scale);


        int centerX = mouseX + x + offsetX1 + 5 + width / 2;
        int textX = (int) ((centerX / scale) - (textWidth / 2.0f));
        int textY = (int) ((mouseY + y + offsetY1 + 5) / scale);


        poseStack.text(Minecraft.getInstance().font, ChatFormatting.WHITE + name, textX, textY, 0xFF000000, false);
        pose.scale(1 / scale, 1 / scale);
        pose.popMatrix();
        guiIU.drawString(poseStack, ChatFormatting.GREEN +
                        Localization.translate("iu.quest.task." + quest.typeQuest.name().toLowerCase()),
                mouseX + x + offsetX1 + 5 + width / 2 - guiIU.getStringWidth("iu.quest.task." + quest.typeQuest.name().toLowerCase()) / 2,
                mouseY + y + offsetY1 + 25, 0
        );

        new ItemWidget(guiIU, x + offsetX1 + 17, y + offsetY1 + 16, () -> quest.icon).drawBackground(poseStack, mouseX, mouseY);
        List<String> lines = guiIU.splitTextToLines(quest.getLocalizedDescription(), width - 15, 1
        );
        maxPage = Math.max(1, lines.size() - 6);
        maxItemPage = Math.max(1, 1 + (quest.fluidStacks.size() + quest.itemStacks.size()) / 11);

        guiIU.drawTextInCanvasWithScissor(poseStack,
                quest.getLocalizedDescription(),
                mouseX + x + offsetX1 + 6,
                mouseY + y + offsetY1 + 90,
                width - 15,
                70,
                page
        );
        guiIU.drawString(poseStack, page + "/" + maxPage,
                mouseX + x + offsetX1 + 5 + width / 2 - guiIU.getStringWidth(page + "/" + maxPage) / 2,
                mouseY + y + offsetY1 + 162, 0
        );
        guiIU.bindTexture(background1);
        int scroll = (int) Math.ceil(71D / (maxPage));
        guiIU.drawTexturedModalRect(poseStack, mouseX + x + offsetX1 + 200,
                mouseY + y + offsetY1 + 94 + (page - 1) * 71 / (maxPage),
                232,
                1,
                3,
                scroll);
        scroll = (int) Math.ceil(11D / (maxItemPage));
        guiIU.drawTexturedModalRect(poseStack,
                mouseX + x + offsetX1 + 200,
                mouseY + y + offsetY1 + 67 + (itemPage - 1) * 11 / (maxItemPage),
                232,
                1,
                3,
                scroll
        );
        int j = -1;
        int size = quest.itemStacks.size() + quest.fluidStacks.size();
        for (int i = (itemPage - 1) * 11; i < Math.min((itemPage) * 11, size); i++) {
            j++;
            if (i < quest.itemStacks.size()) {
                final int finalI = i;
                new ItemStackWidget(
                        guiIU,
                        x + offsetX1 + 6 + j * 18,
                        y + offsetY1 + 64,
                        () -> quest.itemStacks.get(finalI)
                ).drawBackground(poseStack, mouseX, mouseY);
            } else {
                final int finalI = i - quest.itemStacks.size();
                new FluidDefaultWidget(guiIU, x + offsetX1 + 6 + j * 18, y + offsetY1 + 64, quest.fluidStacks.get(finalI)).drawBackground(
                        poseStack, mouseX,
                        mouseY
                );

            }
        }
        guiIU.bindTexture(background1);
        guiIU.drawTexturedModalRect(poseStack,
                mouseX + x + offsetX1 + 195,
                mouseY + y + offsetY1 + 17,
                245,
                149,
                11,
                11
        );


        if (((ScreenBook<?>) guiIU).hasBookMark(tab, id)) {
            guiIU.drawTexturedModalRect(poseStack,
                    mouseX + x + offsetX1 + 195,
                    mouseY + y + offsetY1 + 17,
                    245,
                    122,
                    11,
                    11
            );
            if (hoverBookMark) {
                guiIU.drawTexturedModalRect(poseStack,
                        mouseX + x + offsetX1 + 194,
                        mouseY + y + offsetY1 + 16,
                        244,
                        134,
                        11,
                        13
                );
            }
        } else {
            guiIU.drawTexturedModalRect(poseStack,
                    mouseX + x + offsetX1 + 195,
                    mouseY + y + offsetY1 + 17,
                    245,
                    149,
                    11,
                    11
            );
            if (hoverBookMark) {
                guiIU.drawTexturedModalRect(poseStack,
                        mouseX + x + offsetX1 + 194,
                        mouseY + y + offsetY1 + 16,
                        244,
                        108,
                        11,
                        13
                );
            }
        }
    }

    public boolean isTextFields(int x, int y) {
        int tempX = this.x + offsetX1 + 6;
        int tempy = this.y + offsetY1 + 90;
        return tempX <= x && tempy <= y && y <= tempy + 90 + 70 && x <= tempX + width;
    }

    public void scroll(ScrollDirection direction) {
        if (direction == ScrollDirection.down) {
            page++;
            page = Math.min(page, maxPage);
        } else {
            page--;
            page = Math.max(1, page);

        }
    }

    public void scrollItem(ScrollDirection direction) {
        if (direction == ScrollDirection.down) {
            itemPage++;
            itemPage = Math.min(itemPage, maxItemPage);
        } else {
            itemPage--;
            itemPage = Math.max(1, itemPage);

        }
    }

    public Quest getQuest() {
        return quest;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null) {
            return false;
        }
        if (o instanceof Quest) {
            Quest that = (Quest) o;
            return Objects.equals(quest, that);
        } else if (o instanceof GuideQuest) {
            GuideQuest that = (GuideQuest) o;
            return Objects.equals(quest, that.quest);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hash(quest);
    }

    public boolean isItems(int x, int y) {
        int tempX = this.x + offsetX1 + 6;
        int tempy = this.y + offsetY1 + 63;
        return tempX <= x && tempy <= y && y <= tempy + 20 && x <= tempX + width;
    }

    public boolean canScroll(ScrollDirection direction) {
        int page = this.page;
        if (direction == ScrollDirection.down) {
            page++;
            page = Math.min(page, maxPage);
        } else {
            page--;
            page = Math.max(1, page);

        }
        return page != this.page;
    }

    public boolean canScrollItem(ScrollDirection direction) {
        int itemPage = this.itemPage;
        if (direction == ScrollDirection.down) {
            itemPage++;
            itemPage = Math.min(itemPage, maxItemPage);
        } else {
            itemPage--;
            itemPage = Math.max(1, itemPage);

        }
        return itemPage != this.itemPage;
    }

    public boolean isComplete(Player player) {
        return hoverButton && canComplete(player);
    }

    public void complete(Player player) {
        new PacketUpdateCompleteQuest(player, tabKey(), quest.unLocalizedName);
    }

    public boolean skip(Player player, int mouseX, int mouseY) {
        if (!containsSkip(mouseX, mouseY) || !canAttempt(player) || QuestProgress.informational(quest)) return false;
        new PacketUpdateSkipQuest(player, tabKey(), quest.unLocalizedName);
        return true;
    }

    public boolean isBookMark(Player player, int tab) {
        return hoverBookMark;
    }

    public void bookMark(ScreenBook book, int tab) {
        if (book.hasBookMark(this.tab, id)) {
            book.removeBookMark(this.tab, id);
        } else {
            book.addBookMark(this.tab, id);
        }
    }
}
