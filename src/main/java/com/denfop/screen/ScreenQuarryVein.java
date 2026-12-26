package com.denfop.screen;

import net.minecraft.client.input.MouseButtonEvent;
import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.api.vein.common.Type;
import com.denfop.api.vein.common.VeinSize;
import com.denfop.api.vein.common.VeinFieldMask;
import com.denfop.config.ModConfig;
import com.denfop.api.vein.common.VeinSurveyEntry;
import com.denfop.blocks.FluidName;
import com.denfop.utils.Localization;
import com.denfop.client.vein.VeinSurveyClientCache;
import com.denfop.client.vein.VeinSurveyCompassOverlayRenderer;
import com.denfop.containermenu.ContainerMenuQuarryVein;
import com.denfop.network.packet.PacketVeinSurveyRequest;
import com.denfop.network.packet.PacketVeinSurveySync;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.denfop.client.gui.GuiDraw;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static com.denfop.client.gui.GuiDraw.legacyTextColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.Identifier;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import com.denfop.client.fluid.FluidAppearance;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public class ScreenQuarryVein<T extends ContainerMenuQuarryVein>
        extends ScreenMain<ContainerMenuQuarryVein> {
    private final ScannerBlockModels previewModels = new ScannerBlockModels();
    private final RandomSource previewRandom = RandomSource.create(0L);

    private static String tr(String key) {
        return Localization.translate("screen.industrialupgrade.quarry_vein." + key);
    }

    private static final int MAP_GAP = 2;
    private static final int WORLD_PANEL_PAD = 5;
    private static final int JOURNAL_ROW_Y = 78;
    private static final int JOURNAL_ROW_H = 30;
    private static final int JOURNAL_VISIBLE_ROWS = 5;

    public final ContainerMenuQuarryVein container;
    private int page;
    private boolean journalLoaded;
    private int scrollOffset;
    private boolean draggingJournalScrollbar;
    private int selectedMapCell = 12;
    private String selectedEntryId = "";
    private boolean lastScanCompleted;
    private int refreshTick;
    private long lastDisplayedAmount = Long.MIN_VALUE;
    private long amountPulseUntil;

    private long terrainLastBuildTick = Long.MIN_VALUE;
    private int terrainCenterChunkX = Integer.MIN_VALUE;
    private int terrainCenterChunkZ = Integer.MIN_VALUE;
    private int terrainSelectedMapCell = Integer.MIN_VALUE;
    private int terrainProfileDepth = 72;
    private boolean terrainProfileLoaded;
    private boolean terrainHasCave;
    private int terrainCaveNearDepth = -1;
    private String terrainDimension = "";

    private ThemedButton overviewButton;
    private ThemedButton journalButton;
    private ThemedButton saveButton;
    private ThemedButton pinButton;
    private ThemedButton themeButton;
    private int themeButtonWidth;

    private ClientLevel mapTooltipBiomeLevel;
    private int mapTooltipBiomeChunkX = Integer.MIN_VALUE;
    private int mapTooltipBiomeChunkZ = Integer.MIN_VALUE;
    private int mapTooltipBiomeSampleY = Integer.MIN_VALUE;
    private BiomeChanceInfo mapTooltipBiomeCache;

    public ScreenQuarryVein(ContainerMenuQuarryVein menu) {
        super(menu, menu.base.getStyle());
        this.container = menu;
        this.imageWidth = 460;
        this.imageHeight = 300;
        hidePlayerInventory();
        VeinSurveyClientCache.clearScan();
        VeinSurveyClientCache.clearJournal();
    }

    private void hidePlayerInventory() {

        if (this.inventory != null) {
            this.inventory.setY(-3000);
        }
    }

    @Override
    protected void init() {

        this.imageWidth = Math.max(260, Math.min(660, this.width - 16));
        this.imageHeight = Math.max(240, Math.min(390, this.height - 12));
        super.init();
        hidePlayerInventory();

        final int gap = this.imageWidth < 330 ? 3 : 4;
        final int railWidth = Math.min(this.imageWidth - 24, 420);
        final int screenGuiLeft = (this.width - this.imageWidth) / 2;
        final int screenGuiTop = (this.height - this.imageHeight) / 2;
        final int railLeft = screenGuiLeft + (this.imageWidth - railWidth) / 2;
        final int saveWidth = railWidth < 270 ? 24 : railWidth < 350 ? 42 : 62;
        final int pinWidth = railWidth < 270 ? 20 : 24;
        final int refreshWidth = railWidth < 270 ? 20 : 24;
        final int geologyWidth = railWidth < 270 ? 34 : railWidth < 350 ? 52 : 82;
        themeButtonWidth = railWidth < 270 ? 24 : railWidth < 350 ? 38 : 50;
        final int buttonHeight = 18;
        final int buttonY = screenGuiTop + 32;
        final int tabWidth =
                Math.max(
                        38,
                        (railWidth
                                        - gap * 6
                                        - saveWidth
                                        - pinWidth
                                        - refreshWidth
                                        - geologyWidth
                                        - themeButtonWidth)
                                / 2);
        int cursor = railLeft;

        overviewButton =
                addRenderableWidget(
                        new ThemedButton(
                                cursor,
                                buttonY,
                                tabWidth,
                                buttonHeight,
                                Component.literal(tr("tab.overview")),
                                0,
                                () -> setPage(0)));
        overviewButton.setTooltip(Tooltip.create(Component.literal(tr("tooltip.overview"))));
        cursor += tabWidth + gap;

        journalButton =
                addRenderableWidget(
                        new ThemedButton(
                                cursor,
                                buttonY,
                                tabWidth,
                                buttonHeight,
                                Component.literal(tr("tab.journal")),
                                1,
                                () -> setPage(1)));
        journalButton.setTooltip(Tooltip.create(Component.literal(tr("tooltip.journal"))));
        cursor += tabWidth + gap;

        saveButton =
                addRenderableWidget(
                        new ThemedButton(
                                cursor,
                                buttonY,
                                saveWidth,
                                buttonHeight,
                                Component.literal(railWidth < 350 ? "↓" : tr("tab.save")),
                                2,
                                () -> requestJournal(true)));
        saveButton.setTooltip(Tooltip.create(Component.literal(tr("tooltip.save"))));
        cursor += saveWidth + gap;

        pinButton =
                addRenderableWidget(
                        new ThemedButton(
                                cursor,
                                buttonY,
                                pinWidth,
                                buttonHeight,
                                Component.literal("★"),
                                3,
                                this::toggleSelectedPin));
        pinButton.setTooltip(Tooltip.create(Component.literal(tr("tooltip.pin"))));
        cursor += pinWidth + gap;

        ThemedButton refreshButton =
                addRenderableWidget(
                        new ThemedButton(
                                cursor,
                                buttonY,
                                refreshWidth,
                                buttonHeight,
                                Component.literal("↻"),
                                4,
                                () -> requestJournal(false)));
        refreshButton.setTooltip(Tooltip.create(Component.literal(tr("tooltip.refresh"))));
        cursor += refreshWidth + gap;

        themeButton =
                addRenderableWidget(
                        new ThemedButton(
                                cursor,
                                buttonY,
                                themeButtonWidth,
                                buttonHeight,
                                Component.literal(
                                        ScreenQuarryVein.UiTheme.switchLabel(themeButtonWidth)),
                                6,
                                this::toggleTheme));
        themeButton.setTooltip(
                Tooltip.create(Component.literal(ScreenQuarryVein.UiTheme.tooltip())));
        cursor += themeButtonWidth + gap;

        ThemedButton geology3DButton =
                addRenderableWidget(
                        new ThemedButton(
                                cursor,
                                buttonY,
                                geologyWidth,
                                buttonHeight,
                                Component.literal(
                                        railWidth < 270
                                                ? "3D"
                                                : railWidth < 350
                                                        ? tr("tab.geology.profile")
                                                        : tr("tab.geology")),
                                5,
                                this::openGeology3D));
        geology3DButton.setTooltip(Tooltip.create(Component.literal(tr("tooltip.geology"))));

        refreshTabButtons();
        requestJournal(false);
    }

    private void toggleTheme() {
        ScreenQuarryVein.UiTheme.toggle();
        refreshThemeButton();
    }

    public void refreshThemeButton() {
        if (themeButton != null) {
            themeButton.setMessage(
                    Component.literal(ScreenQuarryVein.UiTheme.switchLabel(themeButtonWidth)));
            themeButton.setTooltip(
                    Tooltip.create(Component.literal(ScreenQuarryVein.UiTheme.tooltip())));
        }
    }

    private void openGeology3D() {
        if (this.minecraft == null || this.container == null || this.container.base == null) return;
        this.minecraft.setScreen(
                new VeinGeology3DScreen(
                        this,
                        this.container.base,
                        this.container.base.getBlockPos(),
                        selectedMapChunkX(),
                        selectedMapChunkZ()));
    }

    private void setPage(int page) {
        this.page = page;
        this.scrollOffset = 0;
        refreshTabButtons();
    }

    private void refreshTabButtons() {
        if (overviewButton != null) overviewButton.setSelected(page == 0);
        if (journalButton != null) journalButton.setSelected(page == 1);
        if (saveButton != null) saveButton.active = page == 0 && selectedSurveyCell() != null;
        if (pinButton != null)
            pinButton.active = findSelected(VeinSurveyClientCache.entries()) != null;
    }

    @Override
    public void updateTick() {
        super.updateTick();
        refreshTick++;
        boolean completed = this.container.base.isAreaScanCompleted();
        if (completed && !lastScanCompleted) {
            requestJournal(false);
        }
        lastScanCompleted = completed;
        updateGeologyMetadata();

        if (refreshTick % 20 == 0 && this.minecraft != null && this.minecraft.player != null) {
            if (page == 0) {
                PacketVeinSurveyRequest.requestLiveScan(
                        this.minecraft.player, this.container.base.getBlockPos());
            } else if (refreshTick % 100 == 0) {
                requestJournal(false);
            }
        }
        refreshTabButtons();
    }

    private PacketVeinSurveySync.ScanCell selectedSurveyCell() {
        List<PacketVeinSurveySync.ScanCell> cells = VeinSurveyClientCache.cells();
        if (!VeinSurveyClientCache.scanCompleted()
                || selectedMapCell < 0
                || selectedMapCell >= 25
                || selectedMapCell >= cells.size()) return null;
        PacketVeinSurveySync.ScanCell cell = cells.get(selectedMapCell);
        int centerX = this.container.base.getBlockPos().getX() >> 4;
        int centerZ = this.container.base.getBlockPos().getZ() >> 4;
        return cell.scanned()
                        && !cell.fieldId().isBlank()
                        && cell.fieldCapacity() > 0
                        && cell.chunkX() == centerX + selectedMapCell % 5 - 2
                        && cell.chunkZ() == centerZ + selectedMapCell / 5 - 2
                ? cell
                : null;
    }

    private void requestJournal(boolean recordCurrentScan) {
        if (this.minecraft != null && this.minecraft.player != null) {
            if (!recordCurrentScan) {
                PacketVeinSurveyRequest.requestJournal(
                        this.minecraft.player, this.container.base.getBlockPos());
            } else if (page == 0) {
                var cell = selectedSurveyCell();
                if (cell != null) {
                    journalLoaded = false;
                    PacketVeinSurveyRequest.recordSelectedField(
                            this.minecraft.player,
                            this.container.base.getBlockPos(),
                            selectedMapCell,
                            cell.fieldId());
                }
            }
        }
    }

    private void toggleSelectedPin() {
        if (this.minecraft != null && this.minecraft.player != null && !selectedEntryId.isBlank()) {
            PacketVeinSurveyRequest.togglePin(
                    this.minecraft.player, this.container.base.getBlockPos(), selectedEntryId);
        }
    }

    public void onJournalSynced() {
        journalLoaded = true;
        updateJournalTooltip();
        List<VeinSurveyEntry> entries = VeinSurveyClientCache.entries();
        if (!entries.isEmpty()
                && entries.stream().noneMatch(entry -> entry.getId().equals(selectedEntryId))) {
            selectedEntryId = entries.getFirst().getId();
        }
        if (!entries.isEmpty()) {
            scrollOffset =
                    Math.min(scrollOffset, Math.max(0, entries.size() - journalVisibleRows()));
        } else {
            scrollOffset = 0;
            selectedEntryId = "";
        }
        refreshTabButtons();
    }

    public void onScanSynced() {
        if (selectedMapCell < 0 || selectedMapCell >= 25) selectedMapCell = 12;
        if (journalLoaded) updateJournalTooltip();
    }

    private void updateJournalTooltip() {
        if (journalButton == null) return;
        var coverage = VeinSurveyClientCache.journalCoverage();
        String text =
                String.format(
                        Locale.ROOT,
                        tr("journal.coverage"),
                        coverage.resourceChunks(),
                        coverage.detectedFields(),
                        coverage.savedFields(),
                        coverage.detectedFields(),
                        coverage.totalSaved());
        journalButton.setTooltip(Tooltip.create(Component.literal(text)));
    }

    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {}

    private int contentBottom() {
        return this.imageHeight - 83;
    }

    private int footerPanelY() {
        return this.imageHeight - 75;
    }

    private int footerDividerX() {
        return this.imageWidth < 400 ? this.imageWidth - 112 : this.imageWidth - 190;
    }

    private int footerProgressWidth() {
        boolean compact = this.imageWidth < 400;

        int desiredWidth =
                compact
                        ? Math.max(70, Math.min(180, this.imageWidth - 170))
                        : Math.max(140, Math.min(240, this.imageWidth - 220));

        return Math.max(48, Math.min(desiredWidth, footerDividerX() - 36));
    }

    private int mapCellSize() {
        if (this.imageHeight < 270) return 9;
        if (this.imageHeight < 310) return 11;
        if (this.imageHeight < 345) return 13;
        return 15;
    }

    private int mapX() {
        int gridWidth = mapCellSize() * 5 + MAP_GAP * 4;

        return 14 + Math.max(18, (122 - gridWidth) / 2);
    }

    private int mapY() {
        if (this.imageHeight < 270) return 68;
        if (this.imageHeight < 310) return 74;
        if (this.imageHeight < 345) return 79;
        return 96;
    }

    private int mapGridHeight() {
        return mapCellSize() * 5 + MAP_GAP * 4;
    }

    private int geologyPanelY() {
        return mapY() + mapGridHeight() + 7;
    }

    private int lowerPanelY() {
        return geologyPanelY();
    }

    private int worldPanelX() {
        return this.imageWidth < 390 ? 120 : this.imageWidth < 470 ? 130 : 140;
    }

    private int specimenWidth() {
        return Math.max(36, Math.min(66, this.imageWidth - worldPanelX() - 102));
    }

    private int specimenHeight() {
        int available = lowerPanelY() - 77 - 3;
        if (this.imageHeight < 300) return Math.max(32, Math.min(40, available));
        return Mth.clamp(available, 52, 83);
    }

    private int worldPanelTop() {

        if (this.imageHeight < 300) return 77 + specimenHeight() + 2;
        return lowerPanelY() + 2;
    }

    private int journalVisibleRows() {
        return Math.max(
                3,
                Math.min(
                        JOURNAL_VISIBLE_ROWS,
                        (contentBottom() - JOURNAL_ROW_Y - 5) / JOURNAL_ROW_H));
    }

    private int journalScrollbarThumbHeight(int trackHeight, int entryCount, int visibleRows) {
        if (trackHeight <= 0 || entryCount <= 0 || visibleRows <= 0)
            return Math.max(1, trackHeight);
        return Mth.clamp(
                (int) Math.round(trackHeight * (visibleRows / (double) entryCount)),
                Math.min(12, trackHeight),
                trackHeight);
    }

    private int journalMaxOffset() {
        return Math.max(0, VeinSurveyClientCache.entries().size() - journalVisibleRows());
    }

    private void scrollJournalTo(double localY) {
        List<VeinSurveyEntry> entries = VeinSurveyClientCache.entries();
        int visibleRows = journalVisibleRows();
        int maxOffset = Math.max(0, entries.size() - visibleRows);
        if (maxOffset == 0) {
            scrollOffset = 0;
            return;
        }
        int trackTop = JOURNAL_ROW_Y;
        int trackHeight = Math.max(1, visibleRows * JOURNAL_ROW_H - 2);
        int thumbHeight = journalScrollbarThumbHeight(trackHeight, entries.size(), visibleRows);
        int travel = Math.max(1, trackHeight - thumbHeight);
        double thumbTop = Mth.clamp(localY - thumbHeight / 2.0D, trackTop, trackTop + travel);
        scrollOffset =
                Mth.clamp(
                        (int) Math.round((thumbTop - trackTop) / travel * maxOffset), 0, maxOffset);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(
            GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        super.drawGuiContainerBackgroundLayer(graphics, partialTick, mouseX, mouseY);
        int x = this.guiLeft;
        int y = this.guiTop;
        int right = x + this.imageWidth;
        int bottom = y + this.imageHeight;
        int contentBottom = y + contentBottom();
        int footerTop = y + footerPanelY();

        graphics.fill(x - 3, y - 3, right + 3, bottom + 3, 0xC8000000);
        graphics.fill(x, y, right, bottom, ScreenQuarryVein.UiTheme.outer());
        graphics.fill(x + 2, y + 2, right - 2, bottom - 2, ScreenQuarryVein.UiTheme.background());
        frame(
                graphics,
                x,
                y,
                this.imageWidth,
                this.imageHeight,
                ScreenQuarryVein.UiTheme.borderBright());
        frame(
                graphics,
                x + 3,
                y + 3,
                this.imageWidth - 6,
                this.imageHeight - 6,
                ScreenQuarryVein.UiTheme.border());

        graphics.fill(x + 10, y + 8, right - 10, y + 28, ScreenQuarryVein.UiTheme.header());
        graphics.fill(x + 10, y + 8, right - 10, y + 9, ScreenQuarryVein.UiTheme.borderBright());
        graphics.fill(x + 10, y + 27, right - 10, y + 28, ScreenQuarryVein.UiTheme.panelDark());

        graphics.fill(x + 10, y + 30, right - 10, y + 52, ScreenQuarryVein.UiTheme.panelDark());
        frame(
                graphics,
                x + 10,
                y + 30,
                this.imageWidth - 20,
                22,
                ScreenQuarryVein.UiTheme.border());
        graphics.fill(x + 10, y + 57, right - 10, contentBottom, ScreenQuarryVein.UiTheme.panel());
        frame(
                graphics,
                x + 10,
                y + 57,
                this.imageWidth - 20,
                contentBottom - (y + 57),
                ScreenQuarryVein.UiTheme.border());
        graphics.fill(
                x + 10,
                footerTop - 4,
                right - 10,
                bottom - 8,
                ScreenQuarryVein.UiTheme.panelDark());
        frame(
                graphics,
                x + 10,
                footerTop - 4,
                this.imageWidth - 20,
                bottom - 8 - (footerTop - 4),
                ScreenQuarryVein.UiTheme.border());

        if (page == 0) drawOverviewBackground(graphics, x, y);
        else drawJournalBackground(graphics, x, y);
        drawFooterBackground(graphics, x, y);
    }

    private void drawOverviewBackground(GuiGraphicsExtractor graphics, int x, int y) {
        int bottom = y + contentBottom();
        int leftHeight = bottom - (y + 61);
        int panelX = worldPanelX();
        int rightX = x + panelX;
        int rightWidth = this.imageWidth - panelX - 14;
        int lowerY = y + lowerPanelY();
        int specimenH = specimenHeight();

        graphics.fill(x + 14, y + 61, x + 136, bottom, ScreenQuarryVein.UiTheme.panelAlt());
        frame(graphics, x + 14, y + 61, 122, leftHeight, ScreenQuarryVein.UiTheme.border());

        graphics.fill(
                rightX,
                y + 61,
                x + this.imageWidth - 14,
                bottom,
                ScreenQuarryVein.UiTheme.panelAlt());
        frame(graphics, rightX, y + 61, rightWidth, leftHeight, ScreenQuarryVein.UiTheme.border());

        drawScanGrid(graphics, x + mapX(), y + mapY());
        drawGeologyStages(graphics, x + 14, lowerY, 122, bottom - lowerY);

        int specimenW = specimenWidth();
        drawSpecimenBackground(
                graphics, x + panelX + 8, y + 77, specimenW, specimenH, viewForOverview());
        int amountX = x + panelX + 8 + specimenW + 7;
        int amountWidth = Math.max(36, x + this.imageWidth - 20 - amountX);
        drawAmountPanel(graphics, amountX, y + 77, amountWidth, specimenH, viewForOverview());

        int worldX = x + panelX + WORLD_PANEL_PAD;
        int worldY = y + worldPanelTop();
        int worldW = Math.max(70, x + this.imageWidth - 14 - worldX - 2);
        int worldH = Math.max(22, bottom - worldY - 2);
        graphics.fill(
                worldX,
                worldY,
                worldX + worldW,
                worldY + worldH,
                ScreenQuarryVein.UiTheme.panelDark());
        frame(graphics, worldX, worldY, worldW, worldH, ScreenQuarryVein.UiTheme.border());
        graphics.fill(
                worldX + 2,
                worldY + 2,
                worldX + worldW - 2,
                worldY + 3,
                ScreenQuarryVein.UiTheme.borderBright());
        drawDrillingProgressPanel(
                graphics,
                worldX + 4,
                worldY + 13,
                worldW - 8,
                Math.max(8, worldH - 16),
                viewForOverview());
    }

    private void drawScanGrid(GuiGraphicsExtractor graphics, int screenX, int screenY) {
        List<PacketVeinSurveySync.ScanCell> cells = VeinSurveyClientCache.cells();
        int cellSize = mapCellSize();
        int pitch = cellSize + MAP_GAP;
        int gridWidth = cellSize * 5 + MAP_GAP * 4;
        int gridHeight = gridWidth;

        graphics.fill(
                screenX - 3,
                screenY,
                screenX + gridWidth + 3,
                screenY + gridHeight + 3,
                0xFF080F15);
        graphics.fill(
                screenX - 2,
                screenY,
                screenX + gridWidth + 2,
                screenY + gridHeight + 2,
                0xFF111D27);
        graphics.fill(screenX - 3, screenY, screenX - 2, screenY + gridHeight + 2, 0xFF526B7A);
        graphics.fill(
                screenX + gridWidth + 2,
                screenY,
                screenX + gridWidth + 3,
                screenY + gridHeight + 2,
                0xFF354A57);
        graphics.fill(
                screenX - 2,
                screenY + gridHeight + 2,
                screenX + gridWidth + 3,
                screenY + gridHeight + 3,
                0xFF354A57);

        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 5; col++) {
                int index = row * 5 + col;
                int cellX = screenX + col * pitch;
                int cellY = screenY + row * pitch;
                PacketVeinSurveySync.ScanCell cell = index < cells.size() ? cells.get(index) : null;
                int base = cellColor(cell);
                int accent = cellAccent(cell);

                graphics.fill(
                        cellX - 1,
                        cellY - 1,
                        cellX + cellSize + 1,
                        cellY + cellSize + 1,
                        0xFF050A0F);
                graphics.fill(cellX, cellY, cellX + cellSize, cellY + cellSize, base);

                graphics.fill(cellX, cellY, cellX + cellSize, cellY + 1, accent);
                graphics.fill(
                        cellX, cellY + cellSize - 1, cellX + cellSize, cellY + cellSize, accent);
                graphics.fill(cellX, cellY, cellX + 1, cellY + cellSize, accent);
                graphics.fill(
                        cellX + cellSize - 1, cellY, cellX + cellSize, cellY + cellSize, accent);

                int iconInset = cellSize >= 13 ? 2 : 1;
                if (cellSize >= 13) {
                    graphics.fill(
                            cellX + 1, cellY + 1, cellX + cellSize - 1, cellY + 2, 0x4AFFFFFF);
                    graphics.fill(
                            cellX + 1,
                            cellY + cellSize - 2,
                            cellX + cellSize - 1,
                            cellY + cellSize - 1,
                            0x66000000);
                    graphics.fill(
                            cellX + 1, cellY + 2, cellX + 2, cellY + cellSize - 2, 0x24FFFFFF);
                    graphics.fill(
                            cellX + cellSize - 2,
                            cellY + 2,
                            cellX + cellSize - 1,
                            cellY + cellSize - 2,
                            0x44000000);
                }

                if (cell != null && cell.scanned() && Type.getID(cell.typeId()) != Type.EMPTY) {
                    Type foundType = Type.getID(cell.typeId());
                    TextureAtlasSprite resourceSprite =
                            getMapResourceSprite(foundType, cell.meta(), cell.oldMineral());
                    if (resourceSprite != null) {
                        int tint = getMapResourceTint(foundType, cell.meta(), cell.oldMineral());
                        drawSprite(
                                graphics,
                                cellX + iconInset,
                                cellY + iconInset,
                                cellSize - iconInset * 2.0,
                                cellSize - iconInset * 2.0,
                                resourceSprite,
                                tint,
                                16.0D,
                                false,
                                false);
                    }
                }
            }
        }

        if (selectedMapCell >= 0 && selectedMapCell < 25) {
            int col = selectedMapCell % 5;
            int row = selectedMapCell / 5;
            int bx = screenX + col * pitch;
            int by = screenY + row * pitch;
            int edge = ScreenQuarryVein.UiTheme.amber();
            graphics.fill(bx - 1, by - 1, bx + cellSize + 1, by + 1, edge);
            graphics.fill(bx - 1, by + cellSize - 1, bx + cellSize + 1, by + cellSize + 1, edge);
            graphics.fill(bx - 1, by - 1, bx + 1, by + cellSize + 1, edge);
            graphics.fill(bx + cellSize - 1, by - 1, bx + cellSize + 1, by + cellSize + 1, edge);
        }
    }

    private TextureAtlasSprite getMapResourceSprite(Type type, int meta, boolean oldMineral) {
        BlockState state = resourceBlockState(type, meta, oldMineral);
        if (state == null || this.minecraft == null) return null;

        if (type == Type.OIL || type == Type.GAS) {

            FluidState fluidState = state.getFluidState();
            if (!fluidState.isEmpty()) return getSafeFluidSprite(fluidState.getType());
            Fluid fluid = getMapFluid(type);
            if (fluid != null && fluid != Fluids.EMPTY) return getSafeFluidSprite(fluid);
        }

        var model = this.minecraft.getModelManager().getBlockStateModelSet().get(state);
        return model.particleMaterial(previewWorld(), BlockPos.ZERO, state).sprite();
    }

    private int getMapResourceTint(Type type, int meta, boolean oldMineral) {
        if (type != Type.OIL && type != Type.GAS) return 0xFFFFFFFF;
        BlockState state = resourceBlockState(type, meta, oldMineral);
        if (state != null) {
            FluidState fluidState = state.getFluidState();
            if (!fluidState.isEmpty()) return FluidAppearance.of(fluidState.getType()).tint();
        }
        Fluid fluid = getMapFluid(type);
        return fluid == null || fluid == Fluids.EMPTY
                ? 0xFFFFFFFF
                : FluidAppearance.of(fluid).tint();
    }

    private Fluid getMapFluid(Type type) {
        if (type == Type.GAS) return FluidName.fluidgas.getInstance().get();
        if (type != Type.OIL) return Fluids.EMPTY;

        String[] exactPaths = {"oil", "fluidoil", "fluid_oil", "oil_fluid", "crude_oil"};

        for (int pass = 0; pass < 2; pass++) {
            for (String path : exactPaths) {
                for (Identifier key : BuiltInRegistries.FLUID.keySet()) {
                    if ((pass == 1 || Constants.MOD_ID.equals(key.getNamespace()))
                            && path.equals(key.getPath())) {
                        Fluid candidate = BuiltInRegistries.FLUID.getValue(key);
                        if (candidate != Fluids.EMPTY) return candidate;
                    }
                }
            }
        }
        for (Identifier key : BuiltInRegistries.FLUID.keySet()) {
            String path = key.getPath().toLowerCase(Locale.ROOT);
            if (!Constants.MOD_ID.equals(key.getNamespace())
                    || !path.contains("oil")
                    || path.contains("waste")
                    || path.contains("dirty")
                    || path.contains("used")
                    || path.contains("contaminated")
                    || path.contains("heavy")) continue;
            Fluid candidate = BuiltInRegistries.FLUID.getValue(key);
            if (candidate != Fluids.EMPTY) return candidate;
        }
        return Fluids.EMPTY;
    }

    private TextureAtlasSprite getSafeFluidSprite(Fluid fluid) {
        Function<Identifier, TextureAtlasSprite> atlas =
                Minecraft.getInstance()
                                .getAtlasManager()
                                .getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS)
                        ::getSprite;
        if (fluid == null || fluid == Fluids.EMPTY) {
            return atlas.apply(MissingTextureAtlasSprite.getLocation());
        }
        FluidAppearance extensions = FluidAppearance.of(fluid);
        FluidStack stack = new FluidStack(fluid, 1000);
        Identifier texture = extensions.stillTexture();
        return atlas.apply(texture);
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
        Function<Identifier, TextureAtlasSprite> atlas =
                Minecraft.getInstance()
                                .getAtlasManager()
                                .getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS)
                        ::getSprite;
        if (sprite == null) sprite = atlas.apply(MissingTextureAtlasSprite.getLocation());
        if (width <= 0.0D || height <= 0.0D) return;

        GuiDraw.blitBlockAtlasRegion(
                graphics,
                (float) x,
                (float) y,
                (float) width,
                (float) height,
                sprite.getU0(),
                sprite.getU1(),
                sprite.getV0(),
                sprite.getV1(),
                color);
    }

    private static int cellColor(PacketVeinSurveySync.ScanCell cell) {
        if (cell == null || !cell.scanned()) return 0xFF19252F;
        return switch (Type.getID(cell.typeId())) {
            case OIL -> 0xFF30241D;
            case GAS -> 0xFF172B35;
            case VEIN -> 0xFF1A3028;
            case EMPTY -> 0xFF252F38;
        };
    }

    private static int cellAccent(PacketVeinSurveySync.ScanCell cell) {
        if (cell == null || !cell.scanned()) return 0xFF526675;
        Type type = Type.getID(cell.typeId());
        return type == Type.EMPTY ? 0xFF84929D : typeColor(type);
    }

    private void drawSpecimenBackground(
            GuiGraphicsExtractor graphics, int x, int y, int width, int height, ResourceView view) {
        graphics.fill(x, y, x + width, y + height, ScreenQuarryVein.UiTheme.panelDark());
        frame(graphics, x, y, width, height, ScreenQuarryVein.UiTheme.borderBright());
        graphics.fill(x + 2, y + 2, x + width - 2, y + 3, 0xFF465D6C);
        graphics.fill(x + 3, y + height - 4, x + width - 3, y + height - 2, 0xFF080E13);

        boolean activelyWorking =
                this.container != null
                        && this.container.base != null
                        && this.container.base.isSurveyWorking();

        int scanProgress =
                Mth.clamp(
                        Math.max(this.container.base.progress, VeinSurveyClientCache.progress()),
                        0,
                        1200);

        boolean scanCompleted =
                this.container.base.isAreaScanCompleted()
                        || VeinSurveyClientCache.scanCompleted()
                        || scanProgress >= 1200;

        boolean scanSession =
                !scanCompleted
                        && ((view != null && view.scanning) || activelyWorking || scanProgress > 0);

        int accent =
                view != null && view.scanned && view.type != Type.EMPTY
                        ? typeColor(view.type)
                        : ScreenQuarryVein.UiTheme.amber();

        int segment =
                activelyWorking ? 6 + (int) ((System.currentTimeMillis() / 160L) % 4L) * 2 : 8;

        segment = Math.min(segment, Math.max(1, width - 10));

        graphics.fill(x + 4, y + 5, x + 4 + segment, y + 7, accent);
        graphics.fill(
                x + width - 4 - segment, y + height - 7, x + width - 4, y + height - 5, accent);
        graphics.fill(
                x + 4,
                y + height - 12,
                x + 6,
                y + height - 6,
                ScreenQuarryVein.UiTheme.borderBright());
        graphics.fill(
                x + width - 6,
                y + 6,
                x + width - 4,
                y + 12,
                ScreenQuarryVein.UiTheme.borderBright());

        if (scanSession) {
            int viewX = x + 4;
            int viewY = y + 5;
            int viewWidth = Math.max(1, width - 8);
            int viewHeight = Math.max(10, height - 18);

            drawUndergroundDrillingView(
                    graphics,
                    viewX,
                    viewY,
                    viewWidth,
                    viewHeight,
                    view,
                    scanProgress,
                    true,
                    activelyWorking);

            drawProgressBar(graphics, x + 5, y + height - 9, width - 10, 4, scanProgress);

            return;
        }

        if (view != null && view.scanned && view.type != Type.EMPTY) {
            BlockState specimen = resourceBlockState(view.type, view.meta, view.oldMineral);

            if (specimen != null && !specimen.isAir() && height >= 24) {
                long animationTick = System.currentTimeMillis();

                int modelLeft = x + 4;
                int modelTop = y + 4;
                int modelRight = x + width - 4;
                int modelBottom = y + height - 20;

                int modelWidth = modelRight - modelLeft;
                int modelHeight = modelBottom - modelTop;

                if (modelWidth >= 8 && modelHeight >= 8) {
                    float bob = (float) (Math.sin(animationTick / 260.0D));

                    float rotation = (animationTick % 7200L) / 20.0F;

                    float specimenSize = Math.max(5.0F, Math.min(modelWidth, modelHeight) * 0.62F);

                    int destroyCount = ModelBakery.DESTROY_TYPES.size();
                    long breakCycle =
                            destroyCount > 0 ? animationTick / 90L % (destroyCount + 5L) : 0L;

                    int destroyStage =
                            destroyCount > 0 && breakCycle < destroyCount ? (int) breakCycle : -1;

                    graphics.enableScissor(modelLeft, modelTop, modelRight, modelBottom);

                    try {
                        renderBlockModel(
                                graphics,
                                specimen,
                                currentResourceBlockPos(view),
                                modelLeft,
                                modelTop,
                                modelRight - modelLeft,
                                modelBottom - modelTop,
                                bob,
                                specimenSize,
                                rotation,
                                destroyStage);
                    } finally {
                        graphics.disableScissor();
                    }
                }
            }

            graphics.fill(x + 5, y + height - 17, x + width - 5, y + height - 16, 0x553FFFFF);

            graphics.centeredText(
                    this.font,
                    sizeName(view.sizeId),
                    x + width / 2,
                    y + height - 13,
                    legacyTextColor(amountColor(view.type)));

            return;
        }

        drawUndergroundDrillingView(
                graphics,
                x + 4,
                y + 5,
                Math.max(1, width - 8),
                Math.max(10, height - 8),
                view,
                scanProgress,
                false,
                false);
    }

    private void renderBlockModel(
            GuiGraphicsExtractor graphics,
            BlockState state,
            BlockPos worldPos,
            int x,
            int y,
            int width,
            int height,
            float bob,
            float size,
            float rotation,
            int destroyStage) {
        if (state == null || state.isAir() || size < 5.0F || this.minecraft == null) return;
        BlockPos pos = worldPos == null ? BlockPos.ZERO : worldPos.immutable();
        ScannerPreviewPictureInPicture.submit(
                graphics,
                x,
                y,
                width,
                height,
                (pose, buffers) -> {
                    BlockAndTintGetter world = previewWorld();
                    var lights = RenderSystem.getShaderLights();
                    this.minecraft.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
                    try {
                        pose.translate(width / 2.0F, height / 2.0F + bob, 0);
                        pose.mulPose(Axis.YP.rotationDegrees(rotation));
                        pose.mulPose(Axis.XP.rotationDegrees(22.0F));
                        pose.scale(size * 0.78F, -size * 0.78F, size * 0.78F);
                        pose.translate(-0.5F, -0.5F, -0.5F);

                        this.previewModels.emit(
                                this.minecraft,
                                world,
                                state,
                                pos,
                                this.previewRandom,
                                state.getSeed(pos),
                                pose.last(),
                                ScannerBlockModels.ALL_FACES,
                                -1,
                                LightCoordsUtil.FULL_BRIGHT,
                                buffers::getBuffer);
                        buffers.endBatch();
                        if (this.minecraft.level != null) {
                            this.previewModels.emitDamage(
                                    this.minecraft,
                                    world,
                                    state,
                                    pos,
                                    this.previewRandom,
                                    pose.last(),
                                    ScannerBlockModels.ALL_FACES,
                                    LightCoordsUtil.FULL_BRIGHT,
                                    buffers,
                                    destroyStage);
                        }
                        buffers.endBatch();
                    } finally {
                        RenderSystem.setShaderLights(lights);
                    }
                });
    }

    private BlockAndTintGetter previewWorld() {
        return this.minecraft.level == null ? BlockAndTintGetter.EMPTY : this.minecraft.level;
    }

    private void drawUndergroundDrillingView(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            ResourceView view,
            int rawProgress,
            boolean scanSession,
            boolean activelyWorking) {
        if (width < 3 || height < 3 || this.minecraft == null) return;

        int progress = Mth.clamp(rawProgress, 0, 1200);
        BlockState surfaceState;
        BlockPos surfacePos;
        boolean useWorldSample =
                scanSession || view == null || !view.scanned || view.type == Type.EMPTY;

        if (useWorldSample) {
            int requestedDepth =
                    scanSession
                            ? Mth.clamp(
                                    (int)
                                            Math.ceil(
                                                    Math.max(1, terrainProfileDepth)
                                                            * (progress / 1200.0D)),
                                    1,
                                    Math.max(1, terrainProfileDepth))
                            : 1;
            DrillSample sample = getDrillingSampleAtDepth(requestedDepth, view);
            surfaceState = sample.state();
            surfacePos = sample.pos();
        } else {
            surfaceState = resourceBlockState(view.type, view.meta, view.oldMineral);
            surfacePos = currentResourceBlockPos(view);
            if (surfaceState == null || surfaceState.isAir()) {
                DrillSample sample = getDrillingSampleAtDepth(1, view);
                surfaceState = sample.state();
                surfacePos = sample.pos();
            }
        }

        if (surfaceState == null || surfaceState.isAir())
            surfaceState = Blocks.STONE.defaultBlockState();
        TextureAtlasSprite surfaceSprite = getDrillingFaceSprite(surfaceState, surfacePos);
        int surfaceTint = getDrillingSurfaceTint(surfaceState, surfacePos);
        long now = System.currentTimeMillis();

        graphics.fill(x, y, x + width, y + height, 0xFF171D23);
        graphics.enableScissor(x, y, x + width, y + height);
        try {
            drawPerspectiveRockSurface(
                    graphics,
                    x,
                    y,
                    width,
                    height,
                    surfaceSprite,
                    surfaceTint,
                    activelyWorking,
                    now);

            int hazeHeight = Math.max(1, height / 7);
            int edgeWidth = Math.max(1, width / 12);
            graphics.fill(x, y, x + width, y + hazeHeight, 0x52040A11);
            graphics.fill(x, y, x + edgeWidth, y + height, 0x2600080F);
            graphics.fill(x + width - edgeWidth, y, x + width, y + height, 0x2600080F);
            graphics.fill(
                    x, y + height - Math.max(2, height / 12), x + width, y + height, 0x3502080D);

            if (scanSession && progress > 0 && !ModelBakery.DESTROY_STAGES.isEmpty()) {
                int destroyStage = getDrillingDestroyStage(progress);
                if (destroyStage >= 0 && destroyStage < ModelBakery.DESTROY_STAGES.size()) {
                    TextureAtlasSprite damageSprite =
                            this.minecraft
                                    .getAtlasManager()
                                    .getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS)
                                    .getSprite(ModelBakery.DESTROY_STAGES.get(destroyStage));
                    drawSprite(
                            graphics,
                            x,
                            y,
                            width,
                            height,
                            damageSprite,
                            0xD8FFFFFF,
                            16.0D,
                            false,
                            false);
                }
            }

            if (activelyWorking) {
                drawDrillingDust(graphics, x, y, width, height, surfacePos, progress, now);
            }

            int stateColor =
                    activelyWorking
                            ? ScreenQuarryVein.UiTheme.amber()
                            : scanSession
                                    ? ScreenQuarryVein.UiTheme.blue()
                                    : view != null && view.scanned && view.type != Type.EMPTY
                                            ? ScreenQuarryVein.UiTheme.green()
                                            : ScreenQuarryVein.UiTheme.muted();
            graphics.fill(x + 3, y + 3, x + 9, y + 9, 0xB8081017);
            if (activelyWorking) {
                int pulse = (int) ((now / 120L) % 2L);
                graphics.fill(x + 4, y + 4, x + 7 + pulse, y + 7 + pulse, stateColor);
            } else {
                graphics.fill(x + 4, y + 4, x + 7, y + 7, stateColor);
            }

        } finally {

            graphics.disableScissor();
        }
    }

    private TextureAtlasSprite getDrillingFaceSprite(BlockState state, BlockPos pos) {
        if (this.minecraft == null || state == null) {
            return Minecraft.getInstance()
                    .getAtlasManager()
                    .getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS)
                    .getSprite(MissingTextureAtlasSprite.getLocation());
        }

        var model = this.minecraft.getModelManager().getBlockStateModelSet().get(state);
        BlockAndTintGetter world = previewWorld();
        BlockPos samplePos = pos == null ? BlockPos.ZERO : pos;
        this.previewRandom.setSeed(state.getSeed(samplePos));
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(world, samplePos, state, this.previewRandom, parts);
        for (BlockStateModelPart part : parts) {
            var top = part.getQuads(Direction.UP);
            if (!top.isEmpty()) {
                return top.getFirst().materialInfo().sprite();
            }
        }
        return model.particleMaterial(world, samplePos, state).sprite();
    }

    private int getDrillingSurfaceTint(BlockState state, BlockPos pos) {
        if (this.minecraft == null
                || this.minecraft.level == null
                || state == null
                || pos == null) {
            return 0xFFFFFFFF;
        }
        var tint = this.minecraft.getBlockColors().getTintSource(state, 0);
        return tint == null ? -1 : 0xFF000000 | tint.colorInWorld(state, this.minecraft.level, pos);
    }

    private void drawPerspectiveRockSurface(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            TextureAtlasSprite sprite,
            int tint,
            boolean vibrating,
            long now) {
        if (sprite == null || width <= 0 || height <= 0) return;

        float jitterX = vibrating ? (float) Math.sin(now / 19.0D) * 0.85F : 0.0F;
        float jitterY = vibrating ? (float) Math.sin(now / 27.0D) * 0.4F : 0.0F;
        int minTileSize = Math.max(3, Math.min(5, height / 9));
        int maxTileSize = Mth.clamp(height / 4, minTileSize, 16);
        GuiDraw.submitBlockAtlasBatch(
                graphics,
                x,
                y,
                width,
                height,
                (matrix, buffer) -> {
                    float rowY = y + jitterY;
                    int row = 0;
                    while (rowY < y + height) {
                        float depth = Mth.clamp((rowY - y) / height, 0.0F, 1.0F);
                        int tileSize =
                                Mth.clamp(
                                        Math.round(
                                                minTileSize + (maxTileSize - minTileSize) * depth),
                                        minTileSize,
                                        maxTileSize);
                        float rowOffset = ((row & 1) == 0 ? 0.0F : tileSize * 0.5F) + jitterX;
                        float tileX = x - tileSize + rowOffset;
                        while (tileX > x) tileX -= tileSize;

                        for (; tileX < x + width; tileX += tileSize) {
                            float right = tileX + tileSize;
                            float bottom = rowY + tileSize;
                            buffer.addVertexWith2DPose(matrix, tileX, rowY)
                                    .setUv(sprite.getU0(), sprite.getV0())
                                    .setColor(tint);
                            buffer.addVertexWith2DPose(matrix, tileX, bottom)
                                    .setUv(sprite.getU0(), sprite.getV1())
                                    .setColor(tint);
                            buffer.addVertexWith2DPose(matrix, right, bottom)
                                    .setUv(sprite.getU1(), sprite.getV1())
                                    .setColor(tint);
                            buffer.addVertexWith2DPose(matrix, right, rowY)
                                    .setUv(sprite.getU1(), sprite.getV0())
                                    .setColor(tint);
                        }
                        rowY += tileSize;
                        row++;
                    }
                });
    }

    private int getDrillingDestroyStage(int progress) {
        int stageCount = ModelBakery.DESTROY_STAGES.size();
        if (stageCount == 0 || progress <= 0) return -1;
        int depthBlocks = Math.max(1, terrainProfileDepth);
        int progressPerBlock = Math.max(1, (int) Math.ceil(1200.0D / depthBlocks));
        int blockProgress = Math.floorMod(progress, progressPerBlock);
        return Mth.clamp(blockProgress * stageCount / progressPerBlock, 0, stageCount - 1);
    }

    private void drawDrillingDust(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            BlockPos targetPos,
            int progress,
            long now) {
        if (width < 7 || height < 7) return;
        int spreadX = Math.max(1, width / 3);
        int spreadY = Math.max(1, height / 4);
        int count = 3 + Math.floorMod(progress / 70, 3);
        long seed =
                (targetPos == null ? 0L : targetPos.asLong())
                        ^ ((now / 95L) * 0x9E3779B97F4A7C15L)
                        ^ progress;

        for (int i = 0; i < count; i++) {
            int hash = (int) (seed + 0x9E3779B97F4A7C15L * (i + 1L));
            hash ^= hash >>> 16;
            hash *= 0x7feb352d;
            hash ^= hash >>> 15;
            hash *= 0x846ca68b;
            hash ^= hash >>> 16;

            int px = x + width / 2 - spreadX / 2 + Math.floorMod(hash, spreadX);
            int py = y + (height * 2 / 3) + Math.floorMod(hash >>> 8, spreadY);
            int size = 1 + ((hash >>> 15) & 1);
            px = Mth.clamp(px, x, x + width - 1);
            py = Mth.clamp(py, y, y + height - 1);
            int dustColor = (i % 3 == 0) ? 0xB8D4C7B2 : 0xA6B8C3CC;
            graphics.fill(
                    px,
                    py,
                    Math.min(x + width, px + size),
                    Math.min(y + height, py + size),
                    dustColor);
        }
    }

    private DrillSample getDrillingSampleAtDepth(int requestedDepth, ResourceView view) {
        Minecraft mc = this.minecraft;
        BlockPos fallbackPos =
                this.container != null && this.container.base != null
                        ? this.container.base.getBlockPos().below()
                        : BlockPos.ZERO;
        if (mc == null || !(mc.level instanceof ClientLevel level)) {
            return new DrillSample(fallbackPos, Blocks.STONE.defaultBlockState());
        }

        int sampleChunkX = view == null ? selectedMapChunkX() : view.chunkX;
        int sampleChunkZ = view == null ? selectedMapChunkZ() : view.chunkZ;
        if (!level.hasChunk(sampleChunkX, sampleChunkZ)) {
            BlockState fallback = level.getBlockState(fallbackPos);
            return isVisibleDrillingBlock(fallback)
                    ? new DrillSample(fallbackPos, fallback)
                    : new DrillSample(fallbackPos, Blocks.STONE.defaultBlockState());
        }

        int sampleX =
                Mth.clamp(
                        (sampleChunkX << 4) + 8, (sampleChunkX << 4) + 1, (sampleChunkX << 4) + 14);
        int sampleZ =
                Mth.clamp(
                        (sampleChunkZ << 4) + 8, (sampleChunkZ << 4) + 1, (sampleChunkZ << 4) + 14);
        int surfaceY =
                Mth.clamp(
                        level.getHeight(Heightmap.Types.WORLD_SURFACE, sampleX, sampleZ) - 1,
                        level.getMinY() + 1,
                        level.getMaxY() - 1);

        int targetY = Math.max(level.getMinY() + 1, surfaceY - Math.max(0, requestedDepth - 1));
        BlockPos target = new BlockPos(sampleX, targetY, sampleZ);

        for (int offset = 0; offset <= 8 && targetY - offset > level.getMinY(); offset++) {
            BlockPos candidate = target.below(offset);
            BlockState state = level.getBlockState(candidate);
            if (isVisibleDrillingBlock(state)) return new DrillSample(candidate, state);
        }
        return new DrillSample(target, Blocks.STONE.defaultBlockState());
    }

    private boolean isVisibleDrillingBlock(BlockState state) {
        return state != null
                && !state.isAir()
                && state.getRenderShape() != RenderShape.INVISIBLE
                && state.getFluidState().isEmpty();
    }

    private void drawDrillingProgressPanel(
            GuiGraphicsExtractor graphics, int x, int y, int width, int height, ResourceView view) {
        if (width < 28 || height < 8) return;
        int progress =
                Mth.clamp(
                        Math.max(this.container.base.progress, VeinSurveyClientCache.progress()),
                        0,
                        1200);
        boolean completed =
                this.container.base.isAreaScanCompleted() || VeinSurveyClientCache.scanCompleted();
        boolean activelyWorking = !completed && this.container.base.isSurveyWorking();
        boolean paused = !completed && !activelyWorking && progress > 0;
        String state =
                completed
                        ? (view.type == Type.EMPTY
                                ? tr("status.scan_complete_empty")
                                : tr("status.deposit_found"))
                        : activelyWorking
                                ? tr("status.drilling_and_probing")
                                : paused
                                        ? tr("status.paused_waiting")
                                        : tr("status.waiting_to_start");
        int stateColor =
                completed
                        ? view.type == Type.EMPTY
                                ? ScreenQuarryVein.UiTheme.red()
                                : ScreenQuarryVein.UiTheme.green()
                        : activelyWorking
                                ? ScreenQuarryVein.UiTheme.amber()
                                : paused
                                        ? ScreenQuarryVein.UiTheme.blue()
                                        : ScreenQuarryVein.UiTheme.muted();
        drawWrapped(graphics, state, x + 3, y, width - 6, 1, 9, stateColor);
        int barY = y + 13;
        if (barY + 5 <= y + height)
            drawProgressBar(graphics, x + 3, barY, width - 6, 4, completed ? 1200 : progress);
        if (height < 36) return;

        int diagramX = x + 4;
        int diagramY = y + 22;
        int diagramW = Math.max(14, Math.min(34, width / 5));
        int diagramH = Math.max(8, height - 25);
        int band1 = diagramY + Math.max(2, diagramH / 4);
        int band2 = diagramY + Math.max(4, diagramH * 2 / 3);
        graphics.fill(
                diagramX,
                diagramY,
                diagramX + diagramW,
                diagramY + diagramH,
                ScreenQuarryVein.UiTheme.diagramBackground());
        graphics.fill(
                diagramX + 1,
                diagramY + 1,
                diagramX + diagramW - 1,
                band1,
                ScreenQuarryVein.UiTheme.diagramLayerOne());
        graphics.fill(
                diagramX + 1,
                band1,
                diagramX + diagramW - 1,
                band2,
                ScreenQuarryVein.UiTheme.diagramLayerTwo());
        graphics.fill(
                diagramX + 1,
                band2,
                diagramX + diagramW - 1,
                diagramY + diagramH - 1,
                ScreenQuarryVein.UiTheme.diagramLayerThree());
        int shaftX = diagramX + diagramW / 2;
        int reveal =
                completed
                        ? diagramH - 4
                        : (int) Math.round(Math.max(0, diagramH - 5) * progress / 1200.0D);
        int headY = Math.min(diagramY + diagramH - 3, diagramY + 2 + reveal);
        graphics.fill(
                shaftX - 1,
                diagramY + 1,
                shaftX + 1,
                headY,
                ScreenQuarryVein.UiTheme.diagramShaft());
        graphics.fill(shaftX - 3, headY, shaftX + 3, headY + 2, ScreenQuarryVein.UiTheme.amber());
        graphics.fill(
                diagramX + 1,
                diagramY,
                diagramX + diagramW - 1,
                diagramY + 1,
                ScreenQuarryVein.UiTheme.diagramLayerOne());

        int textX = diagramX + diagramW + 8;
        int textW = width - (textX - x) - 3;
        int percent = completed ? 100 : progress * 100 / 1200;
        int depth =
                completed
                        ? Math.max(48, terrainProfileDepth)
                        : Math.max(0, terrainProfileDepth * progress / 1200);
        drawWrapped(
                graphics,
                String.format(Locale.ROOT, tr("progress.percent"), percent),
                textX,
                diagramY + 1,
                textW,
                1,
                9,
                ScreenQuarryVein.UiTheme.text());
        drawWrapped(
                graphics,
                String.format(Locale.ROOT, tr("progress.depth"), depth),
                textX,
                diagramY + 13,
                textW,
                1,
                9,
                ScreenQuarryVein.UiTheme.muted());
        if (completed && view.type != Type.EMPTY && diagramH >= 40) {
            String amountUnit =
                    (view.type == Type.OIL || view.type == Type.GAS)
                            ? tr("unit.millibuckets")
                            : tr("unit.blocks_short");
            drawWrapped(
                    graphics,
                    formatCompactAmount(view.current)
                            + " / "
                            + formatCompactAmount(view.capacity)
                            + " "
                            + amountUnit,
                    textX,
                    diagramY + 25,
                    textW,
                    1,
                    9,
                    typeColor(view.type));
        } else if (height >= 45) {
            drawWrapped(
                    graphics,
                    String.format(Locale.ROOT, tr("map.chunk_short"), view.chunkX, view.chunkZ),
                    textX,
                    diagramY + 25,
                    textW,
                    1,
                    9,
                    ScreenQuarryVein.UiTheme.muted());
        }
    }

    private void drawAmountPanel(
            GuiGraphicsExtractor graphics, int x, int y, int width, int height, ResourceView view) {
        graphics.fill(x, y, x + width, y + height, ScreenQuarryVein.UiTheme.border());
        frame(graphics, x, y, width, height, ScreenQuarryVein.UiTheme.border());
        int textWidth = Math.max(36, width - 8);
        String title =
                view.scanning
                        ? tr("status.probing")
                        : view.scanned
                                ? tr("status.survey_result")
                                : tr("status.waiting_for_signal");
        drawWrapped(
                graphics,
                title,
                x + 4,
                y + 4,
                textWidth,
                1,
                9,
                ScreenQuarryVein.UiTheme.panelAlt());

        if (height < 64) {
            if (view.scanning) {
                int progress =
                        Mth.clamp(
                                Math.max(
                                        this.container.base.progress,
                                        VeinSurveyClientCache.progress()),
                                0,
                                1200);
                String[] stages = {tr("stage.soil"), tr("stage.stone"), tr("stage.deep_stone")};
                drawWrapped(
                        graphics,
                        stages[Math.min(2, progress / 400)],
                        x + 4,
                        y + 15,
                        textWidth,
                        1,
                        9,
                        ScreenQuarryVein.UiTheme.amber());
                drawProgressBar(graphics, x + 4, y + height - 9, width - 8, 4, progress);
                return;
            }
            if (!view.scanned || view.type == Type.EMPTY) {
                drawWrapped(
                        graphics,
                        view.scanned
                                ? tr("status.deposit_not_found")
                                : tr("status.waiting_for_signal_sentence"),
                        x + 4,
                        y + 15,
                        textWidth,
                        height < 39 ? 1 : 2,
                        8,
                        view.scanned
                                ? ScreenQuarryVein.UiTheme.red()
                                : ScreenQuarryVein.UiTheme.muted());
                return;
            }
            drawWrapped(
                    graphics,
                    resourceName(view.type, view.meta, view.oldMineral),
                    x + 4,
                    y + 12,
                    textWidth,
                    height < 39 ? 1 : 2,
                    8,
                    typeColor(view.type));
            String compactUnit =
                    (view.type == Type.OIL || view.type == Type.GAS)
                            ? tr("unit.millibuckets")
                            : tr("unit.blocks_short");
            String compactAmount =
                    formatCompactAmount(view.current)
                            + "/"
                            + formatCompactAmount(view.capacity)
                            + " "
                            + compactUnit;
            drawWrapped(
                    graphics,
                    compactAmount,
                    x + 4,
                    y + height - 10,
                    textWidth,
                    1,
                    9,
                    view.current <= 0 ? ScreenQuarryVein.UiTheme.red() : amountColor(view.type));
            return;
        }

        if (view.scanning) {
            int progress =
                    Math.max(
                            0,
                            Math.min(
                                    1200,
                                    Math.max(
                                            this.container.base.progress,
                                            VeinSurveyClientCache.progress())));
            int stage = Math.min(2, progress / 400);
            String[] stageNames = {tr("stage.soil"), tr("stage.stone"), tr("stage.deep_stone")};
            drawWrapped(
                    graphics,
                    tr("status.drilling") + dots(),
                    x + 4,
                    y + 17,
                    textWidth,
                    1,
                    10,
                    ScreenQuarryVein.UiTheme.amber());
            drawWrapped(
                    graphics,
                    stageNames[stage],
                    x + 4,
                    y + 29,
                    textWidth,
                    1,
                    9,
                    ScreenQuarryVein.UiTheme.text());
            drawProgressBar(graphics, x + 4, y + height - 13, width - 8, 6, progress);
            return;
        }

        if (!view.scanned) {
            drawWrapped(
                    graphics,
                    tr("status.waiting_for_scanner_data"),
                    x + 4,
                    y + 18,
                    textWidth,
                    2,
                    9,
                    ScreenQuarryVein.UiTheme.muted());
            return;
        }

        if (view.type == Type.EMPTY) {
            drawWrapped(
                    graphics,
                    tr("status.deposit_not_found"),
                    x + 4,
                    y + 19,
                    textWidth,
                    2,
                    9,
                    ScreenQuarryVein.UiTheme.muted());
            drawWrapped(
                    graphics,
                    tr("status.cell_checked_empty"),
                    x + 4,
                    y + 39,
                    textWidth,
                    2,
                    9,
                    ScreenQuarryVein.UiTheme.muted());
            return;
        }

        String name = resourceName(view.type, view.meta, view.oldMineral);
        drawWrapped(graphics, name, x + 4, y + 17, textWidth, 2, 9, typeColor(view.type));
        String unit =
                (view.type == Type.OIL || view.type == Type.GAS)
                        ? " " + tr("unit.millibuckets")
                        : " " + tr("unit.units_short");
        int valueY = y + Math.min(height - 25, 37);
        long now = System.currentTimeMillis();
        if (view.current != lastDisplayedAmount) {
            lastDisplayedAmount = view.current;
            amountPulseUntil = now + 350L;
        }
        int currentColor =
                now < amountPulseUntil
                        ? 0xFFFFFFFF
                        : view.current <= 0
                                ? ScreenQuarryVein.UiTheme.red()
                                : amountColor(view.type);
        String amount = formatAmount(view.current) + " / " + formatAmount(view.capacity) + unit;
        drawWrapped(graphics, amount, x + 4, valueY, textWidth, 1, 9, currentColor);
        int barY = Math.min(y + height - 15, valueY + 11);
        drawAmountBar(graphics, x + 4, barY, width - 8, 5, view.current, view.capacity, view.type);
        String detail =
                view.current <= 0
                        ? tr("status.depleted")
                        : (view.type == Type.OIL || view.type == Type.GAS)
                                ? String.format(
                                        Locale.ROOT,
                                        tr("resource.oil_rate_detail"),
                                        sizeName(view.sizeId),
                                        view.extractionRate)
                                : String.format(
                                        Locale.ROOT,
                                        tr("resource.vein_detail"),
                                        sizeName(view.sizeId));
        drawWrapped(
                graphics,
                detail,
                x + 4,
                y + height - 10,
                textWidth,
                1,
                9,
                view.current <= 0 ? ScreenQuarryVein.UiTheme.red() : typeColor(view.type));
    }

    private void drawGeologyStages(
            GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (width < 20 || height < 10) {
            return;
        }

        int right = x + width;
        int bottom = y + height;

        int progress =
                Mth.clamp(
                        Math.max(this.container.base.progress, VeinSurveyClientCache.progress()),
                        0,
                        1200);

        boolean complete =
                this.container.base.isAreaScanCompleted() || VeinSurveyClientCache.scanCompleted();

        boolean showResults = complete && height >= 88;

        graphics.fill(x + 3, y, right - 3, bottom, ScreenQuarryVein.UiTheme.card());
        frame(graphics, x + 2, y, width - 4, height, ScreenQuarryVein.UiTheme.border());

        graphics.fill(x + 3, y + 1, right - 3, y + 13, ScreenQuarryVein.UiTheme.panelDark());
        graphics.fill(x + 3, y + 1, x + 5, y + 13, ScreenQuarryVein.UiTheme.blue());
        graphics.fill(x + 5, y + 1, right - 3, y + 2, ScreenQuarryVein.UiTheme.borderBright());

        int resultReserve = showResults ? 37 : 7;

        int trackX = x + 15;
        int trackTop = y + 14;
        int trackBottom = bottom - resultReserve;

        if (trackBottom <= trackTop) {
            return;
        }

        int trackHeight = trackBottom - trackTop;

        graphics.fill(
                trackX - 3, trackTop, trackX + 3, trackBottom, ScreenQuarryVein.UiTheme.inset());

        graphics.fill(trackX - 1, trackTop, trackX + 1, trackBottom, 0xFF8497A0);

        for (int stage = 0; stage < 3; stage++) {
            int segmentTop = trackTop + stage * trackHeight / 3;
            int segmentBottom = trackTop + (stage + 1) * trackHeight / 3;

            if (segmentBottom <= segmentTop) {
                continue;
            }

            int centerY = segmentTop + (segmentBottom - segmentTop) / 2;

            boolean passed = complete || progress >= (stage + 1) * 400;

            boolean active = !complete && progress >= stage * 400 && progress < (stage + 1) * 400;

            int stateColor =
                    passed
                            ? ScreenQuarryVein.UiTheme.green()
                            : active ? ScreenQuarryVein.UiTheme.amber() : 0xFF8B9BA2;

            if (passed) {
                graphics.fill(
                        trackX - 2,
                        segmentTop,
                        trackX + 2,
                        segmentBottom,
                        ScreenQuarryVein.UiTheme.green());
            } else if (active) {
                int activeFill =
                        Mth.clamp(
                                (int)
                                        Math.round(
                                                (segmentBottom - segmentTop)
                                                        * ((progress % 400) / 400.0D)),
                                0,
                                segmentBottom - segmentTop);

                if (activeFill > 0) {
                    graphics.fill(
                            trackX - 2,
                            segmentTop,
                            trackX + 2,
                            segmentTop + activeFill,
                            ScreenQuarryVein.UiTheme.amber());
                }
            }

            graphics.fill(
                    trackX - 4,
                    centerY - 3,
                    trackX + 5,
                    centerY + 4,
                    ScreenQuarryVein.UiTheme.surface());

            graphics.fill(trackX - 2, centerY - 1, trackX + 3, centerY + 2, stateColor);

            graphics.fill(
                    trackX - 2,
                    centerY - 1,
                    trackX + 2,
                    centerY,
                    ScreenQuarryVein.UiTheme.borderBright());
        }
    }

    private void drawGeologyText(GuiGraphicsExtractor graphics, int found, int uniqueFields) {
        int y = geologyPanelY();
        int height = contentBottom() - y;

        if (height < 1) {
            return;
        }

        int panelRight = 133;

        graphics.fill(18, y + 1, panelRight, y + 12, ScreenQuarryVein.UiTheme.panelDark());
        graphics.fill(18, y + 1, 20, y + 12, ScreenQuarryVein.UiTheme.blue());

        graphics.text(
                this.font,
                tr("geology.title"),
                23,
                y + 2,
                legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                false);

        int progress =
                Mth.clamp(
                        Math.max(this.container.base.progress, VeinSurveyClientCache.progress()),
                        0,
                        1200);

        boolean complete =
                this.container.base.isAreaScanCompleted() || VeinSurveyClientCache.scanCompleted();

        boolean showResults = complete && height >= 88;

        int activeStage =
                complete || (!this.container.base.isSurveyWorking() && progress == 0)
                        ? -1
                        : Math.min(2, progress / 400);

        int resultReserve = showResults ? 34 : 0;
        int availableForRows = Math.max(1, height - 14 - resultReserve);

        int rowHeight = Math.max(9, Math.min(18, availableForRows / 3));

        int firstY = y + 13;

        String[] names =
                rowHeight >= 17
                        ? new String[] {tr("stage.soil"), tr("stage.stone"), tr("stage.deep_stone")}
                        : new String[] {tr("stage.soil"), tr("stage.stone"), tr("stage.depth")};

        for (int stage = 0; stage < 3; stage++) {
            int rowY = firstY + stage * rowHeight;

            if (rowY + rowHeight > y + height - resultReserve) {
                break;
            }

            boolean active = stage == activeStage;
            boolean passed = complete || stage < activeStage;

            String state =
                    passed
                            ? "✓"
                            : active
                                    ? this.container.base.isSurveyWorking()
                                            ? "●"
                                            : tr("status.paused_short")
                                    : "○";

            int stateColor =
                    passed
                            ? ScreenQuarryVein.UiTheme.green()
                            : active
                                    ? ScreenQuarryVein.UiTheme.amber()
                                    : ScreenQuarryVein.UiTheme.muted();

            int rowColor =
                    stage % 2 == 0
                            ? ScreenQuarryVein.UiTheme.card()
                            : ScreenQuarryVein.UiTheme.surfaceAlt();

            graphics.fill(22, rowY, panelRight - 1, rowY + rowHeight - 1, rowColor);

            graphics.fill(22, rowY, 24, rowY + rowHeight - 1, stateColor);

            int textX = 29;
            int textWidth = 91;
            int nameLines = rowHeight >= 17 ? 2 : 1;

            drawWrapped(
                    graphics,
                    names[stage],
                    textX,
                    rowY + Math.max(0, (rowHeight - this.font.lineHeight * nameLines) / 2),
                    textWidth,
                    nameLines,
                    8,
                    active ? ScreenQuarryVein.UiTheme.text() : ScreenQuarryVein.UiTheme.muted());

            int stateX = panelRight - 4 - this.font.width(state);

            graphics.text(
                    this.font,
                    state,
                    stateX,
                    rowY + Math.max(0, (rowHeight - this.font.lineHeight) / 2),
                    legacyTextColor(stateColor),
                    false);
        }

        if (showResults) {
            ResourceView view = viewForOverview();

            int resultTop = y + height - 34;
            int resultBottom = y + height - 2;

            graphics.fill(
                    18, resultTop, panelRight, resultBottom, ScreenQuarryVein.UiTheme.surfaceAlt());

            frame(
                    graphics,
                    18,
                    resultTop,
                    panelRight - 18,
                    resultBottom - resultTop,
                    ScreenQuarryVein.UiTheme.border());

            graphics.fill(18, resultTop, 20, resultBottom, ScreenQuarryVein.UiTheme.blue());

            graphics.text(
                    this.font,
                    String.format(Locale.ROOT, tr("geology.found_summary"), found, uniqueFields),
                    23,
                    y + height - 31,
                    legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                    false);

            String result =
                    view.type == Type.EMPTY
                            ? tr("status.not_detected")
                            : resourceName(view.type, view.meta, view.oldMineral);

            int resultWidth = panelRight - 35 - 4;

            drawWrapped(
                    graphics,
                    fitText(result, resultWidth),
                    35,
                    y + height - 21,
                    resultWidth,
                    1,
                    9,
                    view.type == Type.EMPTY
                            ? ScreenQuarryVein.UiTheme.red()
                            : typeTextColor(view.type));

            if (height >= 100) {
                String caveStatus =
                        !terrainProfileLoaded
                                ? tr("geology.cave.no_data")
                                : isSelectedCaveVisible()
                                        ? tr("geology.cave.found")
                                        : tr("geology.cave.not_found");

                drawTooltipLine(
                        graphics,
                        caveStatus,
                        23,
                        y + height - 11,
                        panelRight - 27,
                        !terrainProfileLoaded
                                ? ScreenQuarryVein.UiTheme.muted()
                                : isSelectedCaveVisible()
                                        ? ScreenQuarryVein.UiTheme.blue()
                                        : ScreenQuarryVein.UiTheme.muted());
            }
        }
    }

    private void updateGeologyMetadata() {
        if (this.minecraft == null || this.minecraft.level == null || this.container.base == null) {
            terrainProfileLoaded = false;
            terrainHasCave = false;
            terrainCaveNearDepth = -1;
            return;
        }
        ClientLevel level = this.minecraft.level;
        BlockPos rigPos = this.container.base.getBlockPos();
        int rigChunkX = rigPos.getX() >> 4;
        int rigChunkZ = rigPos.getZ() >> 4;
        String dimension = level.dimension().identifier().toString();
        long gameTime = level.getGameTime();
        boolean selectedChanged = this.terrainSelectedMapCell != this.selectedMapCell;
        if (this.terrainCenterChunkX == rigChunkX
                && this.terrainCenterChunkZ == rigChunkZ
                && dimension.equals(this.terrainDimension)
                && this.terrainLastBuildTick != Long.MIN_VALUE
                && gameTime - this.terrainLastBuildTick < 20L
                && !selectedChanged) {
            return;
        }

        this.terrainCenterChunkX = rigChunkX;
        this.terrainCenterChunkZ = rigChunkZ;
        this.terrainDimension = dimension;
        this.terrainLastBuildTick = gameTime;
        this.terrainSelectedMapCell = this.selectedMapCell;
        this.terrainHasCave = false;
        this.terrainCaveNearDepth = -1;
        this.terrainProfileLoaded = false;

        ResourceView selectedView = viewForOverview();
        int veinSizeId =
                selectedView.scanned && selectedView.type != Type.EMPTY
                        ? selectedView.sizeId
                        : VeinSize.MEDIUM.getId();
        int configuredDepth =
                switch (VeinSize.byId(veinSizeId)) {
                    case SMALL -> 48;
                    case MEDIUM -> 72;
                    case BIG -> 112;
                };
        this.terrainProfileDepth = configuredDepth;

        int selectedChunkX = selectedMapChunkX();
        int selectedChunkZ = selectedMapChunkZ();
        if (!level.hasChunk(selectedChunkX, selectedChunkZ)) return;

        this.terrainProfileLoaded = true;
        int sampleX = (selectedChunkX << 4) + 8;
        int sampleZ = (selectedChunkZ << 4) + 8;
        int terrainSurfaceAtSelection =
                Mth.clamp(
                        level.getHeight(Heightmap.Types.WORLD_SURFACE, sampleX, sampleZ) - 1,
                        level.getMinY() + 1,
                        level.getMaxY() - 1);
        int availableDepth = terrainSurfaceAtSelection - (level.getMinY() + 1);
        int profileDepth = Math.min(configuredDepth, Math.max(12, availableDepth));
        this.terrainProfileDepth = profileDepth;

        BlockPos caveCenter =
                findCavePocket(
                        level,
                        selectedChunkX,
                        selectedChunkZ,
                        terrainSurfaceAtSelection,
                        profileDepth);
        if (caveCenter != null) {
            this.terrainHasCave = true;
            this.terrainCaveNearDepth = terrainSurfaceAtSelection - caveCenter.getY();
        }
    }

    private static BlockPos findCavePocket(
            ClientLevel level, int chunkX, int chunkZ, int surfaceY, int maxDepth) {
        int minY = Math.max(level.getMinY() + 2, surfaceY - maxDepth);

        for (int depth = 8; surfaceY - depth >= minY; depth += 2) {
            int y = surfaceY - depth;
            for (int localZ = 2; localZ <= 14; localZ += 4) {
                for (int localX = 2; localX <= 14; localX += 4) {
                    BlockPos pos = new BlockPos((chunkX << 4) + localX, y, (chunkZ << 4) + localZ);
                    if (isCaveAir(level, pos)) return pos;
                }
            }
        }
        return null;
    }

    private static boolean isCaveAir(ClientLevel level, BlockPos pos) {

        if (!level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.below()).isAir())
            return false;
        int openNeighbours = 0;
        if (level.getBlockState(pos.north()).isAir()) openNeighbours++;
        if (level.getBlockState(pos.south()).isAir()) openNeighbours++;
        if (level.getBlockState(pos.east()).isAir()) openNeighbours++;
        if (level.getBlockState(pos.west()).isAir()) openNeighbours++;
        return openNeighbours >= 1;
    }

    private void drawJournalBackground(GuiGraphicsExtractor graphics, int x, int y) {
        int bottom = y + contentBottom();
        int panelHeight = bottom - (y + 61);
        graphics.fill(x + 14, y + 61, x + 208, bottom, ScreenQuarryVein.UiTheme.panelAlt());
        frame(graphics, x + 14, y + 61, 194, panelHeight, ScreenQuarryVein.UiTheme.border());
        graphics.fill(
                x + 212,
                y + 61,
                x + this.imageWidth - 14,
                bottom,
                ScreenQuarryVein.UiTheme.panelAlt());
        frame(
                graphics,
                x + 212,
                y + 61,
                this.imageWidth - 226,
                panelHeight,
                ScreenQuarryVein.UiTheme.border());

        List<VeinSurveyEntry> entries = VeinSurveyClientCache.entries();
        int visibleRows = journalVisibleRows();
        for (int row = 0; row < visibleRows; row++) {
            int index = scrollOffset + row;
            int rowY = y + JOURNAL_ROW_Y + row * JOURNAL_ROW_H;
            if (index >= entries.size()) break;
            VeinSurveyEntry entry = entries.get(index);
            boolean selected = entry.getId().equals(selectedEntryId);
            graphics.fill(
                    x + 19,
                    rowY,
                    x + 203,
                    rowY + JOURNAL_ROW_H - 2,
                    selected
                            ? ScreenQuarryVein.UiTheme.buttonSelected()
                            : ScreenQuarryVein.UiTheme.surfaceAlt());
            graphics.fill(
                    x + 19,
                    rowY,
                    x + 21,
                    rowY + JOURNAL_ROW_H - 2,
                    entry.isPinned()
                            ? ScreenQuarryVein.UiTheme.amber()
                            : typeTextColor(entry.getType()));
            if (selected)
                frame(
                        graphics,
                        x + 19,
                        rowY,
                        184,
                        JOURNAL_ROW_H - 2,
                        entry.isPinned()
                                ? ScreenQuarryVein.UiTheme.amber()
                                : ScreenQuarryVein.UiTheme.border());
            ItemStack stack = stackFor(entry.getType(), entry.getMeta(), entry.isOldMineral());
            if (!stack.isEmpty()) graphics.item(stack, x + 23, rowY + 4);
        }

        if (entries.size() > visibleRows) {
            int trackX = x + 201;
            int trackY = y + JOURNAL_ROW_Y;
            int trackHeight = Math.max(1, visibleRows * JOURNAL_ROW_H - 2);
            int thumbHeight = journalScrollbarThumbHeight(trackHeight, entries.size(), visibleRows);
            int travel = Math.max(0, trackHeight - thumbHeight);
            int maxOffset = Math.max(1, entries.size() - visibleRows);
            int thumbY = trackY + (int) Math.round(travel * (scrollOffset / (double) maxOffset));
            graphics.fill(
                    trackX,
                    trackY,
                    trackX + 4,
                    trackY + trackHeight,
                    ScreenQuarryVein.UiTheme.inset());
            graphics.fill(
                    trackX + 1,
                    thumbY,
                    trackX + 3,
                    thumbY + thumbHeight,
                    ScreenQuarryVein.UiTheme.blue());
            graphics.fill(trackX + 1, thumbY, trackX + 3, thumbY + 1, 0xFFE8F7FF);
        }

        VeinSurveyEntry selected = findSelected(entries);
        if (selected != null) {
            drawSpecimenBackground(
                    graphics,
                    x + 222,
                    y + 79,
                    58,
                    contentBottom() - 61 < 140 ? 54 : 78,
                    ResourceView.fromEntry(selected));
        } else {
            drawSpecimenBackground(
                    graphics,
                    x + 222,
                    y + 79,
                    58,
                    contentBottom() - 61 < 140 ? 54 : 78,
                    ResourceView.empty(false, 0, 0));
        }
    }

    private void drawFooterBackground(GuiGraphicsExtractor graphics, int x, int y) {
        int footerY = y + footerPanelY();
        int footerBottom = y + this.imageHeight - 8;

        graphics.fill(
                x + 16,
                footerY + 2,
                x + this.imageWidth - 16,
                footerBottom - 5,
                ScreenQuarryVein.UiTheme.panelAlt());

        graphics.fill(
                x + 16,
                footerY + 2,
                x + this.imageWidth - 16,
                footerY + 3,
                ScreenQuarryVein.UiTheme.border());

        int progress =
                Mth.clamp(
                        Math.max(this.container.base.progress, VeinSurveyClientCache.progress()),
                        0,
                        1200);

        int progressWidth = footerProgressWidth();
        int progressX = x + 22;
        int progressY = footerY + 34;

        drawProgressBar(graphics, progressX, progressY, progressWidth, 9, progress);

        graphics.fill(
                progressX - 2,
                progressY - 2,
                progressX,
                progressY + 11,
                ScreenQuarryVein.UiTheme.borderBright());

        graphics.fill(
                progressX + progressWidth,
                progressY - 2,
                progressX + progressWidth + 2,
                progressY + 11,
                ScreenQuarryVein.UiTheme.borderBright());

        int dividerX = footerDividerX();

        graphics.fill(
                x + dividerX,
                footerY + 10,
                x + dividerX + 1,
                footerBottom - 6,
                ScreenQuarryVein.UiTheme.border());
    }

    private void drawProgressBar(
            GuiGraphicsExtractor graphics, int x, int y, int width, int height, int rawProgress) {
        int progress = Math.max(0, Math.min(1200, rawProgress));
        graphics.fill(x, y, x + width, y + height, ScreenQuarryVein.UiTheme.meterTrack());
        frame(graphics, x, y, width, height, ScreenQuarryVein.UiTheme.border());
        int innerWidth = width - 2;
        int filled = innerWidth * progress / 1200;
        if (filled > 0) {
            int fill =
                    progress == 1200
                            ? ScreenQuarryVein.UiTheme.green()
                            : ScreenQuarryVein.UiTheme.amber();
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, fill);
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + 2, 0x66FFFFFF);
        }
        if (progress < 1200) {
            int pulseX =
                    x + 1 + (int) ((System.currentTimeMillis() / 35L) % Math.max(1, innerWidth));
            if (pulseX < x + width - 1)
                graphics.fill(pulseX, y + 1, pulseX + 2, y + height - 1, 0xCCFFFFFF);
        }
    }

    private void drawAmountBar(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            long current,
            long capacity,
            Type type) {
        graphics.fill(x, y, x + width, y + height, ScreenQuarryVein.UiTheme.meterTrack());
        frame(graphics, x, y, width, height, ScreenQuarryVein.UiTheme.border());
        int value =
                capacity <= 0
                        ? 0
                        : (int) Math.max(0, Math.min(width - 2, (width - 2) * current / capacity));
        if (value > 0) {
            int color = current <= 0 ? ScreenQuarryVein.UiTheme.red() : typeColor(type);
            graphics.fill(x + 1, y + 1, x + 1 + value, y + height - 1, color);
            graphics.fill(x + 1, y + 1, x + 1 + value, y + 2, 0x99FFFFFF);
        }
    }

    @Override
    protected void drawForegroundLayer(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.drawForegroundLayer(graphics, mouseX, mouseY);
        int x = 0;
        int y = 0;

        String mechanismName = this.container.base.getBlockState().getBlock().getName().getString();
        mechanismName = cleanResourceName(mechanismName);
        graphics.text(
                this.font,
                fitText(mechanismName, Math.max(40, this.imageWidth - 30)),
                x + 15,
                y + 13,
                legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                false);

        if (page == 0) drawOverviewText(graphics, mouseX, mouseY);
        else drawJournalText(graphics);
        drawFooterText(graphics);
    }

    private void drawJournalText(GuiGraphicsExtractor graphics) {
        List<VeinSurveyEntry> entries = VeinSurveyClientCache.entries();

        graphics.fill(18, 63, 205, 77, ScreenQuarryVein.UiTheme.card());
        graphics.fill(18, 63, 20, 77, ScreenQuarryVein.UiTheme.blue());
        frame(graphics, 18, 63, 187, 14, ScreenQuarryVein.UiTheme.border());
        graphics.text(
                this.font,
                tr("journal.title"),
                25,
                66,
                legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                false);

        String countText =
                journalLoaded
                        ? String.format(Locale.ROOT, tr("journal.count"), entries.size())
                        : "…";
        int countWidth = this.font.width(countText) + 8;
        int countX = 203 - countWidth;
        graphics.fill(countX, 65, 201, 75, ScreenQuarryVein.UiTheme.surface());
        frame(graphics, countX, 65, 201 - countX, 10, ScreenQuarryVein.UiTheme.border());
        String countLabel = fitText(countText, countWidth - 6);
        int countCenterX = countX + (201 - countX) / 2;

        graphics.text(
                this.font,
                countLabel,
                countCenterX - this.font.width(countLabel) / 2,
                66,
                legacyTextColor(ScreenQuarryVein.UiTheme.muted()),
                false);

        if (entries.isEmpty()) {
            if (VeinSurveyCompassOverlayRenderer.hasFollowTarget())
                drawJournalCompassButton(graphics, null);
            if (!journalLoaded) {
                graphics.text(
                        this.font,
                        "…",
                        34,
                        101,
                        legacyTextColor(ScreenQuarryVein.UiTheme.muted()),
                        false);
                return;
            }
            graphics.fill(24, 91, 198, 169, ScreenQuarryVein.UiTheme.card());
            frame(graphics, 24, 91, 174, 78, ScreenQuarryVein.UiTheme.border());
            graphics.fill(24, 91, 27, 169, ScreenQuarryVein.UiTheme.blue());
            graphics.text(
                    this.font,
                    tr("journal.empty.title"),
                    34,
                    101,
                    legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                    false);
            drawWrapped(
                    graphics,
                    tr("journal.empty.description"),
                    34,
                    115,
                    153,
                    4,
                    10,
                    ScreenQuarryVein.UiTheme.muted());
            drawWrapped(
                    graphics,
                    tr("journal.empty.hint"),
                    34,
                    142,
                    153,
                    2,
                    10,
                    ScreenQuarryVein.UiTheme.blue());
            return;
        }

        int visibleRows = journalVisibleRows();
        for (int row = 0; row < visibleRows; row++) {
            int index = scrollOffset + row;
            if (index >= entries.size()) break;

            VeinSurveyEntry entry = entries.get(index);
            int rowY = JOURNAL_ROW_Y + row * JOURNAL_ROW_H;
            String label =
                    entry.getLabel().isBlank()
                            ? resourceName(entry.getType(), entry.getMeta(), entry.isOldMineral())
                            : cleanResourceName(entry.getLabel());

            drawWrapped(
                    graphics,
                    fitText(label, 140),
                    43,
                    rowY + 3,
                    140,
                    1,
                    9,
                    typeTextColor(entry.getType()));

            String coords =
                    String.format(
                            Locale.ROOT,
                            tr("journal.chunk_coordinates"),
                            formatCoordinate(entry.getAnchorChunkX()),
                            formatCoordinate(entry.getAnchorChunkZ()));
            drawTooltipLine(graphics, coords, 43, rowY + 16, 142, ScreenQuarryVein.UiTheme.muted());

            if (entry.isPinned()) {
                graphics.text(
                        this.font,
                        "★",
                        188,
                        rowY + 3,
                        legacyTextColor(ScreenQuarryVein.UiTheme.amber()),
                        false);
            }
        }

        VeinSurveyEntry selected = findSelected(entries);
        if (selected == null) return;

        int x = 286;
        int textWidth = Math.max(72, this.imageWidth - x - 22);
        graphics.text(
                this.font,
                tr("journal.details"),
                x,
                65,
                legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                false);

        String resource =
                resourceName(selected.getType(), selected.getMeta(), selected.isOldMineral());
        drawWrapped(
                graphics,
                fitText(resource, textWidth),
                x,
                80,
                textWidth,
                2,
                10,
                typeTextColor(selected.getType()));

        String kind =
                switch (selected.getType()) {
                    case OIL -> tr("resource.oil");
                    case GAS -> tr("resource.gas");
                    case VEIN -> tr("resource.mineral_vein");
                    case EMPTY -> tr("status.not_detected");
                };
        int chipY = 94;
        graphics.fill(x, chipY, x + textWidth, chipY + 12, ScreenQuarryVein.UiTheme.card());
        frame(graphics, x, chipY, textWidth, 12, ScreenQuarryVein.UiTheme.border());
        graphics.fill(x, chipY, x + 2, chipY + 12, typeColor(selected.getType()));
        drawTooltipLine(
                graphics,
                String.format(Locale.ROOT, tr("journal.type"), kind),
                x + 5,
                chipY + 2,
                textWidth - 9,
                typeTextColor(selected.getType()));

        int half = Math.max(32, textWidth / 2);
        int coordsY = 110;
        graphics.fill(
                x, coordsY - 2, x + textWidth, coordsY + 13, ScreenQuarryVein.UiTheme.surfaceAlt());
        frame(graphics, x, coordsY - 2, textWidth, 15, ScreenQuarryVein.UiTheme.border());
        drawTooltipMetric(
                graphics,
                "X",
                formatCoordinate(selected.getBlockX()),
                x + 4,
                coordsY + 1,
                half - 4,
                ScreenQuarryVein.UiTheme.blue());
        drawTooltipMetric(
                graphics,
                "Z",
                formatCoordinate(selected.getBlockZ()),
                x + half,
                coordsY + 1,
                textWidth - half - 3,
                ScreenQuarryVein.UiTheme.blue());

        String fieldLine =
                String.format(
                        Locale.ROOT,
                        tr("journal.field_line"),
                        selected.getChunkCount(),
                        sizeName(selected.getSizeId()).toLowerCase(Locale.ROOT));
        drawTooltipLine(graphics, fieldLine, x, 128, textWidth, ScreenQuarryVein.UiTheme.muted());

        String unit =
                selected.getType() == Type.OIL || selected.getType() == Type.GAS
                        ? tr("unit.millibuckets")
                        : tr("unit.blocks");
        String stockLine =
                String.format(
                        Locale.ROOT,
                        tr("journal.stock_line"),
                        formatExact(selected.getRemaining()),
                        formatExact(selected.getCapacity()),
                        unit);
        drawWrapped(
                graphics,
                stockLine,
                x,
                140,
                textWidth,
                2,
                10,
                selected.getRemaining() <= 0
                        ? ScreenQuarryVein.UiTheme.red()
                        : typeTextColor(selected.getType()));

        String rateLine =
                selected.getExtractionRate() >= 0
                        ? String.format(
                                Locale.ROOT,
                                tr("journal.extraction_rate"),
                                selected.getExtractionRate())
                        : tr("journal.solid_mineral");
        drawTooltipLine(graphics, rateLine, x, 162, textWidth, ScreenQuarryVein.UiTheme.muted());

        if (selected.isPinned()) {
            graphics.fill(x, 176, x + textWidth, 188, ScreenQuarryVein.UiTheme.amberSurface());
            frame(graphics, x, 176, textWidth, 12, ScreenQuarryVein.UiTheme.amber());
            drawTooltipLine(
                    graphics,
                    tr("journal.pinned"),
                    x + 4,
                    178,
                    textWidth - 8,
                    ScreenQuarryVein.UiTheme.amber());
        }

        drawJournalCompassButton(graphics, selected);
    }

    private void drawJournalCompassButton(GuiGraphicsExtractor graphics, VeinSurveyEntry entry) {
        int x = journalCompassButtonX();
        int y = journalCompassButtonY();
        int width = journalCompassButtonWidth();
        boolean following =
                entry == null
                        ? VeinSurveyCompassOverlayRenderer.hasFollowTarget()
                        : VeinSurveyCompassOverlayRenderer.isFollowing(entry);
        int fill =
                following
                        ? ScreenQuarryVein.UiTheme.greenSurface()
                        : ScreenQuarryVein.UiTheme.panelAlt();
        int edge = following ? ScreenQuarryVein.UiTheme.green() : ScreenQuarryVein.UiTheme.border();
        graphics.fill(x, y, x + width, y + 17, fill);
        frame(graphics, x, y, width, 17, edge);
        String label =
                width < 40
                        ? "◎"
                        : width < 60
                                ? (following ? tr("compass.on") : "◎")
                                : (following ? tr("compass.stop") : tr("compass.find"));
        String visibleLabel = fitText(label, Math.max(1, width - 4));

        graphics.text(
                this.font,
                visibleLabel,
                x + (width - this.font.width(visibleLabel)) / 2,
                y + 4,
                legacyTextColor(
                        following
                                ? ScreenQuarryVein.UiTheme.green()
                                : ScreenQuarryVein.UiTheme.text()),
                false);
    }

    private BiomeChanceInfo getBiomeChanceInfo(
            ClientLevel level, int chunkX, int chunkZ, int sampleY) {
        int minX = chunkX << 4;
        int minZ = chunkZ << 4;
        int y = Mth.clamp(sampleY, level.getMinY(), level.getMaxY());
        var biome = level.getBiome(new BlockPos(minX + 8, y, minZ + 8));
        String biomeName =
                biome.unwrapKey()
                        .map(
                                key ->
                                        Component.translatable(
                                                        "biome."
                                                                + key.identifier().getNamespace()
                                                                + "."
                                                                + key.identifier()
                                                                        .getPath()
                                                                        .replace('/', '.'))
                                                .getString())
                        .orElseGet(biome::toString);

        VeinFieldMask.Profile profile = VeinFieldMask.Profile.fromBiome(biome);
        int hillBonus = profile.isHill() ? ModConfig.COMMON.hillChanceBonus.get() : 0;
        int mineral = Mth.clamp(ModConfig.COMMON.baseChance.get() + hillBonus, 0, 100);
        int coldPenalty = profile.isCold() ? ModConfig.COMMON.taigaSnowyChancePenalty.get() : 0;
        int oilBranch = Mth.clamp(ModConfig.COMMON.gasRollChance.get() - coldPenalty, 0, 100);
        int oilBase =
                switch (profile) {
                    case DESERT -> ModConfig.COMMON.desertChance.get();
                    case OCEAN -> ModConfig.COMMON.oceanChance.get();
                    case DEEP_OCEAN -> ModConfig.COMMON.deepOceanChance.get();
                    case RIVER -> ModConfig.COMMON.riverChance.get();
                    case SAVANNA -> ModConfig.COMMON.savannaChance.get();
                    default -> ModConfig.COMMON.defaultChance.get();
                };
        int oilChance = Mth.clamp(oilBase, 0, 100);
        int gasPct = Math.round((100 - mineral) * (100 - oilBranch) / 100.0F);
        int oilPct = Math.round((100 - mineral) * oilBranch * oilChance / 10000.0F);
        int emptyPct = Math.max(0, 100 - mineral - gasPct - oilPct);
        return new BiomeChanceInfo(biomeName, profile, mineral, oilPct, gasPct, emptyPct);
    }

    private static String profileTitle(VeinFieldMask.Profile profile) {
        return switch (profile) {
            case NORMAL -> tr("biome_profile.normal");
            case DESERT -> tr("biome_profile.desert");
            case COLD -> tr("biome_profile.cold");
            case OCEAN -> tr("biome_profile.ocean");
            case DEEP_OCEAN -> tr("biome_profile.deep_ocean");
            case RIVER -> tr("biome_profile.river");
            case SAVANNA -> tr("biome_profile.savanna");
            case HILL -> tr("biome_profile.hills");
            case COLD_HILL -> tr("biome_profile.cold_hills");
        };
    }

    private String fitText(String text, int maxWidth) {
        if (text == null || maxWidth <= 0) return "";
        if (this.font.width(text) <= maxWidth) return text;
        String shortened = text;
        while (!shortened.isEmpty() && this.font.width(shortened + "…") > maxWidth) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened.isEmpty() ? "…" : shortened + "…";
    }

    private void drawOverviewText(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<PacketVeinSurveySync.ScanCell> cells = VeinSurveyClientCache.cells();
        int scanned = 0;
        int found = 0;
        java.util.Set<String> unique = new java.util.HashSet<>();
        for (PacketVeinSurveySync.ScanCell cell : cells) {
            if (!cell.scanned()) continue;
            scanned++;
            if (Type.getID(cell.typeId()) != Type.EMPTY && cell.capacity() > 0) {
                found++;
                unique.add(
                        cell.fieldId().isBlank()
                                ? cell.fieldKey() + ":" + cell.chunkX() + ":" + cell.chunkZ()
                                : cell.fieldId());
            }
        }
        graphics.text(
                this.font,
                tr("map.title"),
                17,
                65,
                legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                false);
        String scannedText = scanned + "/25";
        graphics.text(
                this.font,
                scannedText,
                130 - this.font.width(scannedText),
                65,
                legacyTextColor(
                        scanned == 25
                                ? ScreenQuarryVein.UiTheme.green()
                                : ScreenQuarryVein.UiTheme.amber()),
                false);

        ResourceView selectedView = viewForOverview();
        graphics.text(
                this.font,
                tr("map.specimen"),
                worldPanelX() + 8,
                65,
                legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                false);
        boolean scanDone =
                this.container.base.isAreaScanCompleted() || VeinSurveyClientCache.scanCompleted();
        String status =
                !scanDone
                        ? (this.container.base.isSurveyWorking()
                                ? tr("status.drilling")
                                : tr("status.waiting"))
                        : selectedView.type == Type.EMPTY
                                ? tr("status.not_detected")
                                : tr("status.found");
        int statusX = Math.max(worldPanelX() + 8, this.imageWidth - 20 - this.font.width(status));
        graphics.text(
                this.font,
                status,
                statusX,
                65,
                legacyTextColor(
                        scanDone
                                ? (selectedView.type == Type.EMPTY
                                        ? ScreenQuarryVein.UiTheme.red()
                                        : ScreenQuarryVein.UiTheme.green())
                                : ScreenQuarryVein.UiTheme.amber()),
                false);

        drawGeologyText(graphics, found, unique.size());

        drawMapHoverTooltip(graphics, mouseX, mouseY);
    }

    private void drawMapHoverTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int hovered = mapIndexAt(mouseX, mouseY);
        if (hovered < 0 || hovered >= 25) return;

        drawMapCellHoverHighlight(graphics, hovered);

        List<PacketVeinSurveySync.ScanCell> cells = VeinSurveyClientCache.cells();
        PacketVeinSurveySync.ScanCell cell = hovered < cells.size() ? cells.get(hovered) : null;
        int rigChunkX = this.container.base.getBlockPos().getX() >> 4;
        int rigChunkZ = this.container.base.getBlockPos().getZ() >> 4;
        int chunkX = cell != null ? cell.chunkX() : rigChunkX + hovered % 5 - 2;
        int chunkZ = cell != null ? cell.chunkZ() : rigChunkZ + hovered / 5 - 2;
        int minX = chunkX << 4;
        int maxX = minX + 15;
        int minZ = chunkZ << 4;
        int maxZ = minZ + 15;

        ClientLevel level = this.minecraft == null ? null : this.minecraft.level;
        boolean loaded = level != null && level.hasChunk(chunkX, chunkZ);
        int mechanismY = this.container.base.getBlockPos().getY();
        int surfaceY =
                loaded
                        ? level.getHeight(Heightmap.Types.WORLD_SURFACE, minX + 8, minZ + 8) - 1
                        : Integer.MIN_VALUE;
        Type foundType = cell != null && cell.scanned() ? Type.getID(cell.typeId()) : Type.EMPTY;
        boolean scanned = cell != null && cell.scanned();
        boolean found = scanned && foundType != Type.EMPTY;
        int accent =
                !scanned
                        ? ScreenQuarryVein.UiTheme.amber()
                        : found ? typeTextColor(foundType) : ScreenQuarryVein.UiTheme.muted();

        String state =
                !scanned
                        ? tr("map.not_scanned")
                        : found
                                ? String.format(
                                        Locale.ROOT,
                                        tr("map.deposit_found"),
                                        sizeName(cell.sizeId()))
                                : tr("map.area_empty");
        String resource =
                found
                        ? resourceName(foundType, cell.meta(), cell.oldMineral())
                        : scanned ? tr("status.not_detected_lower") : tr("map.data_not_received");
        String quantityLine;
        if (!scanned) {
            quantityLine = tr("map.stock_unknown");
        } else if (!found) {
            quantityLine = tr("map.stock_empty");
        } else {
            String unit =
                    foundType == Type.OIL || foundType == Type.GAS
                            ? tr("unit.millibuckets")
                            : tr("unit.blocks");
            quantityLine =
                    String.format(
                            Locale.ROOT,
                            tr("map.chunk_stock_line"),
                            formatExact(cell.current()),
                            formatExact(cell.capacity()),
                            unit);
        }

        BiomeChanceInfo biomeInfo =
                loaded ? getCachedMapTooltipBiomeInfo(level, chunkX, chunkZ, surfaceY) : null;

        int boxW = Math.min(250, Math.max(190, this.imageWidth - 12));
        int boxH = 157;
        int bx = mouseX + 10;
        if (bx + boxW > this.imageWidth - 4) bx = mouseX - boxW - 10;
        bx = Mth.clamp(bx, 5, Math.max(5, this.imageWidth - boxW - 5));

        int by = mouseY + 10;
        if (by + boxH > this.imageHeight - 4) by = mouseY - boxH - 8;
        by = Mth.clamp(by, 4, Math.max(4, this.imageHeight - boxH - 4));

        org.joml.Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        graphics.nextStratum();

        graphics.fill(bx, by, bx + boxW, by + boxH, ScreenQuarryVein.UiTheme.cardBorder());
        graphics.fill(
                bx + 1, by + 1, bx + boxW - 1, by + boxH - 1, ScreenQuarryVein.UiTheme.surface());
        graphics.fill(
                bx + 1, by + 1, bx + boxW - 1, by + 18, ScreenQuarryVein.UiTheme.surfaceAlt());
        graphics.fill(bx, by, bx + boxW, by + 2, accent);
        graphics.fill(bx + 1, by + 3, bx + 2, by + boxH - 1, accent);
        frame(graphics, bx, by, boxW, boxH, ScreenQuarryVein.UiTheme.outer());

        int textX = bx + 8;
        int textWidth = boxW - 16;
        String badge =
                !scanned ? tr("status.waiting") : found ? tr("status.found") : tr("status.empty");
        int badgeWidth = this.font.width(badge) + 8;
        int badgeX = bx + boxW - badgeWidth - 6;
        graphics.fill(
                badgeX, by + 5, badgeX + badgeWidth, by + 15, ScreenQuarryVein.UiTheme.card());
        frame(graphics, badgeX, by + 5, badgeWidth, 10, accent);
        graphics.text(this.font, badge, badgeX + 4, by + 6, legacyTextColor(accent), false);
        graphics.text(
                this.font,
                fitText(
                        String.format(Locale.ROOT, tr("map.area_number"), hovered + 1),
                        Math.max(20, badgeX - textX - 5)),
                textX,
                by + 6,
                legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                false);

        graphics.fill(bx + 6, by + 20, bx + boxW - 6, by + 43, ScreenQuarryVein.UiTheme.card());
        frame(graphics, bx + 6, by + 20, boxW - 12, 23, ScreenQuarryVein.UiTheme.borderSoft());
        graphics.fill(bx + 6, by + 20, bx + 8, by + 43, accent);
        drawTooltipLine(
                graphics,
                tr("map.chunk_coordinates"),
                textX + 3,
                by + 22,
                textWidth - 6,
                ScreenQuarryVein.UiTheme.muted());
        int halfWidth = Math.max(35, (textWidth - 8) / 2);
        drawTooltipMetric(
                graphics,
                "X",
                formatCoordinate(chunkX),
                textX + 3,
                by + 32,
                halfWidth,
                ScreenQuarryVein.UiTheme.blue());
        drawTooltipMetric(
                graphics,
                "Z",
                formatCoordinate(chunkZ),
                textX + 3 + halfWidth,
                by + 32,
                textWidth - halfWidth - 6,
                ScreenQuarryVein.UiTheme.blue());

        drawTooltipLine(
                graphics,
                tr("map.block_bounds"),
                textX,
                by + 45,
                textWidth,
                ScreenQuarryVein.UiTheme.muted());
        drawTooltipMetric(
                graphics,
                "X",
                formatCoordinateRange(minX, maxX),
                textX,
                by + 55,
                halfWidth,
                ScreenQuarryVein.UiTheme.blue());
        drawTooltipMetric(
                graphics,
                "Z",
                formatCoordinateRange(minZ, maxZ),
                textX + halfWidth,
                by + 55,
                textWidth - halfWidth,
                ScreenQuarryVein.UiTheme.blue());
        String heightLine =
                loaded
                        ? String.format(
                                Locale.ROOT,
                                tr("map.heights"),
                                formatCoordinate(surfaceY),
                                formatCoordinate(mechanismY))
                        : String.format(
                                Locale.ROOT,
                                tr("map.mechanism_height_only"),
                                formatCoordinate(mechanismY));
        drawTooltipLine(
                graphics, heightLine, textX, by + 65, textWidth, ScreenQuarryVein.UiTheme.muted());

        graphics.fill(
                bx + 6, by + 76, bx + boxW - 6, by + 77, ScreenQuarryVein.UiTheme.borderSoft());
        if (biomeInfo != null) {
            drawTooltipLine(
                    graphics,
                    String.format(Locale.ROOT, tr("map.biome"), biomeInfo.name()),
                    textX,
                    by + 80,
                    textWidth,
                    ScreenQuarryVein.UiTheme.text());
            drawTooltipLine(
                    graphics,
                    String.format(
                            Locale.ROOT, tr("map.profile"), profileTitle(biomeInfo.profile())),
                    textX,
                    by + 90,
                    textWidth,
                    ScreenQuarryVein.UiTheme.blue());
            if (biomeInfo.profile().hasDenseFields()) {
                String spacing = "3–7 " + tr("footer.chunks").toLowerCase(Locale.ROOT);
                VeinFieldMask.Profile denseProfile = biomeInfo.profile();
                if (denseProfile == VeinFieldMask.Profile.DESERT) {
                    drawTooltipMetric(
                            graphics,
                            tr("resource.oil"),
                            spacing,
                            textX,
                            by + 101,
                            textWidth,
                            typeTextColor(Type.OIL));
                } else {
                    if (denseProfile.isHill()) {
                        drawTooltipMetric(
                                graphics,
                                tr("biome.minerals"),
                                spacing,
                                textX,
                                by + 101,
                                textWidth,
                                typeTextColor(Type.VEIN));
                    }
                    if (denseProfile.isCold()) {
                        drawTooltipMetric(
                                graphics,
                                tr("resource.gas"),
                                spacing,
                                textX,
                                by + (denseProfile.isHill() ? 111 : 101),
                                textWidth,
                                typeTextColor(Type.GAS));
                    }
                }
            } else {
                int metricHalf = Math.max(30, textWidth / 2);
                drawTooltipMetric(
                        graphics,
                        tr("biome.minerals"),
                        biomeInfo.mineralPct() + "%",
                        textX,
                        by + 101,
                        metricHalf,
                        typeTextColor(Type.VEIN));
                drawTooltipMetric(
                        graphics,
                        tr("resource.oil"),
                        biomeInfo.oilPct() + "%",
                        textX + metricHalf,
                        by + 101,
                        textWidth - metricHalf,
                        typeTextColor(Type.OIL));
                drawTooltipMetric(
                        graphics,
                        tr("resource.gas"),
                        biomeInfo.gasPct() + "%",
                        textX,
                        by + 111,
                        metricHalf,
                        typeTextColor(Type.GAS));
                drawTooltipMetric(
                        graphics,
                        tr("biome.empty"),
                        biomeInfo.emptyPct() + "%",
                        textX + metricHalf,
                        by + 111,
                        textWidth - metricHalf,
                        ScreenQuarryVein.UiTheme.muted());
            }
        } else {
            drawTooltipLine(
                    graphics,
                    tr("map.biome_unavailable"),
                    textX,
                    by + 81,
                    textWidth,
                    ScreenQuarryVein.UiTheme.muted());
            drawTooltipLine(
                    graphics,
                    tr("map.generation_chances_unavailable"),
                    textX,
                    by + 92,
                    textWidth,
                    ScreenQuarryVein.UiTheme.muted());
            drawTooltipLine(
                    graphics,
                    loaded ? tr("map.biome_profile_unknown") : tr("map.chunk_not_loaded"),
                    textX,
                    by + 103,
                    textWidth,
                    ScreenQuarryVein.UiTheme.amber());
        }

        graphics.fill(
                bx + 6, by + 122, bx + boxW - 6, by + 123, ScreenQuarryVein.UiTheme.borderSoft());
        drawTooltipLine(
                graphics,
                String.format(Locale.ROOT, tr("map.state"), state),
                textX,
                by + 126,
                textWidth,
                accent);
        drawTooltipLine(
                graphics,
                String.format(Locale.ROOT, tr("map.resource"), resource),
                textX,
                by + 136,
                textWidth,
                found ? typeTextColor(foundType) : ScreenQuarryVein.UiTheme.muted());
        drawTooltipLine(
                graphics,
                quantityLine,
                textX,
                by + 146,
                textWidth,
                found ? typeTextColor(foundType) : ScreenQuarryVein.UiTheme.muted());

        pose.popMatrix();
    }

    private void drawMapCellHoverHighlight(GuiGraphicsExtractor graphics, int index) {
        if (index < 0 || index >= 25) return;
        int cellSize = mapCellSize();
        int pitch = cellSize + MAP_GAP;
        int bx = mapX() + (index % 5) * pitch;
        int by = mapY() + (index / 5) * pitch;
        graphics.fill(bx + 1, by + 1, bx + cellSize - 1, by + cellSize - 1, 0x1645C4E8);
        int ringColor = index == selectedMapCell ? 0xFFB8F1FF : 0xFF45C4E8;
        if (cellSize >= 9) {
            frame(graphics, bx + 1, by + 1, cellSize - 2, cellSize - 2, ringColor);
        }
    }

    private void drawTooltipLine(
            GuiGraphicsExtractor graphics, String text, int x, int y, int maxWidth, int color) {
        if (text == null || text.isBlank() || maxWidth <= 0) return;
        graphics.text(this.font, fitText(text, maxWidth), x, y, legacyTextColor(color), false);
    }

    private void drawTooltipMetric(
            GuiGraphicsExtractor graphics,
            String label,
            String value,
            int x,
            int y,
            int width,
            int valueColor) {
        if (width <= 0) return;
        String labelText = label + ":";
        drawTooltipLine(graphics, labelText, x, y, width, ScreenQuarryVein.UiTheme.muted());
        int valueX = x + this.font.width(labelText) + 3;
        int available = Math.max(0, width - (valueX - x));
        drawTooltipLine(graphics, value, valueX, y, available, valueColor);
    }

    private BiomeChanceInfo getCachedMapTooltipBiomeInfo(
            ClientLevel level, int chunkX, int chunkZ, int sampleY) {
        if (level == null) return null;
        if (this.mapTooltipBiomeLevel != level
                || this.mapTooltipBiomeChunkX != chunkX
                || this.mapTooltipBiomeChunkZ != chunkZ
                || this.mapTooltipBiomeSampleY != sampleY
                || this.mapTooltipBiomeCache == null) {
            this.mapTooltipBiomeLevel = level;
            this.mapTooltipBiomeChunkX = chunkX;
            this.mapTooltipBiomeChunkZ = chunkZ;
            this.mapTooltipBiomeSampleY = sampleY;
            this.mapTooltipBiomeCache = getBiomeChanceInfo(level, chunkX, chunkZ, sampleY);
        }
        return this.mapTooltipBiomeCache;
    }

    private void drawFooterText(GuiGraphicsExtractor graphics) {
        int footerY = footerPanelY();

        int progress =
                Mth.clamp(
                        Math.max(this.container.base.progress, VeinSurveyClientCache.progress()),
                        0,
                        1200);

        int percent = progress * 100 / 1200;

        boolean completed =
                this.container.base.isAreaScanCompleted() || VeinSurveyClientCache.scanCompleted();

        boolean compact = this.imageWidth < 400;
        int dividerX = footerDividerX();

        graphics.text(
                this.font,
                tr("footer.drilling_progress"),
                20,
                footerY + 7,
                legacyTextColor(ScreenQuarryVein.UiTheme.muted()),
                false);

        drawExtrudedText(
                graphics,
                percent + "%",
                20,
                footerY + 43,
                completed ? ScreenQuarryVein.UiTheme.green() : ScreenQuarryVein.UiTheme.amber());

        String drillState =
                completed
                        ? tr("footer.probing_complete")
                        : this.container.base.isSurveyWorking()
                                ? tr("footer.drilling") + dots()
                                : tr("footer.waiting_for_energy");

        int stateWidth;

        if (compact) {
            stateWidth = Math.max(55, Math.min(180, dividerX - 65));
        } else {
            stateWidth = Math.max(70, Math.min(this.imageWidth - 270, dividerX - 65));
        }

        drawWrapped(
                graphics,
                fitText(drillState, stateWidth),
                59,
                footerY + 45,
                stateWidth,
                1,
                10,
                completed
                        ? ScreenQuarryVein.UiTheme.green()
                        : this.container.base.isSurveyWorking()
                                ? ScreenQuarryVein.UiTheme.amber()
                                : ScreenQuarryVein.UiTheme.muted());

        List<PacketVeinSurveySync.ScanCell> cells = VeinSurveyClientCache.cells();

        long resourceCount =
                cells.stream()
                        .filter(cell -> cell.scanned() && !cell.fieldId().isBlank())
                        .map(PacketVeinSurveySync.ScanCell::fieldId)
                        .distinct()
                        .count();
        long scannedCount = cells.stream().filter(PacketVeinSurveySync.ScanCell::scanned).count();
        ResourceView selected = viewForOverview();
        String unit =
                selected.type == Type.VEIN ? tr("unit.blocks_short") : tr("unit.millibuckets");
        boolean hasReserve =
                selected.scanned && selected.type != Type.EMPTY && selected.capacity > 0;
        String reserve = hasReserve ? formatCompactAmount(selected.current) + " " + unit : "—";

        if (compact) {
            int statsX = this.imageWidth - 102;
            int statsWidth = Math.max(35, this.imageWidth - statsX - 18);

            drawWrapped(
                    graphics,
                    String.format(Locale.ROOT, tr("footer.scanned_chunks"), scannedCount),
                    statsX,
                    footerY + 7,
                    statsWidth,
                    1,
                    9,
                    ScreenQuarryVein.UiTheme.text());

            drawWrapped(
                    graphics,
                    String.format(Locale.ROOT, tr("footer.fields_count"), resourceCount),
                    statsX,
                    footerY + 20,
                    statsWidth,
                    1,
                    9,
                    ScreenQuarryVein.UiTheme.muted());

            drawWrapped(
                    graphics,
                    String.format(Locale.ROOT, tr("footer.selected_field_reserve_short"), reserve),
                    statsX,
                    footerY + 33,
                    statsWidth,
                    1,
                    9,
                    ScreenQuarryVein.UiTheme.amber());
        } else {
            int statsX = this.imageWidth - 178;

            graphics.text(
                    this.font,
                    tr("footer.chunks"),
                    statsX,
                    footerY + 8,
                    legacyTextColor(ScreenQuarryVein.UiTheme.muted()),
                    false);

            graphics.text(
                    this.font,
                    String.format(Locale.ROOT, "%02d / 25", scannedCount),
                    statsX,
                    footerY + 21,
                    legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                    false);

            graphics.text(
                    this.font,
                    tr("footer.fields"),
                    statsX + 62,
                    footerY + 8,
                    legacyTextColor(ScreenQuarryVein.UiTheme.muted()),
                    false);

            graphics.text(
                    this.font,
                    Long.toString(resourceCount),
                    statsX + 62,
                    footerY + 21,
                    legacyTextColor(ScreenQuarryVein.UiTheme.text()),
                    false);

            graphics.text(
                    this.font,
                    tr("footer.selected_field_reserve"),
                    statsX,
                    footerY + 37,
                    legacyTextColor(ScreenQuarryVein.UiTheme.muted()),
                    false);

            drawWrapped(
                    graphics,
                    fitText(reserve, Math.max(35, this.imageWidth - statsX - 20)),
                    statsX,
                    footerY + 50,
                    Math.max(35, this.imageWidth - statsX - 20),
                    1,
                    10,
                    ScreenQuarryVein.UiTheme.amber());
        }
    }

    private ResourceView viewForOverview() {
        List<PacketVeinSurveySync.ScanCell> cells = VeinSurveyClientCache.cells();
        int selectedChunkX = selectedMapChunkX();
        int selectedChunkZ = selectedMapChunkZ();
        PacketVeinSurveySync.ScanCell selectedCell =
                selectedMapCell >= 0 && selectedMapCell < cells.size()
                        ? cells.get(selectedMapCell)
                        : null;
        boolean scanComplete =
                VeinSurveyClientCache.scanCompleted() || this.container.base.isAreaScanCompleted();
        if (selectedCell != null && selectedCell.scanned()) {
            return ResourceView.fromCell(selectedCell);
        }

        if (!scanComplete) {
            if (this.container.base.isSurveyWorking()
                    || this.container.base.progress > 0
                    || VeinSurveyClientCache.progress() > 0) {
                return ResourceView.scanning(selectedChunkX, selectedChunkZ);
            }
            return ResourceView.empty(false, selectedChunkX, selectedChunkZ);
        }

        return ResourceView.empty(false, selectedChunkX, selectedChunkZ);
    }

    private int selectedMapChunkX() {
        List<PacketVeinSurveySync.ScanCell> cells = VeinSurveyClientCache.cells();
        if (selectedMapCell >= 0 && selectedMapCell < cells.size())
            return cells.get(selectedMapCell).chunkX();
        return (this.container.base.getBlockPos().getX() >> 4) + (selectedMapCell % 5 - 2);
    }

    private int selectedMapChunkZ() {
        List<PacketVeinSurveySync.ScanCell> cells = VeinSurveyClientCache.cells();
        if (selectedMapCell >= 0 && selectedMapCell < cells.size())
            return cells.get(selectedMapCell).chunkZ();
        return (this.container.base.getBlockPos().getZ() >> 4) + (selectedMapCell / 5 - 2);
    }

    private ItemStack stackFor(Type type, int meta, boolean oldMineral) {
        if (type == null) return ItemStack.EMPTY;
        return switch (type) {
            case OIL -> new ItemStack(IUItem.oilblock.getItem());
            case GAS -> new ItemStack(IUItem.gasBlock.getItem());
            case VEIN ->
                    new ItemStack(
                            oldMineral
                                    ? IUItem.heavyore.getItem(Math.max(0, meta))
                                    : IUItem.mineral.getItem(Math.max(0, meta)));
            case EMPTY -> ItemStack.EMPTY;
        };
    }

    private String resourceName(Type type, int meta, boolean oldMineral) {
        if (type == null) return tr("resource.no_data");
        return switch (type) {
            case OIL -> Localization.oilName(meta);
            case GAS ->
                    Localization.translate(
                            FluidName.fluidgas
                                    .getInstance()
                                    .get()
                                    .getFluidType()
                                    .getDescriptionId());
            case VEIN ->
                    Localization.translate(
                            new ItemStack(
                                            oldMineral
                                                    ? IUItem.heavyore.getItem(Math.max(0, meta))
                                                    : IUItem.mineral.getItem(Math.max(0, meta)),
                                            1)
                                    .getItem()
                                    .getDescriptionId());
            case EMPTY -> tr("resource.not_found");
        };
    }

    private static String cleanResourceName(String value) {
        if (value == null) return "";

        return value.replace("[", "").replace("]", "").replaceAll("\\s{2,}", " ").trim();
    }

    private BlockState resourceBlockState(Type type, int meta, boolean oldMineral) {
        if (type == null) return null;
        return switch (type) {
            case OIL -> IUItem.oilblock.getBlock(0).defaultBlockState();
            case GAS -> IUItem.gasBlock.getBlock(0).defaultBlockState();
            case VEIN ->
                    oldMineral
                            ? IUItem.heavyore.getStateFromMeta(Math.max(0, meta))
                            : IUItem.mineral.getStateFromMeta(Math.max(0, meta));
            case EMPTY -> null;
        };
    }

    private BlockPos currentResourceBlockPos(ResourceView view) {
        if (this.minecraft != null && this.minecraft.level != null) {
            int x = (view.chunkX << 4) + 8;
            int z = (view.chunkZ << 4) + 8;
            int y = this.minecraft.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            return new BlockPos(x, Math.max(this.minecraft.level.getMinY(), y), z);
        }
        return this.container.base.getBlockPos();
    }

    private VeinSurveyEntry findSelected(List<VeinSurveyEntry> entries) {
        for (VeinSurveyEntry entry : entries) {
            if (entry.getId().equals(selectedEntryId)) return entry;
        }
        return entries.isEmpty() ? null : entries.getFirst();
    }

    private boolean isSelectedCaveVisible() {
        if (!terrainHasCave || terrainCaveNearDepth < 0) return false;
        if (this.container.base.isAreaScanCompleted() || VeinSurveyClientCache.scanCompleted())
            return true;
        int progress =
                Mth.clamp(
                        Math.max(this.container.base.progress, VeinSurveyClientCache.progress()),
                        0,
                        1200);
        int revealedDepth = (int) (terrainProfileDepth * (progress / 1200.0F));
        return (this.container.base.isSurveyWorking() || progress > 0)
                && revealedDepth >= terrainCaveNearDepth;
    }

    private int mapIndexAt(double localX, double localY) {
        int relX = (int) localX - mapX();
        int relY = (int) localY - mapY();
        int cellSize = mapCellSize();
        int pitch = cellSize + MAP_GAP;
        if (relX < 0 || relY < 0) return -1;
        int col = relX / pitch;
        int row = relY / pitch;
        if (col >= 5 || row >= 5 || relX % pitch >= cellSize || relY % pitch >= cellSize) return -1;
        return row * 5 + col;
    }

    private boolean isJournalCompassButtonAt(double localX, double localY) {
        int x = journalCompassButtonX();
        int y = journalCompassButtonY();
        return localX >= x
                && localX < x + journalCompassButtonWidth()
                && localY >= y
                && localY < y + 17;
    }

    private int journalCompassButtonWidth() {
        if (this.imageWidth < 420) return 24;
        if (this.imageWidth < 460) return 42;
        return 66;
    }

    private int journalCompassButtonX() {
        return this.imageWidth - journalCompassButtonWidth() - 20;
    }

    private int journalCompassButtonY() {
        return 63;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean doubleClick) {
        double mouseX = mouseEvent.x();
        double mouseY = mouseEvent.y();
        int button = mouseEvent.button();
        double localX = mouseX - this.guiLeft;
        double localY = mouseY - this.guiTop;
        if (button == 0 && page == 1 && isJournalCompassButtonAt(localX, localY)) {
            VeinSurveyEntry selected = findSelected(VeinSurveyClientCache.entries());
            if (selected != null || VeinSurveyCompassOverlayRenderer.hasFollowTarget()) {
                boolean nowFollowing = VeinSurveyCompassOverlayRenderer.toggleFollow(selected);
                if (this.minecraft != null && this.minecraft.player != null) {
                    this.minecraft.player.sendOverlayMessage(
                            Component.literal(
                                    nowFollowing
                                            ? tr("notification.compass.started")
                                            : tr("notification.compass.stopped")));
                }
            }
            return true;
        }
        if (button == 0) {
            if (page == 1
                    && localX >= 200
                    && localX <= 207
                    && localY >= JOURNAL_ROW_Y
                    && localY < JOURNAL_ROW_Y + journalVisibleRows() * JOURNAL_ROW_H
                    && journalMaxOffset() > 0) {
                draggingJournalScrollbar = true;
                scrollJournalTo(localY);
                return true;
            }
            if (page == 0) {
                int mapIndex = mapIndexAt(localX, localY);
                if (mapIndex >= 0) {
                    selectedMapCell = mapIndex;
                    terrainLastBuildTick = Long.MIN_VALUE;
                    terrainSelectedMapCell = Integer.MIN_VALUE;
                    updateGeologyMetadata();
                    return true;
                }
            } else if (localX >= 19
                    && localX <= 203
                    && localY >= JOURNAL_ROW_Y
                    && localY < JOURNAL_ROW_Y + journalVisibleRows() * JOURNAL_ROW_H) {
                int row = ((int) localY - JOURNAL_ROW_Y) / JOURNAL_ROW_H;
                int index = scrollOffset + row;
                List<VeinSurveyEntry> entries = VeinSurveyClientCache.entries();
                if (index >= 0 && index < entries.size()) {
                    selectedEntryId = entries.get(index).getId();
                    refreshTabButtons();
                    return true;
                }
            }
        }

        boolean inTabRail =
                localX >= 10 && localX <= this.imageWidth - 10 && localY >= 29 && localY <= 53;
        if (inTabRail) {
            return super.mouseClicked(mouseEvent, doubleClick);
        }
        boolean inConsole =
                localX >= 0
                        && localX <= this.imageWidth
                        && localY >= 0
                        && localY <= this.imageHeight;
        if (inConsole) {
            return true;
        }
        return super.mouseClicked(mouseEvent, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent mouseEvent, double dragX, double dragY) {
        double mouseY = mouseEvent.y();
        int button = mouseEvent.button();
        if (draggingJournalScrollbar && page == 1 && button == 0) {
            scrollJournalTo(mouseY - this.guiTop);
            return true;
        }
        return super.mouseDragged(mouseEvent, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseEvent) {
        int button = mouseEvent.button();
        if (button == 0 && draggingJournalScrollbar) {
            draggingJournalScrollbar = false;
            return true;
        }
        return super.mouseReleased(mouseEvent);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double localX = mouseX - this.guiLeft;
        double localY = mouseY - this.guiTop;
        boolean insideJournalList =
                localX >= 14 && localX <= 208 && localY >= 61 && localY < contentBottom();
        if (page == 1 && insideJournalList && scrollY != 0.0D) {
            int maxOffset = journalMaxOffset();
            if (scrollY < 0) scrollOffset = Math.min(maxOffset, scrollOffset + 1);
            else scrollOffset = Math.max(0, scrollOffset - 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void drawWrapped(
            GuiGraphicsExtractor graphics,
            String text,
            int x,
            int y,
            int maxWidth,
            int maxLines,
            int lineStep,
            int color) {
        if (text == null || text.isBlank() || maxWidth <= 0 || maxLines <= 0) return;
        List<FormattedCharSequence> lines = this.font.split(Component.literal(text), maxWidth);
        if (lines.isEmpty()) return;
        int count = Math.min(lines.size(), maxLines);
        for (int i = 0; i < count; i++) {
            graphics.text(
                    this.font, lines.get(i), x, y + i * lineStep, legacyTextColor(color), false);
        }
    }

    private static void drawExtrudedText(
            GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        graphics.text(Minecraft.getInstance().font, text, x, y, legacyTextColor(color), false);
    }

    private static int typeColor(Type type) {
        return switch (type) {
            case OIL -> 0xFFFFA15A;
            case GAS -> 0xFF79DDF5;
            case VEIN -> 0xFF79DDA5;
            case EMPTY -> ScreenQuarryVein.UiTheme.muted();
        };
    }

    private static int amountColor(Type type) {
        return switch (type) {
            case OIL -> 0xFFFFCF91;
            case GAS -> 0xFFB9F2FF;
            case VEIN -> 0xFFC1F9D6;
            case EMPTY -> ScreenQuarryVein.UiTheme.muted();
        };
    }

    private static String sizeName(int size) {
        return switch (VeinSize.byId(size)) {
            case SMALL -> tr("size.small");
            case MEDIUM -> tr("size.medium");
            case BIG -> tr("size.large");
        };
    }

    private static String formatAmount(long amount) {
        if (amount >= 1_000_000L)
            return String.format(Locale.ROOT, tr("number.millions"), amount / 1_000_000.0D);
        if (amount >= 1_000L)
            return String.format(Locale.ROOT, tr("number.thousands"), amount / 1_000.0D);
        return Long.toString(Math.max(0L, amount));
    }

    private static String formatCompactAmount(long amount) {
        long value = Math.max(0L, amount);
        if (value >= 1_000_000L) return String.format(Locale.ROOT, "%.1fm", value / 1_000_000.0D);
        if (value >= 10_000L) return (value / 1_000L) + "k";
        if (value >= 1_000L) return String.format(Locale.ROOT, "%.1fk", value / 1_000.0D);
        return Long.toString(value);
    }

    private static String formatCoordinate(int value) {
        return value < 0 ? "−" + (-(long) value) : Integer.toString(value);
    }

    private static String formatCoordinateRange(int min, int max) {
        return formatCoordinate(min) + " … " + formatCoordinate(max);
    }

    private static int typeTextColor(Type type) {
        return switch (type) {
            case OIL -> 0xFF9A4F12;
            case GAS -> 0xFF176B83;
            case VEIN -> 0xFF216A45;
            case EMPTY -> ScreenQuarryVein.UiTheme.muted();
        };
    }

    private static String formatExact(long amount) {
        return String.format(Locale.ROOT, "%,d", Math.max(0L, amount)).replace(',', ' ');
    }

    private static String dots() {
        return ".".repeat((int) ((System.currentTimeMillis() / 300L) % 4L));
    }

    private static void frame(
            GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        if (width <= 0 || height <= 0) return;
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    @Override
    public Identifier getTexture() {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/gui/guiquarryvein.png");
    }

    private final class ThemedButton extends AbstractWidget {
        private final int kind;
        private final Runnable action;
        private boolean selected;

        private ThemedButton(
                int x, int y, int width, int height, Component title, int kind, Runnable action) {
            super(x, y, width, height, title);
            this.kind = kind;
            this.action = action;
        }

        private void setSelected(boolean selected) {
            this.selected = selected;
        }

        @Override
        protected void extractWidgetRenderState(
                @NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            boolean hovered = this.isHoveredOrFocused();
            int accent =
                    switch (kind) {
                        case 0 -> ScreenQuarryVein.UiTheme.green();
                        case 1, 5 -> ScreenQuarryVein.UiTheme.blue();
                        case 2, 6 -> ScreenQuarryVein.UiTheme.amber();
                        case 3 -> 0xFF76529C;
                        default -> ScreenQuarryVein.UiTheme.borderBright();
                    };
            int fill =
                    selected
                            ? ScreenQuarryVein.UiTheme.buttonSelected()
                            : hovered
                                    ? ScreenQuarryVein.UiTheme.buttonHover()
                                    : ScreenQuarryVein.UiTheme.surfaceAlt();
            int edge =
                    selected
                            ? accent
                            : hovered
                                    ? ScreenQuarryVein.UiTheme.borderBright()
                                    : ScreenQuarryVein.UiTheme.border();
            graphics.fill(
                    getX(), getY() + 1, getX() + getWidth(), getY() + getHeight() + 1, 0x88000000);
            graphics.fill(
                    getX(),
                    getY(),
                    getX() + getWidth(),
                    getY() + getHeight(),
                    ScreenQuarryVein.UiTheme.panelDark());
            graphics.fill(
                    getX() + 1,
                    getY() + 1,
                    getX() + getWidth() - 1,
                    getY() + getHeight() - 1,
                    fill);
            frame(graphics, getX(), getY(), getWidth(), getHeight(), edge);
            graphics.fill(
                    getX() + 2,
                    getY() + 2,
                    getX() + getWidth() - 2,
                    getY() + 3,
                    selected ? 0xAAFFFFFF : 0x44FFFFFF);
            if (selected) {
                graphics.fill(
                        getX() + 4,
                        getY() + getHeight() - 3,
                        getX() + getWidth() - 4,
                        getY() + getHeight() - 2,
                        accent);
                graphics.fill(getX() + 2, getY() + 4, getX() + 3, getY() + getHeight() - 4, accent);
            }
            int textColor =
                    !active
                            ? ScreenQuarryVein.UiTheme.muted()
                            : selected
                                    ? ScreenQuarryVein.UiTheme.text()
                                    : ScreenQuarryVein.UiTheme.muted();
            Component title = getMessage();
            if (ScreenQuarryVein.this.font.width(title) > getWidth() - 8) {
                title =
                        Component.literal(
                                ScreenQuarryVein.this.font.plainSubstrByWidth(
                                        title.getString(), Math.max(1, getWidth() - 12)));
            }
            String visibleTitle = title.getString();

            graphics.text(
                    ScreenQuarryVein.this.font,
                    visibleTitle,
                    getX() + (getWidth() - ScreenQuarryVein.this.font.width(visibleTitle)) / 2,
                    getY() + (getHeight() - ScreenQuarryVein.this.font.lineHeight) / 2,
                    legacyTextColor(textColor),
                    false);
            if (hovered) {
                graphics.fill(
                        getX() + 3,
                        getY() + getHeight() - 1,
                        getX() + getWidth() - 3,
                        getY() + getHeight(),
                        accent);
            }
        }

        @Override
        public void onClick(MouseButtonEvent mouseEvent, boolean doubleClick) {
            if (active) action.run();
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput narration) {
            this.defaultButtonNarrationText(narration);
        }
    }

    private record DrillSample(BlockPos pos, BlockState state) {}

    private record BiomeChanceInfo(
            String name,
            VeinFieldMask.Profile profile,
            int mineralPct,
            int oilPct,
            int gasPct,
            int emptyPct) {}

    private record ResourceView(
            Type type,
            int meta,
            boolean oldMineral,
            long current,
            long capacity,
            int sizeId,
            boolean scanned,
            boolean scanning,
            int chunkX,
            int chunkZ,
            int extractionRate) {
        private static ResourceView scanning(int chunkX, int chunkZ) {
            return new ResourceView(Type.EMPTY, 0, false, 0, 0, 0, false, true, chunkX, chunkZ, -1);
        }

        private static ResourceView empty(boolean scanned, int chunkX, int chunkZ) {
            return new ResourceView(
                    Type.EMPTY, 0, false, 0, 0, 0, scanned, false, chunkX, chunkZ, -1);
        }

        private static ResourceView fromCell(PacketVeinSurveySync.ScanCell cell) {
            return new ResourceView(
                    Type.getID(cell.typeId()),
                    cell.meta(),
                    cell.oldMineral(),
                    cell.fieldCurrent(),
                    cell.fieldCapacity(),
                    cell.fieldSizeId(),
                    cell.scanned(),
                    false,
                    cell.chunkX(),
                    cell.chunkZ(),
                    cell.fieldRate());
        }

        private static ResourceView fromEntry(VeinSurveyEntry entry) {
            return new ResourceView(
                    entry.getType(),
                    entry.getMeta(),
                    entry.isOldMineral(),
                    entry.getRemaining(),
                    entry.getCapacity(),
                    entry.getSizeId(),
                    true,
                    false,
                    entry.getAnchorChunkX(),
                    entry.getAnchorChunkZ(),
                    entry.getExtractionRate());
        }
    }

    public static final class UiTheme {
        private static volatile boolean dark;

        private UiTheme() {}

        public static boolean isDark() {
            return dark;
        }

        public static void toggle() {
            dark = !dark;
        }

        public static String switchLabel() {
            return dark ? tr("theme.light") : tr("theme.dark");
        }

        public static String switchLabel(int width) {
            if (width < 30) return dark ? tr("theme.light.initial") : tr("theme.dark.initial");
            if (width < 44) return dark ? tr("theme.light.short") : tr("theme.dark.short");
            return switchLabel();
        }

        public static String tooltip() {
            return String.format(
                    Locale.ROOT,
                    tr("theme.tooltip"),
                    dark ? tr("theme.dark.lower") : tr("theme.light.lower"));
        }

        public static int outer() {
            return dark ? 0xFF080D12 : 0xFF5F6D78;
        }

        public static int background() {
            return dark ? 0xFF0C141C : 0xFFD3E1DF;
        }

        public static int backgroundInner() {
            return dark ? 0xFF111923 : 0xFFC9D7D8;
        }

        public static int header() {
            return dark ? 0xFF293B49 : 0xFFDDEAE8;
        }

        public static int panel() {
            return dark ? 0xFF141F29 : 0xFFD3E1DF;
        }

        public static int panelAlt() {
            return dark ? 0xFF1D2B37 : 0xFFDDEAE8;
        }

        public static int panelDark() {
            return dark ? 0xFF0B1219 : 0xFFC3D1D3;
        }

        public static int border() {
            return dark ? 0xFF4C6577 : 0xFF76838D;
        }

        public static int borderBright() {
            return dark ? 0xFF7F9BAF : 0xFFEDF6F6;
        }

        public static int borderSoft() {
            return dark ? 0xFF425665 : 0xFF9EAFB3;
        }

        public static int text() {
            return dark ? 0xFFE8F1F7 : 0xFF25343D;
        }

        public static int muted() {
            return dark ? 0xFF9BAFBE : 0xFF5F6D78;
        }

        public static int amber() {
            return dark ? 0xFFFFBD62 : 0xFFA45C13;
        }

        public static int green() {
            return dark ? 0xFF6BDD9F : 0xFF28764F;
        }

        public static int red() {
            return dark ? 0xFFFF7777 : 0xFFB63843;
        }

        public static int blue() {
            return dark ? 0xFF74D7F4 : 0xFF237C9C;
        }

        public static int screenBackground() {
            return dark ? 0xEA05090E : 0xEAF0F5F4;
        }

        public static int card() {
            return dark ? 0xFF1D2B37 : 0xFFEAF2F0;
        }

        public static int cardBorder() {
            return dark ? 0xFF263744 : 0xFFF6FBFA;
        }

        public static int surface() {
            return dark ? 0xFF141F29 : 0xFFD3E1DF;
        }

        public static int surfaceAlt() {
            return dark ? 0xFF182530 : 0xFFDDEAE8;
        }

        public static int inset() {
            return dark ? 0xFF0B1219 : 0xFFC3D1D3;
        }

        public static int buttonFill() {
            return dark ? 0xFF182530 : 0xFFDDEAE8;
        }

        public static int buttonHover() {
            return dark ? 0xFF2A3B49 : 0xFFD0DFDF;
        }

        public static int buttonSelected() {
            return dark ? 0xFF304755 : 0xFFC1D5D7;
        }

        public static int buttonText() {
            return dark ? 0xFFCBD7E0 : 0xFF25343D;
        }

        public static int meterTrack() {
            return dark ? 0xFF263541 : 0xFFADBCC0;
        }

        public static int greenSurface() {
            return dark ? 0xFF153B2C : 0xFFD1E6D9;
        }

        public static int amberSurface() {
            return dark ? 0xFF49311A : 0xFFFFE9C8;
        }

        public static int diagramBackground() {
            return dark ? 0xFF101923 : 0xFFB8C8CA;
        }

        public static int diagramLayerOne() {
            return dark ? 0xFF6D5339 : 0xFFBFA17F;
        }

        public static int diagramLayerTwo() {
            return dark ? 0xFF586873 : 0xFF8C9DA2;
        }

        public static int diagramLayerThree() {
            return dark ? 0xFF374B5D : 0xFF667D86;
        }

        public static int diagramShaft() {
            return dark ? 0xFFD5E0E7 : 0xFF4E626C;
        }
    }
}
