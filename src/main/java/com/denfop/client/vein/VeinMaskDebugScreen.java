package com.denfop.client.vein;

import com.denfop.Constants;
import com.denfop.api.vein.common.Type;
import com.denfop.api.vein.common.VeinFieldMask;
import com.denfop.api.vein.common.VeinSize;
import com.denfop.api.vein.common.VeinSystem;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public final class VeinMaskDebugScreen extends Screen {
    private static final int MAP_SIZE = VeinFieldMask.SIZE;
    private static final int COLOR_VOID = 0xFF10151B;
    private static final int COLOR_EMPTY = 0xFF343A40;
    private static final ResourceLocation TEXTURE_ID = ResourceLocation.fromNamespaceAndPath(
            Constants.MOD_ID,
            "debug/vein_field_mask"
    );

    private static final VeinFieldMask.Profile[] PROFILES = VeinFieldMask.Profile.values();
    private static final String[] PROFILE_LABELS = {
            "Звич.", "Пустеля", "Холод", "Океан", "Глиб. океан", "Річка", "Савана", "Гори", "Хол. гори"
    };

    private long worldSeed;
    private boolean worldSeedAvailable;
    private VeinFieldMask.Profile selectedProfile;
    private DynamicTexture dynamicTexture;
    private ResourceLocation textureLocation;
    private int mapX;
    private int mapY;
    private int mapSize;

    private int currentMaskX;
    private int currentMaskZ;
    private int selectedMaskX = -1;
    private int selectedMaskZ = -1;

    private int playerBlockX;
    private int playerBlockY;
    private int playerBlockZ;
    private int playerChunkX;
    private int playerChunkZ;
    private String playerBiomeId = "unknown";
    private VeinFieldMask.Profile playerProfile = VeinFieldMask.Profile.NORMAL;
    private boolean playerHasField;
    private int playerFieldId = -1;
    private VeinSize playerFieldSize = VeinSize.SMALL;
    private Type playerExpectedType = Type.EMPTY;

    private int fieldCells;
    private int emptyFieldCells;
    private int oilCells;
    private int gasCells;
    private int mineralCells;
    private int smallCells;
    private int mediumCells;
    private int bigCells;
    private int fieldCount;

    private final Map<Integer, Type> cachedTypes = new HashMap<>();
    private final EnumMap<Type, Integer> typeCellCounts = new EnumMap<>(Type.class);

    public VeinMaskDebugScreen() {
        super(Component.literal("Vein Field Mask Debug"));
    }

    @Override
    protected void init() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            onClose();
            return;
        }

        selectedProfile = VeinFieldMask.Profile.fromBiome(
                minecraft.level.getBiome(minecraft.player.blockPosition())
        );
        updatePlayerDiagnostics();

        int buttonGap = 3;
        int margin = 14;
        int buttonWidth = Math.max(
                48,
                (this.width - margin * 2 - buttonGap * (PROFILES.length - 1)) / PROFILES.length
        );
        int x = margin;
        for (int i = 0; i < PROFILES.length; i++) {
            final VeinFieldMask.Profile profile = PROFILES[i];
            int widthForButton = Math.min(buttonWidth, this.width - x - margin);
            if (widthForButton < 38) {
                break;
            }
            addRenderableWidget(Button.builder(
                            Component.literal(PROFILE_LABELS[i]),
                            button -> selectProfile(profile)
                    )
                    .bounds(x, 34, widthForButton, 20)
                    .build());
            x += widthForButton + buttonGap;
        }

        addRenderableWidget(Button.builder(
                        Component.literal("Біом гравця"),
                        button -> selectPlayerBiome()
                )
                .bounds(margin, 58, 110, 20)
                .build());

        addRenderableWidget(Button.builder(
                        Component.literal("Закрити (Esc)"),
                        button -> onClose()
                )
                .bounds(this.width - 124, this.height - 28, 110, 20)
                .build());

        mapSize = Math.min(MAP_SIZE, Math.max(128, Math.min(this.height - 144, this.width - 360)));
        mapX = margin;
        mapY = 84;
        selectedMaskX = currentMaskX;
        selectedMaskZ = currentMaskZ;
    }

    public void acceptWorldSeed(long seed) {
        this.worldSeed = seed;
        this.worldSeedAvailable = true;
        rebuildTexture();
        updatePlayerDiagnostics();
    }

    private void selectProfile(VeinFieldMask.Profile profile) {
        if (selectedProfile == profile) {
            return;
        }
        selectedProfile = profile;
        rebuildTexture();
    }

    private void selectPlayerBiome() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            updatePlayerDiagnostics();
            selectedProfile = playerProfile;
            rebuildTexture();
        }
    }

    private void updatePlayerDiagnostics() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        BlockPos pos = minecraft.player.blockPosition();
        ChunkPos chunk = new ChunkPos(pos);

        playerBlockX = pos.getX();
        playerBlockY = pos.getY();
        playerBlockZ = pos.getZ();
        playerChunkX = chunk.x;
        playerChunkZ = chunk.z;

        currentMaskX = Math.floorMod(playerChunkX, MAP_SIZE);
        currentMaskZ = Math.floorMod(playerChunkZ, MAP_SIZE);

        var biome = minecraft.level.getBiome(pos);
        playerBiomeId = biome.unwrapKey()
                .map(key -> key.location().toString())
                .orElse("unknown");
        playerProfile = VeinFieldMask.Profile.fromBiome(biome);

        playerHasField = false;
        playerFieldId = -1;
        playerFieldSize = VeinSize.SMALL;
        playerExpectedType = Type.EMPTY;

        if (!worldSeedAvailable) {
            return;
        }

        VeinFieldMask.Cell cell = VeinFieldMask.getCell(worldSeed, playerProfile, chunk);
        if (!cell.isField()) {
            return;
        }

        playerHasField = true;
        playerFieldId = cell.localFieldId();
        playerFieldSize = cell.size();
        playerExpectedType = VeinSystem.getDebugFieldType(
                worldSeed,
                playerProfile,
                playerFieldId
        );
    }

    private void rebuildTexture() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!worldSeedAvailable || minecraft.level == null || selectedProfile == null) {
            return;
        }

        cachedTypes.clear();
        typeCellCounts.clear();
        fieldCells = 0;
        emptyFieldCells = 0;
        oilCells = 0;
        gasCells = 0;
        mineralCells = 0;
        smallCells = 0;
        mediumCells = 0;
        bigCells = 0;
        Set<Integer> fieldIds = new HashSet<>();

        NativeImage image = new NativeImage(NativeImage.Format.RGBA, MAP_SIZE, MAP_SIZE, false);

        for (int z = 0; z < MAP_SIZE; z++) {
            for (int x = 0; x < MAP_SIZE; x++) {
                VeinFieldMask.Cell cell = VeinFieldMask.getCell(
                        worldSeed,
                        selectedProfile,
                        new ChunkPos(x, z)
                );
                int color;

                if (!cell.isField()) {
                    color = COLOR_VOID;
                } else {
                    int fieldId = cell.localFieldId();
                    fieldIds.add(fieldId);
                    fieldCells++;

                    VeinSize size = cell.size();
                    if (size == VeinSize.SMALL) {
                        smallCells++;
                    } else if (size == VeinSize.MEDIUM) {
                        mediumCells++;
                    } else {
                        bigCells++;
                    }

                    Type type = cachedTypes.computeIfAbsent(
                            fieldId,
                            id -> VeinSystem.getDebugFieldType(worldSeed, selectedProfile, id)
                    );
                    typeCellCounts.merge(type, 1, Integer::sum);

                    switch (type) {
                        case OIL -> {
                            oilCells++;
                            color = oilColor(size);
                        }
                        case GAS -> {
                            gasCells++;
                            color = gasColor(size);
                        }
                        case VEIN -> {
                            mineralCells++;
                            color = mineralColor(size);
                        }
                        case EMPTY -> {
                            emptyFieldCells++;
                            color = COLOR_EMPTY;
                        }
                        default -> color = COLOR_VOID;
                    }
                }

                image.setPixelRGBA(x, z, toNativeImageColor(color));
            }
        }

        fieldCount = fieldIds.size();
        if (textureLocation != null) {
            minecraft.getTextureManager().release(textureLocation);
        }
        textureLocation = TEXTURE_ID;
        dynamicTexture = new DynamicTexture(image);
        minecraft.getTextureManager().register(textureLocation, dynamicTexture);
    }

    private static int toNativeImageColor(int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        int red = (argb >>> 16) & 0xFF;
        int green = (argb >>> 8) & 0xFF;
        int blue = argb & 0xFF;
        return (alpha << 24) | (blue << 16) | (green << 8) | red;
    }

    private static int oilColor(VeinSize size) {
        return switch (size) {
            case SMALL -> 0xFFFFD166;
            case MEDIUM -> 0xFFF4A261;
            case BIG -> 0xFFC65D21;
        };
    }

    private static int gasColor(VeinSize size) {
        return switch (size) {
            case SMALL -> 0xFF9BF6FF;
            case MEDIUM -> 0xFF39B6D4;
            case BIG -> 0xFF146C94;
        };
    }

    private static int mineralColor(VeinSize size) {
        return switch (size) {
            case SMALL -> 0xFFB7E4C7;
            case MEDIUM -> 0xFF52B788;
            case BIG -> 0xFF1B4332;
        };
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updatePlayerDiagnostics();

        graphics.fill(0, 0, this.width, this.height, 0xF00D1218);
        graphics.drawString(this.font, "VEIN FIELD MASK / DEBUG", 14, 12, 0xFFF2F5F8, false);
        graphics.drawString(
                this.font,
                worldSeedAvailable ? "Seed: " + worldSeed : "Seed: очікування відповіді сервера...",
                Math.max(260, this.width / 2),
                13,
                0xFFB6C2CF,
                false
        );
        graphics.drawString(
                this.font,
                "256 × 256 чанків · 1 піксель = 1 чанк · маска циклічна",
                14,
                23,
                0xFF8996A5,
                false
        );

        if (textureLocation != null && worldSeedAvailable) {
            graphics.fill(mapX - 2, mapY - 2, mapX + mapSize + 2, mapY + mapSize + 2, 0xFF8A97A5);
            graphics.blit(
                    textureLocation,
                    mapX,
                    mapY,
                    mapSize,
                    mapSize,
                    0.0F,
                    0.0F,
                    MAP_SIZE,
                    MAP_SIZE,
                    MAP_SIZE,
                    MAP_SIZE
            );
            renderCurrentChunkMarker(graphics);
        } else {
            graphics.drawCenteredString(
                    this.font,
                    "Очікується seed світу від сервера…",
                    mapX + mapSize / 2,
                    mapY + mapSize / 2,
                    0xFFE1E8EF
            );
        }

        int panelX = mapX + mapSize + 18;
        int panelWidth = Math.max(210, this.width - panelX - 16);
        renderProfileDetails(graphics, panelX, mapY, panelWidth);
        renderLegend(graphics, panelX, mapY + 150, panelWidth);
        renderCellDetails(graphics, panelX, mapY + 338, panelWidth, mouseX, mouseY);

        graphics.drawString(
                this.font,
                "ЛКМ по масці: вибрати чанк · Наведи курсор: швидкий перегляд · F8: відкрити/перемкнути",
                14,
                this.height - 42,
                0xFFAAB5C1,
                false
        );
        graphics.drawString(
                this.font,
                "Розмір поля — до 5×5 чанків; профіль у світі визначається біомом кожного чанка.",
                14,
                this.height - 31,
                0xFF7F8B98,
                false
        );

        Iterator<Renderable> iterator = this.renderables.iterator();
        while (iterator.hasNext()) {
            Renderable renderable = iterator.next();
            renderable.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private void renderCurrentChunkMarker(GuiGraphics graphics) {
        int markerX = mapX + (int)((currentMaskX + 0.5D) * mapSize / MAP_SIZE);
        int markerY = mapY + (int)((currentMaskZ + 0.5D) * mapSize / MAP_SIZE);

        graphics.fill(markerX - 5, markerY - 5, markerX + 6, markerY + 6, 0xFF10151B);
        graphics.fill(markerX - 4, markerY - 1, markerX + 5, markerY + 2, 0xFFFF3D81);
        graphics.fill(markerX - 1, markerY - 4, markerX + 2, markerY + 5, 0xFFFF3D81);
        graphics.fill(markerX - 1, markerY - 1, markerX + 2, markerY + 2, 0xFFFFFFFF);
        graphics.drawString(this.font, "P", markerX + 5, markerY - 10, 0xFFFFFFFF, true);
    }

    private void renderProfileDetails(GuiGraphics graphics, int x, int y, int panelWidth) {
        graphics.drawString(this.font, "Профіль карти: " + profileTitle(selectedProfile), x, y, 0xFFFFFFFF,
                false);
        graphics.drawString(this.font, profileDescription(selectedProfile), x, y + 12, 0xFFB5C1CD, false);
        graphics.drawString(
                this.font,
                "Кластери: " + fieldCount + " · основних центрів: " + selectedProfile.getDenseCenterCount()
                        + " · базових: " + selectedProfile.getCenterCount(),
                x,
                y + 29,
                0xFFE1E8EF,
                false
        );
        String gasBalanceLabel = selectedProfile.isCold()
                ? "як нафта в пустелі"
                : signedPercentage(selectedProfile.getGasChanceAdjustment());
        graphics.drawString(
                this.font,
                selectedProfile.hasDenseFields()
                        ? "Розкид центрів: 3–7 чанків · поля до 3×3; базові до 5×5"
                        : "До 5×5 чанків · мінерали: +" + selectedProfile.getMineralChanceBonus()
                        + " п.п. · нафта: " + signedPercentage(selectedProfile.getOilChanceBonus())
                        + " · газ: " + gasBalanceLabel,
                x,
                y + 41,
                0xFF8FE3A0,
                false
        );
        graphics.drawString(this.font, "Чанків з полем: " + fieldCells + " / " + (MAP_SIZE * MAP_SIZE), x,
                y + 53, 0xFFE1E8EF, false);
        graphics.drawString(this.font, "Нафта: " + oilCells + "   Газ: " + gasCells + "   Мінерали: " + mineralCells,
                x, y + 65, 0xFFE1E8EF, false);
        graphics.drawString(this.font, "Порожні поля: " + emptyFieldCells, x, y + 77, 0xFFE1E8EF, false);
        graphics.drawString(this.font, "Мала: " + smallCells + "   Середня: " + mediumCells + "   Велика: "
                + bigCells, x, y + 89, 0xFFE1E8EF, false);

        graphics.drawString(
                this.font,
                "Гравець: X=" + playerBlockX + " Y=" + playerBlockY + " Z=" + playerBlockZ,
                x,
                y + 101,
                0xFFFFFFFF,
                false
        );
        graphics.drawString(
                this.font,
                "Чанк: X=" + playerChunkX + " Z=" + playerChunkZ
                        + " | Маска: X=" + currentMaskX + " Z=" + currentMaskZ,
                x,
                y + 113,
                0xFFFFFFFF,
                false
        );
        graphics.drawString(
                this.font,
                "Біом: " + playerBiomeId + " | Профіль: " + profileTitle(playerProfile),
                x,
                y + 125,
                0xFFB6C2CF,
                false
        );

        String expectedResource;
        if (!worldSeedAvailable) {
            expectedResource = "очікування seed світу";
        } else if (!playerHasField) {
            expectedResource = "немає кластера в масці для цього біома";
        } else {
            expectedResource = typeTitle(playerExpectedType)
                    + " | Field ID: " + playerFieldId
                    + " | Розмір: " + sizeTitle(playerFieldSize);
        }

        if (selectedProfile != playerProfile) {
            expectedResource += " | Вибрано інший профіль карти";
        }
        graphics.drawString(
                this.font,
                "Очікуваний ресурс: " + expectedResource,
                x,
                y + 137,
                selectedProfile == playerProfile ? 0xFF8FE3A0 : 0xFFFFC857,
                false
        );
    }

    private void renderLegend(GuiGraphics graphics, int x, int y, int panelWidth) {
        graphics.drawString(this.font, "ЛЕГЕНДА КОЛЬОРІВ", x, y, 0xFFFFFFFF, false);
        int leftX = x;
        int rightX = x + Math.max(150, panelWidth / 2);
        int row = y + 15;
        drawLegendItem(graphics, leftX, row, COLOR_VOID, "Немає осередку", "Поза кластером");
        drawLegendItem(graphics, rightX, row, COLOR_EMPTY, "Порожнє поле", "Кластер без ресурсу");
        drawLegendItem(graphics, leftX, row + 28, oilColor(VeinSize.SMALL), "Нафта · мала", "до 5 мБ/тік");
        drawLegendItem(graphics, rightX, row + 28, oilColor(VeinSize.MEDIUM), "Нафта · середня", "до 10 мБ/тік");
        drawLegendItem(graphics, leftX, row + 56, oilColor(VeinSize.BIG), "Нафта · велика", "до 20 мБ/тік");
        drawLegendItem(graphics, rightX, row + 56, gasColor(VeinSize.SMALL), "Газ · мала", "до 5 мБ/тік");
        drawLegendItem(graphics, leftX, row + 84, gasColor(VeinSize.MEDIUM), "Газ · середня", "до 10 мБ/тік");
        drawLegendItem(graphics, rightX, row + 84, gasColor(VeinSize.BIG), "Газ · велика", "до 20 мБ/тік");
        drawLegendItem(graphics, leftX, row + 112, mineralColor(VeinSize.SMALL), "Мінерал · мала", "25 000 запасу");
        drawLegendItem(graphics, rightX, row + 112, mineralColor(VeinSize.MEDIUM), "Мінерал · середня", "50 000 запасу");
        drawLegendItem(graphics, leftX, row + 140, mineralColor(VeinSize.BIG), "Мінерал · велика", "100 000 запасу");
    }

    private void drawLegendItem(
            GuiGraphics graphics,
            int x,
            int y,
            int color,
            String title,
            String description
    ) {
        graphics.fill(x, y + 1, x + 10, y + 11, color);
        graphics.drawString(this.font, title, x + 15, y, 0xFFE6EDF4, false);
        graphics.drawString(this.font, description, x + 15, y + 11, 0xFF8F9CAA, false);
    }

    private void renderCellDetails(
            GuiGraphics graphics,
            int x,
            int y,
            int panelWidth,
            int mouseX,
            int mouseY
    ) {
        graphics.drawString(this.font, "ДЕТАЛІ ОСЕРЕДКУ", x, y, 0xFFFFFFFF, false);

        int cellX = selectedMaskX;
        int cellZ = selectedMaskZ;
        if (mouseX >= mapX && mouseX < mapX + mapSize
                && mouseY >= mapY && mouseY < mapY + mapSize) {
            cellX = clamp((int)((mouseX - mapX) * MAP_SIZE / (double) mapSize), 0, MAP_SIZE - 1);
            cellZ = clamp((int)((mouseY - mapY) * MAP_SIZE / (double) mapSize), 0, MAP_SIZE - 1);
        }

        if (cellX < 0 || cellZ < 0) {
            graphics.drawString(this.font, "Оберіть піксель на масці.", x, y + 14, 0xFFB5C1CD, false);
            return;
        }
        if (!worldSeedAvailable) {
            graphics.drawString(this.font, "Дані маски ще не отримані від сервера.", x, y + 14, 0xFFB5C1CD,
                    false);
            return;
        }

        VeinFieldMask.Cell cell = VeinFieldMask.getCell(
                worldSeed,
                selectedProfile,
                new ChunkPos(cellX, cellZ)
        );
        Type type = !cell.isField()
                ? Type.EMPTY
                : cachedTypes.computeIfAbsent(
                cell.localFieldId(),
                id -> VeinSystem.getDebugFieldType(worldSeed, selectedProfile, id)
        );

        int detailY = y + 14;
        graphics.drawString(
                this.font,
                "Маска: chunk X=" + cellX + ", Z=" + cellZ,
                x,
                detailY,
                0xFFE1E8EF,
                false
        );
        if (!cell.isField()) {
            graphics.drawString(this.font, "Статус: немає кластера", x, detailY + 12, 0xFF8F9CAA, false);
            graphics.drawString(this.font, "Field ID: —", x, detailY + 24, 0xFF8F9CAA, false);
            return;
        }

        graphics.drawString(this.font, "Ресурс: " + typeTitle(type), x, detailY + 12, colorFor(type, cell.size()),
                false);
        graphics.drawString(this.font, "Розмір: " + sizeTitle(cell.size()), x, detailY + 24, 0xFFE1E8EF, false);
        graphics.drawString(
                this.font,
                "Field ID: " + cell.localFieldId() + " · Key: " + cell.getFieldKey(selectedProfile),
                x,
                detailY + 36,
                0xFFE1E8EF,
                false
        );
        graphics.drawString(
                this.font,
                sizeResourceDescription(type, cell.size()),
                x,
                detailY + 48,
                0xFFB5C1CD,
                false
        );
    }

    private static int colorFor(Type type, VeinSize size) {
        return switch (type) {
            case OIL -> oilColor(size);
            case GAS -> gasColor(size);
            case VEIN -> mineralColor(size);
            case EMPTY -> COLOR_EMPTY;
        };
    }

    private static String sizeResourceDescription(Type type, VeinSize size) {
        if (type == Type.VEIN) {
            return "Мінеральний запас: " + size.getMineralCapacity() + " одиниць";
        }
        if (type == Type.OIL || type == Type.GAS) {
            return "Ліміт цього осередку: " + size.getMaxExtractionPerTick() + " мБ/тік";
        }
        return "Ресурс не згенеровано для цього кластера.";
    }

    private static String typeTitle(Type type) {
        return switch (type) {
            case OIL -> "Нафта";
            case GAS -> "Газ";
            case VEIN -> "Мінеральна жила";
            case EMPTY -> "Порожнє поле";
        };
    }

    private static String sizeTitle(VeinSize size) {
        return switch (size) {
            case SMALL -> "Мала";
            case MEDIUM -> "Середня";
            case BIG -> "Велика";
        };
    }

    private static String profileTitle(VeinFieldMask.Profile profile) {
        return switch (profile) {
            case NORMAL -> "Звичайний біом";
            case DESERT -> "Пустеля";
            case COLD -> "Холодний / сніговий біом";
            case OCEAN -> "Океан";
            case DEEP_OCEAN -> "Глибокий океан";
            case RIVER -> "Річка";
            case SAVANNA -> "Савана";
            case HILL -> "Гірський біом";
            case COLD_HILL -> "Холодні гори";
        };
    }

    private static String profileDescription(VeinFieldMask.Profile profile) {
        return switch (profile) {
            case NORMAL -> "Стандартна щільність; нафта підвищена, газ трохи знижений.";
            case DESERT -> "Основні нафтові родовища через 3–7 чанки.";
            case COLD -> "Основні родовища природного газу через 3–7 чанки.";
            case OCEAN -> "Окремий океанічний профіль.";
            case DEEP_OCEAN -> "Підвищена щільність глибокого океану.";
            case RIVER -> "Знижена щільність родовищ.";
            case SAVANNA -> "Висока щільність і підвищений шанс нафти.";
            case HILL -> "Основні мінеральні родовища через 3–7 чанки.";
            case COLD_HILL -> "Холодні гори: випадковий розкид мінералів і природного газу.";
        };
    }

    private static String signedPercentage(int value) {
        return (value > 0 ? "+" : "") + value + " п.п.";
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0
                && mouseX >= mapX && mouseX < mapX + mapSize
                && mouseY >= mapY && mouseY < mapY + mapSize) {
            selectedMaskX = clamp((int)((mouseX - mapX) * MAP_SIZE / mapSize), 0, MAP_SIZE - 1);
            selectedMaskZ = clamp((int)((mouseY - mapY) * MAP_SIZE / mapSize), 0, MAP_SIZE - 1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Minecraft minecraft = Minecraft.getInstance();
        if (textureLocation != null) {
            minecraft.getTextureManager().release(textureLocation);
            textureLocation = null;
            dynamicTexture = null;
        }
        super.onClose();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
