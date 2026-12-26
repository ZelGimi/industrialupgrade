package com.denfop.screen;

import com.denfop.Constants;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.api.widget.TankWidget;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.config.ModConfig;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.upgrades.BlockEntityUpgrade;
import com.denfop.api.widget.EnumTypeComponent;
import com.denfop.api.widget.ScreenWidget;
import com.denfop.api.widget.WidgetDefault;
import com.denfop.componets.ComponentRenderInventory;
import com.denfop.componets.EnumTypeComponentSlot;
import com.denfop.componets.EnumTypeStyle;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.inventory.Inventory;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

public abstract class ScreenMain<T extends ContainerMenuBase<? extends CustomWorldContainer>> extends ScreenIndustrialUpgrade<T> {
    private static final int RECIPE_BOOK_TAB = 18;
    private static final int RECIPE_BOOK_WIDTH = 176;
    private static final int RECIPE_BOOK_HEIGHT = 166;
    private static final int RECIPE_BOOK_GAP = 4;
    private static final ResourceLocation RECIPE_BOOK_BACKGROUND = new ResourceLocation(Constants.MOD_ID, "textures/gui/guimachine.png");
    private float recipeBookAnimation;
    private long recipeBookLastFrame;
    private int recipeBookAppliedShift;
    private ItemStack recipeBookIcon;
    private List<MachineRecipeBook.Category> recipeBook = List.of();
    private boolean recipeBookOpen;
    private long recipeBookCheckTick = Long.MIN_VALUE;
    private int recipeBookCategory, recipeBookIndex, recipeBookPart;
    private MachineRecipeBook.Page recipeBookPage;

    private record BookCell(int x, int y, MachineRecipeBook.Ingredient ingredient, ItemStack displayed) {}
    private final List<BookCell> recipeBookCells = new ArrayList<>();

    private final EnumTypeStyle style;
    public boolean isBlack = false;
    protected ScreenWidget inventory;
    protected ScreenWidget slots;
    protected List<Inventory> inventoryList = new ArrayList<>();
    protected List<ScreenWidget> componentList = new ArrayList<>();

    public ScreenMain(final T container) {
        super(container);
        this.style = EnumTypeStyle.DEFAULT;
        inventory = new ScreenWidget(this, 7, 83, getComponent(),
                new WidgetDefault<>(new ComponentRenderInventory(EnumTypeComponentSlot.ALL))
        );
        this.slots = new ScreenWidget(this, 0, 0, getComponent(),
                new WidgetDefault<>(new ComponentRenderInventory(EnumTypeComponentSlot.SLOTS_UPGRADE))
        );

        componentList.add(inventory);
        componentList.add(slots);
    }

    public ScreenMain(final T container, EnumTypeStyle style) {
        super(container);
        this.style = style;
        inventory = new ScreenWidget(this, 7, 83, getComponent(),
                new WidgetDefault<>(new ComponentRenderInventory(EnumTypeComponentSlot.ALL))
        );
        this.slots = new ScreenWidget(this, 0, 0, getComponent(),
                new WidgetDefault<>(new ComponentRenderInventory(EnumTypeComponentSlot.SLOTS_UPGRADE))
        );

        componentList.add(inventory);
        componentList.add(slots);
    }

    public ScreenMain(final T container, EnumTypeComponent style) {
        super(container);
        this.style = getStyle(style);
        inventory = new ScreenWidget(this, 7, 83, getComponent(),
                new WidgetDefault<>(new ComponentRenderInventory(EnumTypeComponentSlot.ALL))
        );
        this.slots = new ScreenWidget(this, 0, 0, getComponent(),
                new WidgetDefault<>(new ComponentRenderInventory(EnumTypeComponentSlot.SLOTS_UPGRADE))
        );

        componentList.add(inventory);
        componentList.add(slots);
    }

    public EnumTypeComponent getComponent() {
        switch (this.style) {
            case ADVANCED:
                return EnumTypeComponent.ADVANCED;
            case IMPROVED:
                return EnumTypeComponent.IMPROVED;
            case PERFECT:
                return EnumTypeComponent.PERFECT;
            case PHOTONIC:
                return EnumTypeComponent.PHOTONIC;
            case STEAM:
                return EnumTypeComponent.STEAM_DEFAULT;
            case BIO:
                return EnumTypeComponent.BIO_DEFAULT;
            case SPACE:
                return EnumTypeComponent.SPACE_DEFAULT;
            case STORAGE:
                return EnumTypeComponent.STORAGE_DEFAULT;
            default:
                return EnumTypeComponent.DEFAULT;
        }
    }

