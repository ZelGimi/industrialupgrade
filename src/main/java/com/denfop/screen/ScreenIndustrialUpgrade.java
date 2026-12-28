package com.denfop.screen;

import net.minecraft.client.input.MouseButtonEvent;
import com.denfop.Constants;
import com.mojang.datafixers.util.Either;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.upgrades.IUpgradableBlock;
import com.denfop.api.upgrades.IUpgradeItem;
import com.denfop.api.upgrades.UpgradableProperty;
import com.denfop.api.upgrades.UpgradeRegistry;
import com.denfop.api.widget.*;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.SlotInvSlot;
import com.denfop.client.gui.GuiDraw;
import com.denfop.recipe.IInputItemStack;
import com.denfop.utils.Keyboard;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static com.denfop.client.gui.GuiDraw.legacyTextColor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;

import java.awt.*;
import java.util.List;
import java.util.Queue;
import java.util.*;

public abstract class ScreenIndustrialUpgrade<
                T extends ContainerMenuBase<? extends CustomWorldContainer>>
        extends AbstractContainerScreen<T>
        implements MenuAccess<T>, CustomWorldContainer.MenuScreen {

    public static Identifier currentTexture;

    public final T container;
    protected final List<ScreenWidget> elements;
    private final Queue<Tooltip> queuedTooltips;
    private final List<ItemStack> upgradeTooltipItems = new ArrayList<>();
    private String upgradeTooltipTitle;
    private int upgradeTooltipX;
    private int upgradeTooltipY;
    public int guiLeft;
    public int guiTop;
    public Component title;

    public ScreenIndustrialUpgrade(T container) {
        this(container, 176, 166);
    }

    public ScreenIndustrialUpgrade(T container, int ySize) {
        this(container, 176, ySize);
    }

    public ScreenIndustrialUpgrade(T container, int imageWidth, int imageHeight) {
        super(container, container.getInventory(), Component.empty(), imageWidth, imageHeight);
        this.container = container;
        this.queuedTooltips = new ArrayDeque<>();
        this.elements = new ArrayList<>();
    }

    private static List<ItemStack> getCompatibleUpgrades(IUpgradableBlock block) {
        ArrayList<ItemStack> ret = new ArrayList<>();
        Set<UpgradableProperty> properties = block.getAllPossibleUpgradableProperties();

        for (final ItemStack stack : UpgradeRegistry.getUpgrades()) {
            IUpgradeItem item = (IUpgradeItem) stack.getItem();
            if (item.isSuitableFor(stack, properties)) {
                ret.add(stack);
            }
        }

        return ret;
    }

    public static void bindTexture(Identifier resourceLocation) {
        currentTexture = resourceLocation;
    }

    public static void bindTexture(int i, Identifier resourceLocation) {
        currentTexture = resourceLocation;
    }

    public void drawSplitString(
            GuiGraphicsExtractor poseStack,
            Font font,
            String str,
            int x,
            int y,
            int wrapWidth,
            int textColor) {
        List<FormattedCharSequence> strs = font.split(FormattedText.of(str), wrapWidth);
        for (FormattedCharSequence s : strs) {
            poseStack.text(font, s, x, y, legacyTextColor(textColor), false);
            y += 9;
        }
    }

    public void changeParams() {}

    public void drawSplitString(
            GuiGraphicsExtractor poseStack,
            String str,
            int x,
            int y,
            int wrapWidth,
            int textColor) {
        List<FormattedCharSequence> strs = font.split(FormattedText.of(str), wrapWidth);
        for (FormattedCharSequence s : strs) {
            poseStack.text(font, s, x, y, legacyTextColor(textColor), false);
            y += 9;
        }
    }

    public float adjustTextScale(
            String text, int canvasWidth, int canvasHeight, float scale, float scaleStep) {
        float newScale = scale;
        float min = 70;
        float max = 0;
        boolean prevScaleDecrease = false;
        boolean prevScaleIncrease = false;

        while (true) {
            if (newScale < min) min = newScale;
            if (newScale > max) max = newScale;

            List<String> lines = splitTextToLines(text, canvasWidth, newScale);

            int totalTextHeight = (int) (lines.size() * font.lineHeight * newScale);

            if (isTextTooLarge(lines, canvasWidth, canvasHeight, newScale)) {
                newScale *= 1 - scaleStep;
                prevScaleDecrease = true;
                if (prevScaleIncrease) {
                    newScale = (min + max) * 0.95f / 2;
                    break;
                }
            } else if (totalTextHeight < canvasHeight * 0.8F) {
                prevScaleIncrease = true;
                newScale *= (1 + scaleStep);
                if (prevScaleDecrease) {
                    newScale = (min + max) * 1.2f / 2;
                    break;
                }
            } else {
                break;
            }
        }

        return newScale;
    }

    public boolean isTextTooLarge(
            List<String> lines, int canvasWidth, int canvasHeight, float scale) {
        int totalHeight = (int) (lines.size() * font.lineHeight * scale);

        for (String line : lines) {
            int lineWidth = (int) (font.width(line) * scale);
            if (lineWidth > canvasWidth) return true;
        }

        return totalHeight > canvasHeight;
    }

    public List<String> wrapTextWithNewlines(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String[] paragraphs = text.split("\n");

        for (String paragraph : paragraphs) {
            lines.addAll(wrapText(paragraph, maxWidth));
        }

        return lines;
    }

    public List<String> wrapText(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder currentLine = new StringBuilder();
        String[] words = text.split(" ");

        for (String word : words) {
            if (font.width(currentLine + word) <= maxWidth) {
                currentLine.append(word).append(" ");
            } else {
                lines.add(currentLine.toString().trim());
                currentLine.setLength(0);
                currentLine.append(word).append(" ");
            }
        }

        if (currentLine.length() > 0) {
            lines.add(currentLine.toString().trim());
        }

        return lines;
    }

    public void drawTextInCanvas(
            GuiGraphicsExtractor graphics,
            String text,
            int canvasX,
            int canvasY,
            int canvasWidth,
            int canvasHeight,
            float scale) {
        int maxWidth = (int) (canvasWidth / scale);
        int lineHeight = (int) (font.lineHeight * scale);
        int x = canvasX;
        int y = canvasY;
        org.joml.Matrix3x2fStack poseStack = graphics.pose();
        List<String> lines = wrapTextWithNewlines(text, maxWidth);

        for (String line : lines) {
            if (y + lineHeight > canvasY + canvasHeight) break;

            poseStack.pushMatrix();
            poseStack.scale(scale, scale);
            graphics.text(font, line, (int) (x / scale), (int) (y / scale), 0xFFFFFFFF, false);
            poseStack.popMatrix();

            y += lineHeight;
        }
    }

    public void drawTextInCanvas(
            GuiGraphicsExtractor graphics,
            String text,
            int canvasX,
            int canvasY,
            int canvasWidth,
            int canvasHeight,
            float scale,
            int color) {
        int maxWidth = (int) (canvasWidth / scale);
        int lineHeight = (int) (font.lineHeight * scale);
        int x = canvasX;
        int y = canvasY;

        List<String> lines = wrapTextWithNewlines(text, maxWidth);
        org.joml.Matrix3x2fStack poseStack = graphics.pose();
        for (String line : lines) {
            if (y + lineHeight > canvasY + canvasHeight) break;

            poseStack.pushMatrix();
            poseStack.scale(scale, scale);
            graphics.text(
                    font,
                    line,
                    (int) (x / scale),
                    (int) (y / scale),
                    legacyTextColor(color),
                    false);
            poseStack.popMatrix();

            y += lineHeight;
        }
    }

    public List<String> splitTextToLines(String text, int canvasWidth, float scale) {
        List<String> lines = new ArrayList<>();
        String[] manualLines = text.split("\n");

        for (String manualLine : manualLines) {
            StringBuilder currentLine = new StringBuilder();
            String[] words = manualLine.split(" ");

            for (String word : words) {
                String testLine = currentLine.length() == 0 ? word : currentLine + " " + word;
                int lineWidth = (int) (font.width(testLine) * scale);

                if (lineWidth > canvasWidth) {
                    lines.add(currentLine.toString());
                    currentLine = new StringBuilder(word);
                } else {
                    currentLine.append(currentLine.isEmpty() ? word : " " + word);
                }
            }

            if (!currentLine.isEmpty()) {
                lines.add(currentLine.toString());
            }
        }

        return lines;
    }

    public final T getContainer() {
        return this.menu;
    }

    public final int guiLeft() {
        return this.leftPos;
    }

    public final int guiTop() {
        return this.topPos;
    }

    public final Slot getFocusedSlot() {
        return this.hoveredSlot;
    }

    public boolean isHovering(Slot p_97775_, double p_97776_, double p_97777_) {
        return this.isHovering(p_97775_.x, p_97775_.y, 16, 16, p_97776_, p_97777_);
    }

    public void renderItemTooltipGrid(
            GuiGraphicsExtractor graphics, List<IInputItemStack> items, int mouseX, int mouseY) {
        if (items.isEmpty()) {
            return;
        }
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();

        int itemSize = 18;
        int padding = 6;
        int maxColumns = Math.min(12, Math.max(1, (screenWidth - 20) / itemSize));
        int columns = Math.min(maxColumns, items.size());

        int itemsPerRow = columns;
        int maxRows = Math.max(1, (screenHeight - 40) / itemSize);
        int itemsPerPage = itemsPerRow * maxRows;

        int totalPages = (int) Math.ceil((double) items.size() / itemsPerPage);

        if (totalPages <= 0) totalPages = 1;
        int currentPage = (int) ((System.currentTimeMillis() / 2000L) % totalPages);

        int startIndex = currentPage * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, items.size());
        List<IInputItemStack> visibleItems = items.subList(startIndex, endIndex);

        int rows = (int) Math.ceil((double) visibleItems.size() / columns);

        int tooltipWidth = columns * itemSize + padding * 2;
        int tooltipHeight = rows * itemSize + padding * 2;

        int x = mouseX + 12;
        int y = mouseY - 12;

        if (x + tooltipWidth > screenWidth) x = screenWidth - tooltipWidth - 4;
        if (y + tooltipHeight > screenHeight) y = screenHeight - tooltipHeight - 4;
        if (x < 4) x = 4;
        if (y < 4) y = 4;

        graphics.nextStratum();
        TooltipRenderUtil.extractTooltipBackground(
                graphics, x, y, tooltipWidth, tooltipHeight, null);

        long tick = System.currentTimeMillis() / 1000L;

        for (int i = 0; i < visibleItems.size(); i++) {
            int col = i % columns;
            int row = i / columns;
            int drawX = x + padding + col * itemSize;
            int drawY = y + padding + row * itemSize;

            List<ItemStack> stacks = visibleItems.get(i).getInputs();
            if (!stacks.isEmpty()) {
                graphics.item(stacks.get((int) (tick % stacks.size())), drawX, drawY);
            }
        }
    }

    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.guiLeft = leftPos;
        this.guiTop = topPos;
        this.extractTransparentBackground(graphics);
    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBg(graphics, partialTick, mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        @SuppressWarnings({"deprecation", "removal"})
        Slot hovered = this.getSlotUnderMouse();
        if (hovered instanceof SlotInvSlot input
                && input.inventory.hasItemList()
                && !input.hasItem()
                && Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            renderItemTooltipGrid(
                    graphics, input.inventory.getStacks(input.index), mouseX + 5, mouseY + 5);
        }
        flushTooltips(graphics);
        renderUpgradeTooltip(graphics);
        changeParams();
    }

    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
        if (canRenderSlot(slot)) {
            super.extractSlot(graphics, slot, mouseX, mouseY);
        }
    }

    protected static final int MONITOR_SLOT_HIGHLIGHT = 0x80FFFFFF;

    protected static void renderSlotHighlight(
            GuiGraphicsExtractor graphics, int x, int y, int z, int color) {
        graphics.fill(x, y, x + 16, y + 16, color);
    }

    protected void renderBg(
            @NotNull GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        if (this.title == null) this.title = Component.empty();
        this.drawBackgroundAndTitle(
                graphics, partialTick, mouseX - this.leftPos, mouseY - this.topPos);
        for (ScreenWidget element : this.elements) {
            ScreenWidget guiElement = element;
            if (guiElement.visible()) {
                guiElement.drawBackground(graphics, this.guiLeft, this.guiTop);
            }
        }
    }

    public void drawItemStack(GuiGraphicsExtractor graphics, int x, int y, ItemStack stack) {
        graphics.item(stack, x + this.guiLeft(), y + this.guiTop());
        graphics.itemDecorations(this.font, stack, x + this.guiLeft(), y + this.guiTop());
    }

    public void drawItemStack(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
        graphics.item(stack, x + this.guiLeft(), y + this.guiTop());
        graphics.itemDecorations(this.font, stack, x + this.guiLeft(), y + this.guiTop());
    }

    public boolean canRenderSlot(Slot slot) {
        return true;
    }

    protected void drawBackgroundAndTitle(
            @NotNull GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        bindTexture(this.getTexture());
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                currentTexture,
                leftPos,
                topPos,
                0,
                0,
                imageWidth,
                imageHeight,
                256,
                256);
        graphics.centeredText(font, this.title, this.imageWidth / 2, 6, 0xFF404040);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        renderLabels(graphics, mouseX, mouseY);
    }

    protected void renderLabels(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.drawForegroundLayer(graphics, mouseX - this.leftPos, mouseY - this.topPos);
    }

    protected void draw(GuiGraphicsExtractor poseStack, String s, int i, int i1, int i2) {
        poseStack.text(Minecraft.getInstance().font, s, i, i1, legacyTextColor(i2), false);
    }

    protected void draw(
            GuiGraphicsExtractor poseStack, FormattedCharSequence s, int i, int i1, int i2) {
        poseStack.text(Minecraft.getInstance().font, s, i, i1, legacyTextColor(i2), false);
    }

    protected void draw(GuiGraphicsExtractor poseStack, Component s, int i, int i1, int i2) {
        poseStack.text(Minecraft.getInstance().font, s, i, i1, legacyTextColor(i2), false);
    }

    protected void drawForegroundLayer(
            @NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.menu.base instanceof IUpgradableBlock) {
            queueMachineUpgradeTooltip(mouseX, mouseY);
        }

        for (ScreenWidget element : this.elements) {
            ScreenWidget guiElement = element;
            if (guiElement.visible()) {
                guiElement.drawForeground(graphics, mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double d, double d2, double d4, double d3) {
        ScrollDirection scrollDirection =
                d3 != 0.0
                        ? (d3 < 0.0 ? ScrollDirection.down : ScrollDirection.up)
                        : ScrollDirection.stopped;

        final List<Renderable> listButton = this.renderables;
        for (Renderable button : listButton) {
            if (button instanceof VerticalSliderListWidget) {
                VerticalSliderListWidget slider = (VerticalSliderListWidget) button;
                if (scrollDirection != ScrollDirection.stopped) {

                    slider.handleMouseWheel(scrollDirection, (int) (d), (int) (d2));
                }
            }
            if (button instanceof SliderWidget) {
                SliderWidget slider = (SliderWidget) button;
                if (scrollDirection != ScrollDirection.stopped) {

                    slider.handleMouseWheel(scrollDirection, (int) (d), (int) (d2));
                }
            }
            if (button instanceof VerticalSliderWidget) {
                VerticalSliderWidget slider = (VerticalSliderWidget) button;
                if (scrollDirection != ScrollDirection.stopped) {
                    slider.handleMouseWheel(scrollDirection, (int) (d), (int) (d2));
                }
            }
        }
        return super.mouseScrolled(d, d2, d4, d3);
    }

    protected void onIndustrialClick(MouseButtonEvent mouseEvent, boolean doubleClick) {
        for (Renderable widget : this.renderables) {
            if (widget instanceof GuiEventListener && !this.children().contains(widget)) {
                ((GuiEventListener) widget).mouseClicked(mouseEvent, doubleClick);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean doubleClick) {
        int localX = (int) (mouseEvent.x() - this.leftPos);
        int localY = (int) (mouseEvent.y() - this.topPos);
        MouseButton mouseButton = MouseButton.get(mouseEvent.button());
        boolean handled = false;

        for (ScreenWidget element : this.elements) {
            if (element.visible()) {
                handled |= element.onMouseClick(localX, localY, mouseButton);
            }
        }

        if (handled) {
            return true;
        }

        onIndustrialClick(mouseEvent, doubleClick);
        return super.mouseClicked(mouseEvent, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent mouseEvent, double d3, double d4) {
        for (Renderable widget : this.renderables) {
            if (widget instanceof GuiEventListener) {
                ((GuiEventListener) widget).mouseDragged(mouseEvent, d3, d4);
            }
        }

        return super.mouseDragged(mouseEvent, d3, d4);
    }

    public void drawTexturedRect(
            GuiGraphicsExtractor graphics,
            double x,
            double y,
            double width,
            double height,
            double texX,
            double texY) {
        this.drawTexturedRect(graphics, x, y, width, height, texX, texY, false);
    }

    public void drawTexturedRect(
            GuiGraphicsExtractor graphics,
            double x,
            double y,
            double width,
            double height,
            double texX,
            double texY,
            boolean mirrorX) {
        this.drawTexturedRect(
                graphics,
                x,
                y,
                width,
                height,
                texX / 256.0D,
                texY / 256.0D,
                (texX + width) / 256.0D,
                (texY + height) / 256.0D,
                mirrorX);
    }

    public void drawTexturedRect(
            GuiGraphicsExtractor graphics,
            double x,
            double y,
            double width,
            double height,
            double uS,
            double vS,
            double uE,
            double vE,
            boolean mirrorX) {
        x += this.guiLeft();
        y += this.guiTop();
        if (mirrorX) {
            double tmp = uS;
            uS = uE;
            uE = tmp;
        }
        var texture = Minecraft.getInstance().getTextureManager().getTexture(currentTexture);
        GuiDraw.blitAtlasRegion(
                graphics,
                texture.getTextureView(),
                texture.getSampler(),
                (float) x,
                (float) y,
                (float) width,
                (float) height,
                (float) uS,
                (float) uE,
                (float) vS,
                (float) vE,
                -1);
    }

    public void drawSprite(
            GuiGraphicsExtractor graphics,
            double x,
            double y,
            double width,
            double height,
            TextureAtlasSprite sprite,
            int color,
            double textureSize,
            boolean wrapX,
            boolean wrapY) {
        TextureAtlas atlas =
                (TextureAtlas)
                        Minecraft.getInstance()
                                .getTextureManager()
                                .getTexture(
                                        sprite == null
                                                ? TextureAtlas.LOCATION_BLOCKS
                                                : sprite.atlasLocation());
        if (sprite == null) {
            sprite = atlas.getSprite(MissingTextureAtlasSprite.getLocation());
        }

        double startX = x;
        double startY = y;
        double tileSize = 16.0;

        double u0 = sprite.getU0();
        double v0 = sprite.getV0();
        double u1 = sprite.getU1();
        double v1 = sprite.getV1();
        double uSize = u1 - u0;
        double vSize = v1 - v0;

        double remX = width % tileSize;
        double remY = height % tileSize;

        for (double tileX = startX; tileX < startX + width; ) {
            double tileWidth = tileSize;
            double uStart = u0;

            if (tileX == startX && remX > 0.0) {
                tileWidth = remX;
                uStart = u0 + uSize * (1.0 - remX / tileSize);
            }

            if (tileX + tileWidth > startX + width) {
                tileWidth = (startX + width) - tileX;

                uStart = u0;
            }

            double tileXEnd = tileX + tileWidth;
            double uEnd = uStart + (tileXEnd - tileX) / tileSize * uSize;

            for (double tileY = startY; tileY < startY + height; ) {
                double tileHeight = tileSize;
                double vStart = v0;

                if (tileY == startY && remY > 0.0) {
                    tileHeight = remY;
                    vStart = v0 + vSize * (1.0 - remY / tileSize);
                }
                if (tileY + tileHeight > startY + height) {
                    tileHeight = (startY + height) - tileY;
                    vStart = v0;
                }

                double tileYEnd = tileY + tileHeight;
                double vEnd = vStart + (tileYEnd - tileY) / tileSize * vSize;

                GuiDraw.blitAtlasRegion(
                        graphics,
                        atlas.getTextureView(),
                        atlas.getSampler(),
                        (float) tileX,
                        (float) tileY,
                        (float) tileWidth,
                        (float) tileHeight,
                        (float) uStart,
                        (float) uEnd,
                        (float) vStart,
                        (float) vEnd,
                        color);

                tileY += tileHeight;
            }

            tileX += tileWidth;
        }
    }

    public void drawItem(GuiGraphicsExtractor graphics, int x, int y, ItemStack itemStack) {
        graphics.item(itemStack, x + this.guiLeft(), y + this.guiTop());
    }

    public void drawColoredRect(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            int color,
            BufferBuilder bufferBuilder) {
        int x0 = x + this.leftPos;
        int y0 = y + this.topPos;
        int x1 = x0 + width;
        int y1 = y0 + height;
        var transform = graphics.pose();
        bufferBuilder.addVertexWith2DPose(transform, x0, y0).setColor(color);
        bufferBuilder.addVertexWith2DPose(transform, x0, y1).setColor(color);
        bufferBuilder.addVertexWith2DPose(transform, x1, y1).setColor(color);
        bufferBuilder.addVertexWith2DPose(transform, x1, y0).setColor(color);
    }

    public int drawString(GuiGraphicsExtractor poseStack, String text, int x, int y, int color) {
        poseStack.text(
                font,
                text,
                x + this.guiLeft - leftPos,
                y + this.guiTop - topPos,
                legacyTextColor(color),
                false);
        return x;
    }

    public int drawString(GuiGraphicsExtractor poseStack, int x, int y, String text, int color) {
        poseStack.text(
                font,
                text,
                x + this.guiLeft - leftPos,
                y + this.guiTop - topPos,
                legacyTextColor(color),
                false);
        return x;
    }

    public int drawString(
            GuiGraphicsExtractor poseStack, int x, int y, String text, int color, boolean shadow) {
        poseStack.text(
                font,
                text,
                x + this.guiLeft - leftPos,
                y + this.guiTop - topPos,
                legacyTextColor(color),
                shadow);
        return x;
    }

    public void drawXCenteredString(
            GuiGraphicsExtractor graphics, int n, int n2, Component component, int n3, boolean bl) {
        this.drawCenteredString(graphics, n, n2, component, n3, bl, true, false);
    }

    public void drawXCenteredString(
            GuiGraphicsExtractor graphics, int n, int n2, String component, int n3, boolean bl) {
        this.drawCenteredString(graphics, n, n2, component, n3, bl, true, false);
    }

    public void drawXYCenteredString(
            GuiGraphicsExtractor graphics, int n, int n2, String string, int n3, boolean bl) {
        this.drawCenteredString(graphics, n, n2, string, n3, bl, true, true);
    }

    public void drawCenteredString(
            GuiGraphicsExtractor graphics,
            int n,
            int n2,
            String string,
            int n3,
            boolean bl,
            boolean bl2,
            boolean bl3) {
        if (bl2) {
            n -= this.getStringWidth(string) / 2;
        }

        if (bl3) {
            n2 -= 4;
        }

        graphics.text(
                font,
                string,
                leftPos + n,
                topPos + n2,
                legacyTextColor(n3),
                false);
    }

    public void drawCenteredString(
            GuiGraphicsExtractor graphics,
            int n,
            int n2,
            Component component,
            int n3,
            boolean bl,
            boolean bl2,
            boolean bl3) {
        if (bl2) {
            n -= this.getStringWidth(component) / 2;
        }

        if (bl3) {
            n2 -= 4;
        }

        graphics.text(
                font,
                component.getString(),
                leftPos + n,
                topPos + n2,
                legacyTextColor(n3),
                false);
    }

    public int getStringWidth(String string) {
        return this.font.width(string);
    }

    public int getStringWidth(Component component) {
        return this.font.width(component);
    }

    public String trimStringToWidth(String string, int n) {
        return this.font.plainSubstrByWidth(string, n, false);
    }

    public String trimStringToWidthReverse(String string, int n) {
        return this.font.plainSubstrByWidth(string, n, true);
    }

    public void drawTooltip(GuiGraphicsExtractor poseStack, int x, int y, ItemStack stack) {
        assert !ModUtils.isEmpty(stack);
        poseStack.setTooltipForNextFrame(font, stack, x + guiLeft(), y + guiTop());
    }

    public void drawTooltipOnlyName(
            GuiGraphicsExtractor poseStack, int x, int y, ItemStack stack, List<String> strings) {
        if (stack.isEmpty()) {
            return;
        }
        List<Component> tooltipComponents = new ArrayList<>();
        tooltipComponents.add(stack.getHoverName());
        strings.forEach(s -> tooltipComponents.add(Component.literal(s)));
        drawItemTooltip(poseStack, x, y, stack, tooltipComponents);
    }

    public void drawTooltipOnlyName(
            GuiGraphicsExtractor poseStack, int x, int y, FluidStack stack, List<String> strings) {
        if (stack.isEmpty()) {
            return;
        }
        List<Component> tooltipComponents = new ArrayList<>();
        tooltipComponents.add(Component.literal(Localization.translate(stack.getDescriptionId())));
        strings.forEach(s -> tooltipComponents.add(Component.literal(s)));
        drawComponentTooltip(poseStack, x, y, tooltipComponents);
    }

    protected final void drawComponentTooltip(
            GuiGraphicsExtractor graphics, int x, int y, List<Component> lines) {
        graphics.setComponentTooltipForNextFrame(font, lines, x + guiLeft(), y + guiTop());
    }

    public void drawTooltip(int n, int n2, List<String> list) {
        this.queuedTooltips.add(new Tooltip(list, n, n2));
    }

    protected void queueMachineUpgradeTooltip(int x, int y) {
        if (x >= 3 && x < 13 && y >= 3 && y < 13 && this.menu.base instanceof IUpgradableBlock block) {
            queueUpgradeTooltip(x, y, Localization.translate(Constants.ABBREVIATION + ".generic.text.upgrade"),
                    getCompatibleUpgrades(block));
        }
    }

    protected void queueSolarUpgradeTooltip(int x, int y) {
        if (x >= 3 && x < 13 && y >= 3 && y < 13) {
            queueMachineUpgradeTooltip(x, y);
            queueUpgradeTooltip(x, y, Localization.translate("iu.solar_generator_info"), com.denfop.inventory.InventoryGenSunarrium
                    .getSupportedSolarModules());
        }
    }

    protected void queueUpgradeTooltip(int x, int y, String title, List<ItemStack> items) {
        if (items.isEmpty())
            return;
        if (upgradeTooltipItems.isEmpty()) {
            upgradeTooltipTitle = title;
            upgradeTooltipX = x;
            upgradeTooltipY = y;
        }
        for (ItemStack stack : items) {
            if (!stack.isEmpty() && upgradeTooltipItems.stream().noneMatch(old -> old.getItem() == stack.getItem()))
                upgradeTooltipItems.add(stack);
        }
    }

    private String clipUpgradeText(String text, int maxWidth) {
        if (font.width(text) <= maxWidth)
            return text;
        return font.plainSubstrByWidth(text, Math.max(1, maxWidth - font.width("..."))) + "...";
    }

    private void renderUpgradeTooltip(GuiGraphicsExtractor graphics) {
        if (upgradeTooltipItems.isEmpty())
            return;
        final int rowHeight = 19;
        final int availableWidth = width - 12;
        if (availableWidth < 40 || height < 62) {
            upgradeTooltipItems.clear();
            return;
        }
        int preferredWidth = 90;
        for (ItemStack stack : upgradeTooltipItems)
            preferredWidth = Math.max(preferredWidth, font.width(stack.getHoverName().getString()) + 25);
        int maxRows = Math.max(1,(height - 42) / rowHeight);
        int columns = Math.min(Math.max(1, (availableWidth - 10) / Math.min(preferredWidth, availableWidth - 10)), Math.max(1,
                (upgradeTooltipItems.size() + maxRows - 1) / maxRows));

        int columnWidth = Math.min(preferredWidth, Math.max(25,(availableWidth - 10) / columns));
        int capacity = Math.max(1, columns * maxRows);
        int pages = (upgradeTooltipItems.size() + capacity - 1) / capacity;
        int page = (int)((System.currentTimeMillis() / 3000L) % pages);
        int start = page * capacity;
        int visible = Math.min(capacity, upgradeTooltipItems.size() - start);
        int rows = Math.max(1, Math.min(maxRows,(visible + columns - 1) / columns));
        int w = Math.min(availableWidth, Math.max(Math.min(availableWidth, font.width(upgradeTooltipTitle)
                + 10), columns * columnWidth + 10));
        int h = 20 + rows * rowHeight + (pages > 1 ? 10 : 0);
        int absoluteX = Math.max(5, Math.min(leftPos + upgradeTooltipX + 12, width - w - 5));
        int absoluteY = Math.max(5, Math.min(topPos + upgradeTooltipY - 8, height - h - 5));
        graphics.nextStratum();
        int x = absoluteX;
        int y = absoluteY;
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF502080);
        graphics.fill(x, y, x + w, y + h, 0xF0100010);
        graphics.text(font, clipUpgradeText(upgradeTooltipTitle, w - 10), x + 5, y + 5, 0xFFFFFFFF, true);
        for (int i = 0; i < visible; i++) {
            ItemStack stack = upgradeTooltipItems.get(start + i);
            int itemX = x + 5 + (i / rows) * columnWidth;
            int itemY = y + 18 + (i % rows) * rowHeight;
            graphics.item(stack, itemX, itemY);
            graphics.text(font, clipUpgradeText(stack.getHoverName().getString(), columnWidth - 21),
                    itemX + 19, itemY + 4, 0xFFFFFFFF, true);
        }
        if (pages > 1) {
            graphics.text(font, (page + 1) + "/" + pages, x + 5, y + h - 10, 0xFFAAAAAA, true);
        }
        upgradeTooltipItems.clear();
    }

    protected void flushTooltips(GuiGraphicsExtractor graphics) {

        List<Tooltip> tooltips = new ArrayList<>(this.queuedTooltips);
        List<Tooltip> tooltipsToRender = new ArrayList<>();
        List<Rectangle> usedAreas = new ArrayList<>();

        for (int i = tooltips.size() - 1; i >= 0; i--) {
            Tooltip tooltip = tooltips.get(i);

            int maxWidth = 0;
            for (FormattedText line : tooltip.text) {
                int lineWidth = Minecraft.getInstance().font.width(line);
                if (lineWidth > maxWidth) maxWidth = lineWidth;
            }

            int tooltipWidth = maxWidth + 8;
            int tooltipHeight = tooltip.text.size() * 10 + 8;

            Rectangle tooltipArea =
                    new Rectangle(tooltip.x, tooltip.y, tooltipWidth, tooltipHeight);

            boolean overlaps = false;
            for (Rectangle area : usedAreas) {
                if (tooltipArea.intersects(area)) {
                    overlaps = true;
                    break;
                }
            }

            if (!overlaps) {
                usedAreas.add(tooltipArea);
                tooltipsToRender.add(tooltip);
            }
        }

        Collections.reverse(tooltipsToRender);
        if (!tooltipsToRender.isEmpty()) {
            graphics.nextStratum();
            for (Tooltip tooltip : tooltipsToRender) {
                List<ClientTooltipComponent> lines =
                        tooltip.text.stream()
                                .map(Component::getVisualOrderText)
                                .map(ClientTooltipComponent::create)
                                .toList();
                graphics.tooltip(
                        font,
                        lines,
                        tooltip.x + this.leftPos,
                        tooltip.y + this.topPos,
                        DefaultTooltipPositioner.INSTANCE,
                        null);
            }
        }

        this.queuedTooltips.clear();
    }

    public void addWidget(ScreenWidget guiElement) {
        this.elements.add(guiElement);
    }

    public final void bindTexture() {
        bindTexture(this.getTexture());
    }

    protected abstract Identifier getTexture();

    public void drawTexturedModalRect(
            GuiGraphicsExtractor poseStack, int i, int i1, int i2, int i3, int i4, int i5) {
        poseStack.blit(
                RenderPipelines.GUI_TEXTURED, currentTexture, i, i1, i2, i3, i4, i5, 256, 256);
    }

    public void drawTextInCanvasWithScissor(
            GuiGraphicsExtractor poseStack,
            String text,
            int canvasX,
            int canvasY,
            int canvasWidth,
            int canvasHeight,
            int page) {
        int lineHeight = 10;
        int y = canvasY;
        List<String> lines = splitTextToLines(text, canvasWidth, 1);

        poseStack.enableScissor(canvasX, canvasY, canvasX + canvasWidth, canvasY + canvasHeight);
        try {
            for (int i = page - 1;
                    i < lines.size() && y + lineHeight <= canvasY + canvasHeight;
                    i++) {
                drawString(poseStack, lines.get(i), canvasX, y, 0xFFFFFF);
                y += lineHeight;
            }
        } finally {
            poseStack.disableScissor();
        }
    }

    public void drawTooltip(
            GuiGraphicsExtractor poseStack, int x, int y, ItemStack stack, List<String> strings) {
        if (stack.isEmpty()) {
            return;
        }
        List<Component> tooltipComponents = new ArrayList<>();
        List<Component> components =
                stack.getTooltipLines(
                        Item.TooltipContext.of(Minecraft.getInstance().level),
                        container.player,
                        TooltipFlag.NORMAL);
        tooltipComponents.add(components.isEmpty() ? stack.getHoverName() : components.getFirst());
        strings.forEach(s -> tooltipComponents.add(Component.literal(s)));
        if (components.size() > 1)
            tooltipComponents.addAll(components.subList(1, components.size()));
        drawItemTooltip(poseStack, x, y, stack, tooltipComponents);
    }

    private void drawItemTooltip(
            GuiGraphicsExtractor graphics, int x, int y, ItemStack stack, List<Component> lines) {
        List<Either<FormattedText, TooltipComponent>> elements = new ArrayList<>();
        for (Component line : lines) {
            elements.add(Either.left(line));
        }
        stack.getTooltipImage().ifPresent(component -> elements.add(Either.right(component)));
        graphics.setComponentTooltipFromElementsForNextFrame(
                font, elements, x + guiLeft(), y + guiTop(), stack, stack.get(DataComponents.TOOLTIP_STYLE));
    }

    private static class Tooltip {
        final int x;
        final int y;
        final List<Component> text;

        Tooltip(List<String> list, int n, int n2) {
            this.text = new LinkedList<>();
            list.forEach(s -> this.text.add(Component.literal(s)));
            this.x = n;
            this.y = n2;
        }
    }
}
