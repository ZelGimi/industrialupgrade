package com.denfop.items;

import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.blocks.*;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.datacomponent.VeinInfo;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.IUpdatableItemStackEvent;
import com.denfop.utils.KeyboardClient;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import com.denfop.utils.Vector2;
import com.denfop.world.WorldBaseGen;
import com.denfop.world.vein.VeinType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;
import java.awt.*;
import java.util.List;
import java.util.*;

import static com.denfop.utils.ModUtils.inChanceOre;
import static com.denfop.world.vein.AlgorithmVein.shellClusterChuncks;
import static com.denfop.world.vein.VeinType.veinTypeMap;

public class ItemVeinSensor<T extends Enum<T> & ISubEnum> extends ItemMain<T> implements IUpdatableItemStackEvent,
        IItemStackInventory, IProperties {
    public static final Map<String, Integer> ORE_INDEX_MAP = new HashMap<>();


    public static final int PACKED_ORE_VOXEL_KEY = Integer.MIN_VALUE;


    public static boolean isPackedOreVoxelKey(Vector2 key) {
        return key != null && key.getX() == PACKED_ORE_VOXEL_KEY;
    }


    public static int unpackOreVoxelLocalX(Vector2 key) {
        return (key.getZ() >>> 4) & 15;
    }


    public static int unpackOreVoxelLocalZ(Vector2 key) {
        return key.getZ() & 15;
    }


    public static int unpackOreVoxelY(Vector2 key) {
        return (short) (key.getZ() >> 8);
    }

    private static Vector2 packOreVoxelKey(int localX, int worldY, int localZ) {
        if (worldY < Short.MIN_VALUE || worldY > Short.MAX_VALUE) {
            throw new IllegalArgumentException("World Y is outside the packed sensor range: " + worldY);
        }
        int packed = ((worldY & 0xFFFF) << 8) | ((localX & 15) << 4) | (localZ & 15);
        return new Vector2(PACKED_ORE_VOXEL_KEY, packed);
    }

    private static Integer resourceIdFor(BlockState state) {
        if (state == null) return null;


        for (Map.Entry<Integer, BlockState> entry : WorldBaseGen.blockStateMap.entrySet()) {
            if (state.equals(entry.getValue())) return entry.getKey();
        }

        Integer id = WorldBaseGen.idToblockStateMap.get(state.getBlock());
        if (id != null) return id;


        for (Map.Entry<Integer, BlockState> entry : WorldBaseGen.blockStateMap.entrySet()) {
            BlockState registered = entry.getValue();
            if (registered != null && registered.getBlock() == state.getBlock()) return entry.getKey();
        }
        return null;
    }
    public static Map<BlockState, Integer> dataColors = new HashMap<>();

    static {
        ORE_INDEX_MAP.put("magnetite", 0);
        ORE_INDEX_MAP.put("calaverite", 1);
        ORE_INDEX_MAP.put("galena", 2);
        ORE_INDEX_MAP.put("nickelite", 3);
        ORE_INDEX_MAP.put("pyrite", 4);
        ORE_INDEX_MAP.put("quartzite", 5);
        ORE_INDEX_MAP.put("uranite", 6);
        ORE_INDEX_MAP.put("azurite", 7);
        ORE_INDEX_MAP.put("rhodonite", 8);
        ORE_INDEX_MAP.put("alfildit", 9);
        ORE_INDEX_MAP.put("euxenite", 10);
        ORE_INDEX_MAP.put("smithsonite", 11);
        ORE_INDEX_MAP.put("ilmenite", 12);
        ORE_INDEX_MAP.put("todorokite", 13);
        ORE_INDEX_MAP.put("ferroaugite", 14);
        ORE_INDEX_MAP.put("sheelite", 15);
        ORE_INDEX_MAP.put("oil", 16);
        ORE_INDEX_MAP.put("arsenopyrite", 17);
        ORE_INDEX_MAP.put("braggite", 18);
        ORE_INDEX_MAP.put("wolframite", 19);
        ORE_INDEX_MAP.put("germanite", 20);
        ORE_INDEX_MAP.put("coltan", 21);
        ORE_INDEX_MAP.put("crocoite", 22);
        ORE_INDEX_MAP.put("xenotime", 23);
        ORE_INDEX_MAP.put("iridosmine", 24);
        ORE_INDEX_MAP.put("theoprastite", 25);
        ORE_INDEX_MAP.put("tetrahedrite", 26);
        ORE_INDEX_MAP.put("fergusonite", 27);
        ORE_INDEX_MAP.put("celestine", 28);
        ORE_INDEX_MAP.put("zircon", 29);
        ORE_INDEX_MAP.put("crystal", 30);
        ORE_INDEX_MAP.put("gas", 31);
    }

    public ItemVeinSensor(T element) {
        super(new Item.Properties().stacksTo(1), element);
        IUCore.proxy.addProperties(this);
    }


    public static Map<Vector2, DataOres> getDataChunk(ChunkAccess chunk) {
        Map<Vector2, DataOres> map = new HashMap<>(512);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minBuildHeight = chunk.getMinY();
        int chunkMinX = chunk.getPos().x() << 4;
        int chunkMinZ = chunk.getPos().z() << 4;

        for (int localX = 0; localX < 16; localX++) {
            int worldX = chunkMinX + localX;
            for (int localZ = 0; localZ < 16; localZ++) {
                int worldZ = chunkMinZ + localZ;
                Vector2 columnKey = new Vector2(worldX, worldZ);
                int surfaceY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ);
                DataOres fallbackColumnData = null;
                DataOres highestOreColumnData = null;

                for (int y = minBuildHeight; y < surfaceY; y++) {
                    cursor.set(worldX, y, worldZ);
                    BlockState state = chunk.getBlockState(cursor);

                    if (fallbackColumnData == null) {
                        int mapColor = state.getMapColor(chunk.getLevel(), cursor).col | 0xFF000000;
                        fallbackColumnData = new DataOres(state, mapColor);
                    }

                    int oreColor = getOreColor(state);
                    if (oreColor == 0xFFFFFFFF) continue;

                     highestOreColumnData = new DataOres(state, oreColor | 0xFF000000);


                    if (resourceIdFor(state) != null) {
                        map.put(packOreVoxelKey(localX, y, localZ),
                                new DataOres(state, oreColor | 0xFF000000));
                    }
                }

                DataOres columnData = highestOreColumnData != null ? highestOreColumnData : fallbackColumnData;
                if (columnData != null) map.put(columnKey, columnData);
            }
        }
        return map;
    }

    public static Map<BlockState, Integer> dataScreenColors = new HashMap<>();

    public static int getOreColor(BlockState state) {
        Integer cached = dataScreenColors.get(state);
        if (cached != null) {
            return cached;
        }

        int color = computeOreColor(state);
        dataScreenColors.put(state, color);
        return color;
    }
    public static int computeOreColor(BlockState state) {
        if (dataColors.containsKey(state)) {
            return dataColors.get(state);
        }
        if (state.is(BlockTags.IRON_ORES) || hasOreTag(state, "iron")) {
            return ModUtils.convertRGBcolorToInt(156, 156, 156);
        } else if (state.is(BlockTags.GOLD_ORES) || hasOreTag(state, "gold")) {
            return 0xFFFFD700;
        } else if (state.is(BlockTags.DIAMOND_ORES) || hasOreTag(state, "diamond")) {
            return 0xFF00FFFF;
        } else if (state.is(BlockTags.LAPIS_ORES) || hasOreTag(state, "lapis")) {
            return ModUtils.convertRGBcolorToInt(30, 50, 173);
        } else if (state.is(BlockTags.REDSTONE_ORES) || hasOreTag(state, "redstone")) {
            return ModUtils.convertRGBcolorToInt(173, 30, 30);
        } else if (state.is(BlockTags.COPPER_ORES) || hasOreTag(state, "copper")) {
            return ModUtils.convertRGBcolorToInt(255, 144, 0);
        } else if (state.is(BlockTags.COAL_ORES) || hasOreTag(state, "coal")) {
            return ModUtils.convertRGBcolorToInt(4, 4, 4);
        } else if (state.is(BlockTags.EMERALD_ORES) || hasOreTag(state, "emerald")) {
            return ModUtils.convertRGBcolorToInt(0, 232, 0);
        }
        if (hasOreTag(state, "thorium")) {
            return ModUtils.convertRGBcolorToInt(134, 134, 139);
        }
        if (hasOreTag(state, "tin")) {
            return ModUtils.convertRGBcolorToInt(223, 223, 223);
        }
        if (hasOreTag(state, "lead")) {
            return ModUtils.convertRGBcolorToInt(168, 176, 150);
        }
        if (hasOreTag(state, "uranium")) {
            return ModUtils.convertRGBcolorToInt(89, 158, 73);
        }
        if (hasOreTag(state, "americium")) {
            return ModUtils.convertRGBcolorToInt(120, 152, 183);
        }
        if (hasOreTag(state, "neptunium")) {
            return ModUtils.convertRGBcolorToInt(97, 109, 88);
        }
        if (hasOreTag(state, "curium")) {
            return ModUtils.convertRGBcolorToInt(150, 166, 148);
        }
        if (hasOreTag(state, "ruby")) {
            return ModUtils.convertRGBcolorToInt(251, 140, 119);
        }
        if (hasOreTag(state, "sapphire")) {
            return ModUtils.convertRGBcolorToInt(38, 60, 143);
        }
        if (hasOreTag(state, "topaz")) {
            return ModUtils.convertRGBcolorToInt(204, 180, 47);
        }
        if (hasOreTag(state, "quartz")) {
            return ModUtils.convertRGBcolorToInt(223, 223, 223);
        }
        if (hasOreTag(state, "mikhail")) {
            return ModUtils.convertRGBcolorToInt(119, 210, 202);
        }
        if (hasOreTag(state, "aluminium")) {
            return ModUtils.convertRGBcolorToInt(108, 74, 108);
        }
        if (hasOreTag(state, "vanadium")) {
            return ModUtils.convertRGBcolorToInt(142, 240, 216);
        }
        if (hasOreTag(state, "tungsten")) {
            return ModUtils.convertRGBcolorToInt(199, 199, 199);
        }
        if (hasOreTag(state, "cobalt")) {
            return ModUtils.convertRGBcolorToInt(0, 166, 226);
        }
        if (hasOreTag(state, "magnesium")) {
            return ModUtils.convertRGBcolorToInt(170, 145, 160);
        }
        if (hasOreTag(state, "nickel")) {
            return ModUtils.convertRGBcolorToInt(145, 143, 88);
        }
        if (hasOreTag(state, "platinum")) {
            return ModUtils.convertRGBcolorToInt(104, 152, 237);
        }
        if (hasOreTag(state, "titanium")) {
            return ModUtils.convertRGBcolorToInt(71, 71, 71);
        }
        if (hasOreTag(state, "chromium")) {
            return ModUtils.convertRGBcolorToInt(83, 174, 85);
        }
        if (hasOreTag(state, "spinel")) {
            return ModUtils.convertRGBcolorToInt(184, 87, 145);
        }
        if (hasOreTag(state, "silver")) {
            return ModUtils.convertRGBcolorToInt(211, 211, 211);
        }
        if (hasOreTag(state, "zinc")) {
            return ModUtils.convertRGBcolorToInt(186, 186, 186);
        }
        if (hasOreTag(state, "manganese")) {
            return ModUtils.convertRGBcolorToInt(235, 193, 207);
        }
        if (hasOreTag(state, "iridium")) {
            return ModUtils.convertRGBcolorToInt(234, 234, 234);
        }
        if (hasOreTag(state, "germanium")) {
            return ModUtils.convertRGBcolorToInt(138, 85, 34);
        }
        if (hasOreTag(state, "magnetite")) {
            return ModUtils.convertRGBcolorToInt(137, 131, 149);
        }
        if (hasOreTag(state, "calaverite")) {
            return ModUtils.convertRGBcolorToInt(249, 175, 44);
        }
        if (hasOreTag(state, "galena")) {
            return ModUtils.convertRGBcolorToInt(150, 215, 206);
        }
        if (hasOreTag(state, "nickelite")) {
            return ModUtils.convertRGBcolorToInt(211, 202, 110);
        }
        if (hasOreTag(state, "pyrite")) {
            return ModUtils.convertRGBcolorToInt(212, 175, 55);
        }
        if (hasOreTag(state, "quartzite")) {
            return ModUtils.convertRGBcolorToInt(250, 246, 241);
        }
        if (hasOreTag(state, "uranite")) {
            return ModUtils.convertRGBcolorToInt(70, 145, 15);
        }
        if (hasOreTag(state, "azurite")) {
            return ModUtils.convertRGBcolorToInt(230, 107, 0);
        }
        if (hasOreTag(state, "rhodonite")) {
            return ModUtils.convertRGBcolorToInt(139, 0, 0);
        }
        if (hasOreTag(state, "alfildit")) {
            return ModUtils.convertRGBcolorToInt(55, 135, 135);
        }
        if (hasOreTag(state, "euxenite")) {
            return ModUtils.convertRGBcolorToInt(170, 123, 44);
        }
        if (hasOreTag(state, "smithsonite")) {
            return ModUtils.convertRGBcolorToInt(109, 206, 167);
        }
        if (hasOreTag(state, "ilmenite")) {
            return ModUtils.convertRGBcolorToInt(110, 110, 110);
        }
        if (hasOreTag(state, "todorokite")) {
            return ModUtils.convertRGBcolorToInt(198, 147, 64);
        }
        if (hasOreTag(state, "ferroaugite")) {
            return ModUtils.convertRGBcolorToInt(100, 76, 136);
        }
        if (hasOreTag(state, "sheelite")) {
            return ModUtils.convertRGBcolorToInt(135, 84, 64);
        }
        if (hasOreTag(state, "arsenopyrite")) {
            return ModUtils.convertRGBcolorToInt(12, 166, 166);
        }
        if (hasOreTag(state, "braggite")) {
            return ModUtils.convertRGBcolorToInt(55, 117, 104);
        }
        if (hasOreTag(state, "wolframite")) {
            return ModUtils.convertRGBcolorToInt(113, 97, 81);
        }
        if (hasOreTag(state, "germanite")) {
            return ModUtils.convertRGBcolorToInt(99, 51, 4);
        }
        if (hasOreTag(state, "coltan")) {
            return ModUtils.convertRGBcolorToInt(117, 88, 86);
        }
        if (hasOreTag(state, "crocoite")) {
            return ModUtils.convertRGBcolorToInt(118, 28, 17);
        }
        if (hasOreTag(state, "xenotime")) {
            return ModUtils.convertRGBcolorToInt(123, 76, 10);
        }
        if (hasOreTag(state, "iridosmine")) {
            return ModUtils.convertRGBcolorToInt(126, 101, 36);
        }
        if (hasOreTag(state, "theophrastite")) {
            return ModUtils.convertRGBcolorToInt(30, 126, 56);
        }
        if (hasOreTag(state, "tetrahedrite")) {
            return ModUtils.convertRGBcolorToInt(112, 129, 30);
        }
        if (hasOreTag(state, "fergusonite")) {
            return ModUtils.convertRGBcolorToInt(43, 43, 43);
        }
        if (hasOreTag(state, "celestine")) {
            return ModUtils.convertRGBcolorToInt(39, 64, 63);
        }
        if (hasOreTag(state, "zircon")) {
            return ModUtils.convertRGBcolorToInt(110, 25, 24);
        }
        if (hasOreTag(state, "crystal")) {
            return ModUtils.convertRGBcolorToInt(4, 4, 4);
        }
        if (hasOreTag(state, "arsenic")) {
            return ModUtils.convertRGBcolorToInt(191, 212, 65);
        }
        if (hasOreTag(state, "barium")) {
            return ModUtils.convertRGBcolorToInt(253, 242, 80);
        }
        if (hasOreTag(state, "bismuth")) {
            return ModUtils.convertRGBcolorToInt(37, 145, 133);
        }
        if (hasOreTag(state, "gadolinium")) {
            return ModUtils.convertRGBcolorToInt(255, 180, 0);
        }
        if (hasOreTag(state, "gallium")) {
            return ModUtils.convertRGBcolorToInt(252, 187, 89);
        }
        if (hasOreTag(state, "hafnium")) {
            return ModUtils.convertRGBcolorToInt(212, 231, 255);
        }
        if (hasOreTag(state, "yttrium")) {
            return ModUtils.convertRGBcolorToInt(222, 101, 98);
        }
        if (hasOreTag(state, "molybdenum")) {
            return ModUtils.convertRGBcolorToInt(118, 84, 192);
        }
        if (hasOreTag(state, "neodymium")) {
            return ModUtils.convertRGBcolorToInt(125, 122, 160);
        }
        if (hasOreTag(state, "niobium")) {
            return ModUtils.convertRGBcolorToInt(61, 148, 224);
        }
        if (hasOreTag(state, "palladium")) {
            return ModUtils.convertRGBcolorToInt(230, 105, 17);
        }
        if (hasOreTag(state, "polonium")) {
            return ModUtils.convertRGBcolorToInt(84, 194, 246);
        }
        if (hasOreTag(state, "strontium")) {
            return ModUtils.convertRGBcolorToInt(168, 90, 41);
        }
        if (hasOreTag(state, "thallium")) {
            return ModUtils.convertRGBcolorToInt(121, 229, 71);
        }
        if (hasOreTag(state, "zirconium")) {
            return ModUtils.convertRGBcolorToInt(255, 225, 136);
        }
        if (hasOreTag(state, "sulfur")) {
            return ModUtils.convertRGBcolorToInt(4, 4, 4);
        }
        if (hasOreTag(state, "lithium")) {
            return ModUtils.convertRGBcolorToInt(190, 207, 214);
        }
        if (hasOreTag(state, "beryllium")) {
            return ModUtils.convertRGBcolorToInt(194, 194, 194);
        }
        if (hasOreTag(state, "bor")) {
            return ModUtils.convertRGBcolorToInt(62, 69, 71);
        }
        if (hasOreTag(state, "osmium")) {
            return ModUtils.convertRGBcolorToInt(165, 236, 244);
        }
        if (hasOreTag(state, "tantalum")) {
            return ModUtils.convertRGBcolorToInt(141, 174, 83);
        }
        if (hasOreTag(state, "cadmium")) {
            return ModUtils.convertRGBcolorToInt(177, 100, 197);
        }
        if (hasOreTag(state, "saltpeter")) {
            return ModUtils.convertRGBcolorToInt(43, 43, 43);
        }
        if (hasOreTag(state, "calcium")) {
            return ModUtils.convertRGBcolorToInt(212, 212, 212);
        }
        if (hasOreTag(state, "fluorapatite")) {
            return ModUtils.convertRGBcolorToInt(48, 86, 16);
        }
        if (hasOreTag(state, "nepheline")) {
            return ModUtils.convertRGBcolorToInt(134, 95, 11);
        }
        if (hasOreTag(state, "calciumphosphate")) {
            return ModUtils.convertRGBcolorToInt(202, 202, 202);
        }
        if (hasOreTag(state, "sodiumphosphate")) {
            return ModUtils.convertRGBcolorToInt(202, 202, 202);
        }
        if (hasOreTag(state, "potassiumphosphate")) {
            return ModUtils.convertRGBcolorToInt(202, 202, 202);
        }
        return 0xFFFFFFFF;
    }
    private static TagKey<Block> oreTag(String name) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/" + name));
    }

    private static boolean hasOreTag(BlockState state, String name) {
        return state.is(oreTag(name));
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
    }


    public CustomWorldContainer getInventory(Player player, ItemStack stack) {
        final int scanRadius = 13;
        final int scanDiameter = scanRadius * 2 + 1;

        Map<Integer, Map<Vector2, DataOres>> map =
                new HashMap<>(scanDiameter * scanDiameter);

        ChunkPos center = ChunkPos.containing(player.blockPosition());
        ChunkPos min = new ChunkPos(
                center.x() - scanRadius,
                center.z() - scanRadius
        );

        int index = 0;
        int playerY = player.blockPosition().getY();
        for (int offsetX = -scanRadius; offsetX <= scanRadius; offsetX++) {
            for (int offsetZ = -scanRadius; offsetZ <= scanRadius; offsetZ++) {

                ChunkPos chunkPos = new ChunkPos(
                        center.x() + offsetX,
                        center.z() + offsetZ
                );

                BlockPos probe = new BlockPos(
                        chunkPos.x() * 16,
                        playerY,
                        chunkPos.z() * 16
                );

                if (!player.level().hasChunkAt(probe)) {
                    map.put(index++, Collections.emptyMap());
                    continue;
                }

                LevelChunk chunk = player.level().getChunk(
                        chunkPos.x(),
                        chunkPos.z()
                );

                map.put(index++, getDataChunk(chunk));
            }
        }

        return new ItemStackVeinSensor(
                player,
                stack,
                map,
                new Vector2(min.x() * 16, min.z() * 16)
        );
    }


    @Override
    public void updateField(final String name, final CustomPacketBuffer buffer, final ItemStack stack) {

    }

    @Override
    public void updateEvent(final int event, final ItemStack stack) {

        List<Integer> list1 = stack.getOrDefault(DataComponentsInit.LIST_INTEGER, new ArrayList<>());
        list1 = new ArrayList<>(list1);
        if (list1.contains(event)) {
            list1.remove((Object) event);
        } else {
            list1.add(event);
        }
        stack.set(DataComponentsInit.LIST_INTEGER, list1);
    }

    @Override
    public void appendHoverText(
            final ItemStack stack,
            @Nullable final Level worldIn,
            final List<Component> tooltip,
            final TooltipFlag flagIn
    ) {
        super.appendHoverText(stack, worldIn, tooltip, flagIn);

        tooltip.add(Component.translatable("iu.sensor.info"));
        tooltip.add(Component.translatable("iu.scanner_ore.info4"));
        tooltip.add(Component.translatable("iu.scanner_ore.info4"));
        tooltip.add(Component.literal(Localization.translate("iu.vein_sensor.info7") + com.denfop.utils.ModUtils.cleanComponentString(KeyboardClient.changemode.getKey().getDisplayName().getString()) + Localization.translate(
                "iu.changemode_rcm")));
        tooltip.add(Component.translatable("iu.vein_sensor.info8"));
        if (stack.has(DataComponentsInit.VEIN_INFO)) {
            @Nullable VeinInfo info = stack.get(DataComponentsInit.VEIN_INFO);
            String s = info.type();
            if (!s.equals("oil") && !s.equals("gas")) {
                tooltip.add(Component.translatable("iu.vein_info").append(Component.translatable("iu." + s + ".name")));
            } else {
                if (!s.equals("gas")) {
                    tooltip.add(Component.translatable("iu.vein_info").append(Component.translatable("iu.oil_vein")));
                } else {
                    tooltip.add(Component.translatable("iu.vein_info").append(Component.translatable("iu.fluidgas")));
                }
            }

            int x = info.x();
            int z = info.z();
            tooltip.add(Component.translatable("iu.modulewirelles1").append(" x: " + x + " z: " + z));
        }
    }

    @Override
    @Nonnull
    public InteractionResult use(@Nonnull Level world, @Nonnull Player player, @Nonnull InteractionHand hand) {
        ItemStack stack = ModUtils.get(player, hand);
        if (player.isShiftKeyDown()) {
            stack.set(DataComponentsInit.LIST_INTEGER, new ArrayList<>());
            return InteractionResult.SUCCESS.heldItemTransformedTo(player.getItemInHand(hand));
        } else {
            if (!world.isClientSide()) {
                if (IUCore.keyboard.isChangeKeyDown(player)) {
                    final List<Integer> list1 = stack.getOrDefault(DataComponentsInit.LIST_INTEGER, new ArrayList<>());
                    if (!list1.isEmpty()) {
                        int meta = list1.get(0);
                        BlockState state = WorldBaseGen.blockStateMap.get(meta);
                        List<Integer> veinTypes = new LinkedList<>();
                        for (VeinType vein : WorldBaseGen.veinTypes) {
                            if ((vein.getHeavyOre() != null && vein.getHeavyOre().getStateMeta(vein.getMeta()) == state) || inChanceOre(
                                    vein,
                                    state
                            )) {
                                veinTypes.add(vein.getId());
                            }
                        }

                        final int searchRadius = 16;
                        boolean found = false;
                        ChunkPos chunkPos1 = ChunkPos.containing(BlockPos.containing(player.position()));
                        Set<ChunkPos> chunkPosList = new HashSet<>();
                        for (int x = -searchRadius; x <= searchRadius; x++)
                            for (int z = -searchRadius; z <= searchRadius; z++) {
                                chunkPosList.add(new ChunkPos(chunkPos1.x() + x, chunkPos1.z() + z));
                            }
                        for (ChunkPos chunkPos : chunkPosList) {
                            Map<Integer, Tuple<Color, Integer>> tupleMap = shellClusterChuncks.get(chunkPos.x() % 256);
                            if (tupleMap == null)
                                continue;
                            Tuple<Color, Integer> tuple = tupleMap.get(chunkPos.z() % 256);

                            if (tuple != null) {

                                VeinType veinType = veinTypeMap.get(tuple.getB());
                                if (veinType != null && veinTypes.contains(veinType.getId())) {
                                    found = true;
                                    final String s = Localization.translate("deposists.jei1") + (veinType.getHeavyOre() != null ?
                                            com.denfop.utils.ModUtils.cleanComponentString(new ItemStack(veinType.getHeavyOre().getBlock(), 1).getHoverName().getString()) :
                                            com.denfop.utils.ModUtils.cleanComponentString(new ItemStack(veinType.getOres().get(0).getBlock().getBlock(), 1
                                            ).getHoverName().getString()));
                                    IUCore.proxy.messagePlayer(
                                            player,
                                            Component.literal(
                                                    "X: " + (chunkPos.getMinBlockX() + 16) +
                                                            ", Z: " + (chunkPos.getMinBlockZ() + 16) +
                                                            " " + s
                                            ).getString()
                                    );
                                }
                            }
                        }
                        if (!found) {
                            player.sendSystemMessage(Component.translatable("iu.vein_sensor.search_not_found", searchRadius));
                        }
                    }
                    return InteractionResult.SUCCESS.heldItemTransformedTo(player.getItemInHand(hand));
                }
                CustomPacketBuffer growingBuffer = new CustomPacketBuffer(player.registryAccess());

                growingBuffer.writeByte(1);

                growingBuffer.flip();
                player.openMenu(getInventory(player, player.getItemInHand(hand)), buf -> buf.writeBytes(growingBuffer));


                return InteractionResult.SUCCESS.heldItemTransformedTo(player.getItemInHand(hand));

            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public String[] properties() {
        return new String[]{"type"};
    }

    @Override
    public float getItemProperty(ItemStack itemStack, Level level, LivingEntity entity, int p174679, String property) {
        if (itemStack.has(DataComponentsInit.VEIN_INFO)) {
            String type = itemStack.get(DataComponentsInit.VEIN_INFO).type();
            return ORE_INDEX_MAP.get(type);
        }
        return -1;
    }

    public enum Types implements ISubEnum {
        sensor(0),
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
            return "sensor";
        }

        public int getId() {
            return this.ID;
        }
    }
}