    public Font getFontRenderer() {
        return Minecraft.getInstance().font;
    }

    public EnumTypeStyle getStyle(EnumTypeComponent style) {
        switch (style) {
            case ADVANCED:
                return EnumTypeStyle.ADVANCED;
            case IMPROVED:
                return EnumTypeStyle.IMPROVED;
            case PERFECT:
                return EnumTypeStyle.PERFECT;
            case PHOTONIC:
                return EnumTypeStyle.PHOTONIC;
            case STEAM_DEFAULT:
                return EnumTypeStyle.STEAM;
            case BIO_DEFAULT:
                return EnumTypeStyle.BIO;
            case SPACE_DEFAULT:
                return EnumTypeStyle.SPACE;
            case STORAGE_DEFAULT:
                return EnumTypeStyle.STORAGE;
            default:
                return EnumTypeStyle.DEFAULT;
        }
    }

    public EnumTypeStyle getStyle() {
        return this.style;
    }

    public void addComponent(ScreenWidget component) {
        componentList.add(component);
    }

    public void removeComponent(int index) {
        componentList.remove(index);
    }

    public void removeComponent(ScreenWidget component) {
        componentList.remove(component);
    }

    public void drawForeground(PoseStack poseStack, int mouseX, int mouseY) {
        componentList.forEach(guiComponent -> guiComponent.drawForeground(poseStack, mouseX, mouseY));
    }

    private void clearRecipeBook() {
        recipeBook = List.of();
        recipeBookOpen = false;
        recipeBookAnimation = 0;
        recipeBookCheckTick = Long.MIN_VALUE;
        recipeBookCategory = recipeBookIndex = recipeBookPart = 0;
        recipeBookPage = null;
        recipeBookCells.clear();
    }

    private void refreshRecipeBook() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != this || mc.level == null || !ModConfig.machineRecipeBookEnabled()
                || !(this.container.base instanceof BlockEntityInventory machine)) {
            clearRecipeBook();
            return;
        }
        if (this instanceof ScreenCraftMonitor<?> || this instanceof ScreenMonitor<?>
                || this instanceof ScreenFluidMonitor<?> || this instanceof ScreenPatternMonitor<?>
                || this instanceof ScreenAutoCraftMonitor<?>) {
            clearRecipeBook();
            return;
        }
        long tick = mc.level.getGameTime();
        if (recipeBookCheckTick != Long.MIN_VALUE && tick >= recipeBookCheckTick && tick - recipeBookCheckTick < 20)
            return;
        recipeBookCheckTick = tick;
        List<MachineRecipeBook.Category> current;
        try {
            current = MachineRecipeBook.categories(machine);
        }
        catch (java.util.ConcurrentModificationException ignored) {
            recipeBookCheckTick = Long.MIN_VALUE;
            return;
        }
        if (!current.equals(recipeBook)) {
            String previous = recipeBook.isEmpty() ? "" : recipeBook.get(recipeBookCategory).name();
            recipeBook = current;
            recipeBookCategory = 0;
            for (int i = 0; i < current.size(); i++)
                if (current.get(i).name().equals(previous))
                    recipeBookCategory = i;
            recipeBookPage = null;
            recipeBookPart = 0;
            recipeBookCells.clear();
            if (current.isEmpty()) {
                recipeBookOpen = false;
                recipeBookIndex = 0;
            }
            else
                recipeBookIndex = Math.min(recipeBookIndex, current.get(recipeBookCategory).size() - 1);
        }
    }

    @Override
    protected void init() {
        super.init();

        recipeBookAppliedShift = 0;
        recipeBookLastFrame = 0;
    }

    @Override
    public void render(PoseStack graphics, int mouseX, int mouseY, float partialTick) {
        updateRecipeBookLayout();
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void updateRecipeBookLayout() {
        refreshRecipeBook();
        long now = System.nanoTime();
        double dt = recipeBookLastFrame == 0 ? 0 : Math.min(.05,(now - recipeBookLastFrame) / 1_000_000_000.0);
        recipeBookLastFrame = now;
        float goal = recipeBookVisible() && recipeBookOpen ? 1f : 0f;
        float step = (float)(dt / .22);
        recipeBookAnimation = goal > recipeBookAnimation ? Math.min(goal, recipeBookAnimation + step)
                : Math.max(goal, recipeBookAnimation - step);
        int closedLeft = this.leftPos - recipeBookAppliedShift;
        int shift = 0;
        if (recipeBookAnimation > 0 && recipeBookVisible() && recipeBookFits()) {
            int targetLeft = (width - bookMachineWidth() - RECIPE_BOOK_WIDTH - RECIPE_BOOK_GAP) / 2
                    + RECIPE_BOOK_WIDTH + RECIPE_BOOK_GAP - bookMachineLeft();
            shift = Math.round((targetLeft - closedLeft) * bookEase());
        }
        int delta = shift - recipeBookAppliedShift;
        if (delta != 0) {
            this.leftPos += delta;

            for (var renderable : this.renderables) {
                if (renderable instanceof AbstractWidget widget && !(widget instanceof ScreenWidget)) {
                    widget.x += delta;
                }
            }
            recipeBookAppliedShift = shift;
        }
    }

    private float bookEase() {
        float t = recipeBookAnimation;
        return t * t * (3 - 2 * t);
    }

    private int bookMachineLeft() {
        int left = 0;
        for (var slot : container.slots)
            if (slot.x >= -getXSize() && slot.x - 5 < 0)
                left = Math.min(left, slot.x - 10);
        return left;
    }

    private int bookMachineRight() {
        int right = getXSize();
        for (var slot : container.slots)
            if (slot.x <= getXSize() * 2 && slot.x + 21 > getXSize())
                right = Math.max(right, slot.x + 26);
        return right;
    }

    private int bookMachineWidth() {
        return bookMachineRight() - bookMachineLeft();
    }

    private int bookMachineAnchor() {
        return leftPos + bookMachineLeft();
    }

    private boolean recipeBookFits() {
        return width >= bookMachineWidth() + RECIPE_BOOK_WIDTH + RECIPE_BOOK_GAP + 8 && height >= RECIPE_BOOK_HEIGHT
                + 8;
    }

    private boolean recipeBookVisible() {
        return ModConfig.machineRecipeBookEnabled() && !recipeBook.isEmpty() && width >= RECIPE_BOOK_WIDTH
                + 8 && height >= RECIPE_BOOK_HEIGHT + 8;
    }

    private boolean recipeBookExpanded() {
        return recipeBookVisible() && (recipeBookOpen || recipeBookAnimation > 0);
    }

    public boolean isRecipeBookModal() {
        return recipeBookExpanded() && !recipeBookFits();
    }

    private int recipeBookWidth() {
        return RECIPE_BOOK_WIDTH;
    }

    private int recipeBookHeight() {
        return RECIPE_BOOK_HEIGHT;
    }

    private int recipeBookX() {
        if (isRecipeBookModal())
            return Math.round(-RECIPE_BOOK_WIDTH + ((width - RECIPE_BOOK_WIDTH) / 2f + RECIPE_BOOK_WIDTH) * bookEase());
        return bookMachineAnchor() - Math.round((RECIPE_BOOK_WIDTH + RECIPE_BOOK_GAP) * bookEase());
    }

    private int recipeBookY() {
        return isRecipeBookModal() ? (height - RECIPE_BOOK_HEIGHT) / 2
                : Math.max(4, Math.min(topPos, height - RECIPE_BOOK_HEIGHT - 4));
    }

    private int bookClipLeft() {
        return Math.max(0, recipeBookX());
    }

    private int bookClipRight() {
        return Math.min(width, isRecipeBookModal() ? recipeBookX() + RECIPE_BOOK_WIDTH
                : Math.min(recipeBookX() + RECIPE_BOOK_WIDTH, bookMachineAnchor() - RECIPE_BOOK_GAP));
    }

    private int bookTabX() {
        int closed = bookMachineAnchor() - RECIPE_BOOK_TAB - RECIPE_BOOK_GAP;

        int x = recipeBookExpanded() ? Math.min(closed, recipeBookX() + 5) : closed;
        if (isRecipeBookModal() && recipeBookAnimation >= .999f)
            x = recipeBookX() + 5;
        return Math.max(2, Math.min(width - RECIPE_BOOK_TAB - 2, x));
    }

    private int bookTabY() {
        return recipeBookY() + 3;
    }

    private boolean overBookTab(double x, double y) {
        return recipeBookVisible() && insideRecipeBook(x, y, bookTabX(), bookTabY(), RECIPE_BOOK_TAB, RECIPE_BOOK_TAB);
    }

    public Rect2i recipeBookReservedArea() {
        refreshRecipeBook();
        if (!recipeBookVisible())
            return null;
        if (isRecipeBookModal())
            return new Rect2i(0, 0, width, height);
        int x = bookTabX(), right = x + RECIPE_BOOK_TAB;
        if (recipeBookExpanded() && bookClipRight() > bookClipLeft()) {
            x = Math.min(x, bookClipLeft());
            right = Math.max(right, bookClipRight());
            return new Rect2i(x, recipeBookY(), right - x, RECIPE_BOOK_HEIGHT);
        }
        return new Rect2i(x, bookTabY(), RECIPE_BOOK_TAB, RECIPE_BOOK_TAB);
    }

    private static boolean insideRecipeBook(double x, double y, int left, int top, int w, int h) {
        return x >= left && x < left + w && y >= top && y < top + h;
    }

    private boolean overRecipeBook(double x, double y) {
        if (!recipeBookVisible())
            return false;
        if (overBookTab(x, y) || isRecipeBookModal())
            return true;
        return recipeBookExpanded() && insideRecipeBook(x, y, bookClipLeft(), recipeBookY(),
                Math.max(0, bookClipRight() - bookClipLeft()), RECIPE_BOOK_HEIGHT);
    }

    private void selectRecipeBookCategory(int index) {
        if (recipeBook.isEmpty())
            return;
        recipeBookCategory = Math.floorMod(index, recipeBook.size());
        selectRecipeBookPage(0);
    }

    private void selectRecipeBookPage(int index) {
        if (recipeBook.isEmpty())
            return;
        recipeBookIndex = Math.floorMod(index, recipeBook.get(recipeBookCategory).size());
        recipeBookPage = null;
        recipeBookPart = 0;
        recipeBookCells.clear();
    }

    private MachineRecipeBook.Page currentRecipeBookPage() {
        if (recipeBookPage == null)
            recipeBookPage = recipeBook.get(recipeBookCategory).page(recipeBookIndex);
        return recipeBookPage;
    }

    private int bookColumns() {
        return 3;
    }

    private int bookRows() {
        return 4;
    }

    private int bookPartCount() {
        var page = currentRecipeBookPage();
        int slots = bookColumns() * bookRows();
        return Math.max(1,(Math.max(page.input().size(), page.output().size()) + slots - 1) / slots);
    }

    private boolean recipeBookMouseClicked(double mouseX, double mouseY, int button) {
        refreshRecipeBook();
        if (!overRecipeBook(mouseX, mouseY))
            return false;
        if (button != 0 || !container.getCarried().isEmpty())
            return true;
        if (overBookTab(mouseX, mouseY)) {
            recipeBookOpen = !recipeBookOpen;
            return true;
        }

        if (!recipeBookOpen || recipeBookAnimation < .999f)
            return true;
        int x = recipeBookX(), y = recipeBookY(), w = recipeBookWidth(),
                h = recipeBookHeight();
        if (bookPartCount() > 1 && insideRecipeBook(mouseX, mouseY, x + w - 32, y + 3, 27, 16))
            recipeBookPart = (recipeBookPart + 1) % bookPartCount();
        else if (insideRecipeBook(mouseX, mouseY, x + 4, y + 24, 16, 18))
            selectRecipeBookCategory(recipeBookCategory - 1);
        else if (insideRecipeBook(mouseX, mouseY, x + w - 20, y + 24, 16, 18))
            selectRecipeBookCategory(recipeBookCategory + 1);
        else if (insideRecipeBook(mouseX, mouseY, x + 4, y + h - 20, 16, 18))
            selectRecipeBookPage(recipeBookIndex - 1);
        else if (insideRecipeBook(mouseX, mouseY, x + w - 20, y + h - 20, 16, 18))
            selectRecipeBookPage(recipeBookIndex + 1);
        return true;
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return !overRecipeBook(mouseX, mouseY) && super.hasClickedOutside(mouseX, mouseY, left, top, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (recipeBookExpanded() && overRecipeBook(mouseX, mouseY)) {
            if (recipeBookOpen && recipeBookAnimation >= .999f && delta != 0)
                selectRecipeBookPage(recipeBookIndex + (delta < 0 ? 1 : -1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (isRecipeBookModal()) {
            if (key == 256)
                recipeBookOpen = false;
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (overRecipeBook(x, y))
            return true;
        return super.mouseDragged(x, y, button, dx, dy);
    }

    private void bookBlit(PoseStack graphics, ResourceLocation texture, int x, int y, int u, int v, int w,
            int h) {
        RenderSystem.setShaderColor(1, 1, 1, 1);
        bindTexture(texture);
        blit(graphics, x, y, u, v, w, h);
    }

    private void bookSprite(PoseStack graphics, EnumTypeComponent sprite, int x, int y) {
        bookBlit(graphics, ScreenWidget.commonTexture1, x, y, sprite.getX(), sprite.getY(), sprite.getWeight(),
                sprite.getHeight());
    }

    private void bookProcess(PoseStack graphics, int x, int y) {
        var sprite = EnumTypeComponent.PROCESS;
        bookSprite(graphics, sprite, x, y);
        int fill = (int)((System.nanoTime() / 1_000_000L % 1600) * sprite.getWeight() / 1600);
        if (fill > 0)
            bookBlit(graphics, ScreenWidget.commonTexture1, x, y, sprite.getX1(), sprite.getY1(), fill, sprite.getHeight());
    }

    private void recipeBookLabel(PoseStack graphics, String label, int center, int y, int maxWidth, int color) {
        if (maxWidth <= 0)
            return;
        String value = font.plainSubstrByWidth(label, maxWidth);
        font.draw(graphics, value, center - font.width(value) / 2, y, color);
    }

    private void recipeBookButton(PoseStack graphics, String label, int x, int y, int w, int h, int mx, int my) {
        if (label.equals("<") || label.equals(">")) {
            var sprite = label.equals("<") ? EnumTypeComponent.LEFT : EnumTypeComponent.RIGHT;
            bookSprite(graphics, sprite, x + (w - sprite.getWeight()) / 2, y + (h - sprite.getHeight()) / 2);
        } else {
            recipeBookLabel(graphics, label, x + w / 2, y + (h - 8) / 2, w - 2, 0xFF26312D);
        }
    }

    public void drawMachineRecipeBook(PoseStack graphics, int mouseX, int mouseY) {
        if (!recipeBookExpanded() || isRecipeBookModal())
            return;
        drawClippedRecipeBook(graphics, mouseX, mouseY);
    }

    private void drawBookTab(PoseStack graphics) {
        if (recipeBookIcon == null)
            recipeBookIcon = new ItemStack(Items.KNOWLEDGE_BOOK);
        int x = bookTabX(), y = bookTabY();
        bookSprite(graphics, EnumTypeComponent.DEFAULT, x, y);
        this.itemRenderer.renderAndDecorateItem(recipeBookIcon, x + 1, y + 1);
    }

    private void drawClippedRecipeBook(PoseStack graphics, int mouseX, int mouseY) {
        recipeBookCells.clear();
        int left = bookClipLeft(), right = bookClipRight(), y = recipeBookY();
        if (right <= left)
            return;
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        RenderSystem.enableScissor((int) Math.floor(left * scale),
                (int) Math.floor(Minecraft.getInstance().getWindow().getHeight() - (y + RECIPE_BOOK_HEIGHT) * scale),
                (int) Math.ceil((right - left) * scale),(int) Math.ceil(RECIPE_BOOK_HEIGHT * scale));
        try {
            drawNativeRecipeBook(graphics, mouseX, mouseY);
            drawBookIngredientCounts(graphics);
        }
        finally {
            RenderSystem.disableScissor();
        }
    }

    private void drawNativeRecipeBook(PoseStack graphics, int mouseX, int mouseY) {
        int x = recipeBookX(), y = recipeBookY();
        int w = recipeBookWidth(), h = recipeBookHeight();
        bookBlit(graphics, RECIPE_BOOK_BACKGROUND, x, y, 0, 0, w, h);
        int parts = bookPartCount();
        recipeBookPart = Math.floorMod(recipeBookPart, parts);
        if (parts > 1)
            recipeBookButton(graphics,(recipeBookPart + 1) + "/" + parts, x + w - 32, y + 3, 27, 16, mouseX,
                    mouseY);
        recipeBookLabel(graphics, Component.translatable("iu.machine_recipe_book.title").getString(), x + w / 2,
                y + 7, w - 64, 0xFF28312D);
        recipeBookButton(graphics, "<", x + 4, y + 24, 16, 18, mouseX, mouseY);
        recipeBookButton(graphics, ">", x + w - 20, y + 24, 16, 18, mouseX, mouseY);
        var category = recipeBook.get(recipeBookCategory);
        recipeBookLabel(graphics, recipeBook.size() == 1 ? getTitle().getString() : category.name().replace('_',
                ' '), x + w / 2, y + 28, w - 44, 0xFF28312D);
        recipeBookButton(graphics, "<", x + 4, y + h - 20, 16, 18, mouseX, mouseY);
        recipeBookButton(graphics, ">", x + w - 20, y + h - 20, 16, 18, mouseX, mouseY);
        recipeBookLabel(graphics,(recipeBookIndex + 1) + " / " + category.size(), x + w / 2, y + h - 16, w
                - 44, 0xFF28312D);
        var page = currentRecipeBookPage();
        recipeBookLabel(graphics, Component.translatable("iu.machine_recipe_book.input").getString(), x + w / 4,
                y + 44, w / 2 - 10, 0xFF28312D);
        recipeBookLabel(graphics, Component.translatable("iu.machine_recipe_book.output").getString(), x + 3 * w / 4,
                y + 44, w / 2 - 10, 0xFF28312D);
        bookProcess(graphics, x + w / 2 - 11, y + 58);
        drawBookIngredients(graphics, page.input(), x + w / 4, y + 56);
        drawBookIngredients(graphics, page.output(), x + 3 * w / 4, y + 56);
    }

    private void drawBookIngredients(PoseStack graphics, List<MachineRecipeBook.Ingredient> ingredients, int center,
            int y) {
        int cols = bookColumns(), slots = cols * bookRows(), start = recipeBookPart * slots;
        long cycle = Minecraft.getInstance().level.getGameTime() / 20;
        for (int i = start; i < Math.min(start + slots, ingredients.size()); i++) {
            int local = i - start, x = center - cols * 10 + (local % cols) * 20 + 1,
                    sy = y + (local / cols) * 20;
            var ingredient = ingredients.get(i);
            var stack = ingredient.item(cycle);
            drawBookIngredient(graphics, ingredient, stack, x, sy);
            recipeBookCells.add(new BookCell(x, sy, ingredient, stack));
        }
    }

    private void drawBookIngredient(PoseStack graphics, MachineRecipeBook.Ingredient ingredient, ItemStack stack,
            int x, int y) {
        bookSprite(graphics, EnumTypeComponent.DEFAULT, x, y);
        if (!ingredient.fluid().isEmpty()) {
            var fluid = ingredient.fluid();
            ScreenWidget.bindBlockTexture();
            var ext = IClientFluidTypeExtensions.of(fluid.getFluid());
            int tint = ext.getTintColor(fluid);
            if ((tint >>> 24) == 0)
                tint |= 0xFF000000;
            drawSprite(graphics, x + 1, y + 1, 16, 16, TankWidget.getSafeFluidSprite(fluid), tint, 1.0, false,
                    false);
        } else if (!stack.isEmpty()) {
            this.itemRenderer.renderAndDecorateItem(stack, x + 1, y + 1);
        }
        else {
            recipeBookLabel(graphics, "?", x + 10, y + 5, 16, 0xFFFFFFFF);
        }
    }

    private void drawBookIngredientCounts(PoseStack graphics) {
        var pose = graphics;
        pose.pushPose();
        try {
            pose.translate(0, 0, 300);
            for (BookCell cell : recipeBookCells)
                drawBookIngredientCount(graphics, cell.ingredient(), cell.x(), cell.y());
        } finally {
            pose.popPose();
        }
    }

    private void drawBookIngredientCount(PoseStack graphics, MachineRecipeBook.Ingredient ingredient, int x,
            int y) {
        String count = Integer.toString(ingredient.amount());
        if (font.width(count) > 18) {
            double divisor = ingredient.amount() >= 1000000 ? 1000000.0 : 1000.0;
            String suffix = divisor == 1000000.0 ? "M" : "k";
            count = String.format(java.util.Locale.ROOT, "%.1f%s", ingredient.amount() / divisor, suffix).replace(".0",
                    "");
        }
        if (ingredient.amount() != 1 || !ingredient.fluid().isEmpty()) {
            font.drawShadow(graphics, count, x + 17 - font.width(count), y + 10, 0xFFFFFFFF);
        }
    }

    public void drawMachineRecipeBookOverlays(PoseStack graphics, int mouseX, int mouseY) {
        if (!recipeBookVisible())
            return;
        graphics.pushPose();
        float oldOffset = itemRenderer.blitOffset;
        try {
            itemRenderer.blitOffset = 400;
            graphics.translate(0, 0, 400);
            if (isRecipeBookModal())
                drawClippedRecipeBook(graphics, mouseX, mouseY);
            drawBookTab(graphics);
        } finally {
            itemRenderer.blitOffset = oldOffset;
            graphics.popPose();
        }
        if (!overRecipeBook(mouseX, mouseY) || !container.getCarried().isEmpty())
            return;
        Component message = null;
        if (overBookTab(mouseX, mouseY))
            message = Component.translatable(recipeBookOpen ? "iu.machine_recipe_book.close" : "iu.machine_recipe_book.open");
        else if (recipeBookOpen && recipeBookAnimation >= .999f) {
            int x = recipeBookX(), y = recipeBookY(), w = recipeBookWidth();
            if (bookPartCount() > 1 && insideRecipeBook(mouseX, mouseY, x + w - 32, y + 3, 27, 16))
                message = Component.translatable("iu.machine_recipe_book.more");
            else
                for (BookCell cell : recipeBookCells)
                    if (insideRecipeBook(mouseX, mouseY, cell.x(), cell.y(), 18, 18)) {
                        var ingredient = cell.ingredient();
                        if (!ingredient.fluid().isEmpty()) {
                            var description = Component.translatable(ingredient.fluid().getFluid().getFluidType().getDescriptionId())
                                    .append(" · " + ingredient.amount() + " mB");
                            if (ingredient.container())
                                description.append(" · ").append(Component.translatable("iu.machine_recipe_book.container"));
                            message = description;
                        }
                        else if (!cell.displayed().isEmpty())
                            message = cell.displayed().getHoverName();
                        else
                            message = Component.translatable("iu.machine_recipe_book.unavailable");
                        break;
                    }
        }
        if (message != null) {
            this.renderTooltip(graphics, message, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (recipeBookMouseClicked(mouseX, mouseY, button))
            return true;
        if (button == 0 && this.container.getCarried().isEmpty()
                && com.denfop.api.widget.JeiProcessBridge.isReady()
                && !this.isJeiClickOverSlot(mouseX - this.leftPos, mouseY - this.topPos)
                && this.tryOpenJeiProcess((int) Math.floor(mouseX - this.leftPos),
                (int) Math.floor(mouseY - this.topPos))) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isJeiClickOverSlot(double x, double y) {
        for (net.minecraft.world.inventory.Slot slot : this.container.slots) {
            if (slot.isActive() && this.canRenderSlot(slot) && x >= slot.x && x < slot.x + 16
                    && y >= slot.y && y < slot.y + 16)
                return true;
        }
        return false;
    }

    protected boolean tryOpenJeiProcess(int mouseX, int mouseY) {
        for (ScreenWidget widget : this.componentList) {
            if (widget.tryOpenJei(mouseX, mouseY))
                return true;
        }
        for (ScreenWidget widget : this.elements) {
            if (widget.tryOpenJei(mouseX, mouseY))
                return true;
        }
        return false;
    }

    protected void mouseClicked(int i, int j, int k) {
        super.mouseClicked(i, j, k);
        int xMin = (this.width - this.imageWidth) / 2;
        int yMin = (this.height - this.imageHeight) / 2;
        int x = i - xMin;
        int y = j - yMin;
        componentList.forEach(guiComponent -> guiComponent.buttonClicked(x, y));
    }

    protected void renderBg(PoseStack poseStack, final float partialTicks, final int mouseX, final int mouseY) {
        super.renderBg(poseStack, partialTicks, mouseX, mouseY);
        drawGuiContainerBackgroundLayer(poseStack, partialTicks, mouseX, mouseY);
        drawBackground(poseStack);
    }

    protected void drawBackground(PoseStack poseStack) {
        componentList.forEach(guiComponent -> guiComponent.drawBackground(poseStack, guiLeft(), guiTop()));
    }

    protected void drawGuiContainerBackgroundLayer(PoseStack poseStack, final float partialTicks, final int mouseX,
            final int mouseY) {
        if (this.container.base instanceof BlockEntityUpgrade) {
            bindTexture(ResourceLocation.tryBuild(Constants.MOD_ID, "textures/gui/infobutton.png"));
            this.drawTexturedModalRect(poseStack, this.guiLeft() + 3, this.guiTop() + 3, 0, 0, 10, 10);
            bindTexture(this.getTexture());
        }
    }

    public void drawTextInCanvasWithScissor(PoseStack poseStack, String text, int canvasX, int canvasY, int canvasWidth,
            int canvasHeight, int scale) {
        int maxWidth = (int)(canvasWidth / 1);
        int lineHeight = (int)(10 * 1);
        int x = canvasX;
        int y = canvasY;

        List<String> lines = splitTextToLines(text, maxWidth, 1);

        for (int i = scale - 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (y + lineHeight > canvasY + canvasHeight) {
                break;
            }
            poseStack.pushPose();
            poseStack.scale(1, 1, 1);
            drawString(poseStack, line,(int)(x / 1),(int)(y / 1), 0xFFFFFF);
            poseStack.popPose();

            y += lineHeight;
        }
    }

    protected void drawBackgroundAndTitle(PoseStack poseStack, float partialTicks, int mouseX, int mouseY) {
        this.bindTexture();
        blit(poseStack, this.getGuiLeft(), this.getGuiTop(), 0, 0, this.getXSize(), this.getYSize());
        String name = this.container.base.getDisplayName().getString();
        int textWidth = this.getStringWidth(name);
        float scale = 1.0f;

        if (textWidth > 120) {
            scale = 120f / textWidth;
        }

        poseStack.pushPose();
        poseStack.scale(scale, scale, 1.0f);

        int centerX = this.guiLeft + this.imageWidth / 2;
        int textX = (int)((centerX / scale) - (textWidth / 2.0f));
        int textY = (int)((this.guiTop + 6) / scale);

        this.font.draw(poseStack, name, textX, textY, 4210752);
        poseStack.scale(1 / scale, 1 / scale, 1);

        poseStack.popPose();
    }

    protected void drawForegroundLayer(PoseStack poseStack, int par1, int par2) {
        super.drawForegroundLayer(poseStack, par1, par2);
        this.drawForeground(poseStack, par1, par2);
    }

    public void updateTickInterface() {
    }

    public void updateTick() {
    }

    public void drawTooltip(PoseStack poseStack, int x, int y, ItemStack stack, List<String> strings) {
        if (stack.isEmpty()) {
            return;
        }
        List<Component> tooltipComponents = new ArrayList<>();
        List<Component> components = stack.getTooltipLines(container.player, TooltipFlag.Default.NORMAL);
        tooltipComponents.add(components.get(0));
        strings.forEach(s -> tooltipComponents.add(Component.literal(s)));
        if (components.size() > 1)
            tooltipComponents.addAll(components.subList(1, components.size()));
        renderComponentTooltip(poseStack, tooltipComponents, x, y);
    }
}
