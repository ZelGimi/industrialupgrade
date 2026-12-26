package com.denfop.api.bee;

import com.denfop.api.crop.CropInit;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;

public final class BeeInit {
    public static BeeBase PLAINS_BEE, TROPICAL_BEE, FOREST_BEE, SWAMP_BEE, WINTER_BEE;
    private BeeInit() {}
    public static synchronized void bindBuiltins(Map<Integer, Bee> bees) {
        WINTER_BEE = (BeeBase) bees.get(1);
        FOREST_BEE = (BeeBase) bees.get(2);
        TROPICAL_BEE = (BeeBase) bees.get(3);
        PLAINS_BEE = (BeeBase) bees.get(4);
        SWAMP_BEE = (BeeBase) bees.get(5);
    }
    public static synchronized void initAI() {
        if (BeeAI.beeAI == null)
            BeeAI.init();
        com.denfop.blockentity.bee.BlockEntityApiary.beeAI = BeeAI.beeAI;
    }
    public static synchronized void clear() {
        if (BeeNetwork.instance != null) {
            BeeNetwork.instance.beeMap = new java.util.HashMap<>();
            BeeNetwork.instance.mapWorldApiary.clear();
        }
        bindBuiltins(Map.of());

        BeeRegistryData.clear();
    }

    public static void init() {
        WINTER_BEE = new BeeBase(
                "winter",
                1,
                100,
                500,
                (int)(7500 * 1.25),
                new AABB(-8, -3, -8, 8, 3, 8),
                2,
                5,
                false,
                true,
                CropInit.raspberry,
                new ArrayList<>(),
                2, 0.05
        );
        SWAMP_BEE = new BeeBase(
                "swamp",
                5,
                110,
                395,
                (int)(6250 * 1.25),
                new AABB(-7, -3, -7, 7, 3, 7),
                2,
                8,
                false,
                true,
                CropInit.brown_mushroom,
                new ArrayList<>(), 1, 0.025
        );
        FOREST_BEE = new BeeBase(
                "forest",
                2,
                120,
                450,
                (int)(6875 * 1.25),
                new AABB(-8, -4, -8, 8, 4, 8),
                3,
                10,
                true,
                false,
                CropInit.poppy,
                new ArrayList<>(), 0, 0.03
        );

        TROPICAL_BEE = new BeeBase(
                "tropical",
                3,
                80,
                290,
                (int)(6875 * 1.25),
                new AABB(-7, -4, -7, 7, 4, 7),
                2,
                15,
                true,
                false,
                CropInit.reed_seed,
                new ArrayList<>(), 1, 0.01
        );

        PLAINS_BEE = new BeeBase(
                "plains",
                4,
                100,
                450,
                (int)(8750 * 1.25),
                new AABB(-8, -3, -8, 8, 3, 8),
                3,
                20,
                true,
                false,
                CropInit.dandelion,
                new ArrayList<>(), 0, 0.025
        );
        WINTER_BEE.setUnCompatibleBees(Arrays.asList(TROPICAL_BEE, SWAMP_BEE));
        FOREST_BEE.setUnCompatibleBees(Arrays.asList(PLAINS_BEE, SWAMP_BEE));
        PLAINS_BEE.setUnCompatibleBees(Arrays.asList(TROPICAL_BEE, FOREST_BEE));
        SWAMP_BEE.setUnCompatibleBees(Arrays.asList(FOREST_BEE, WINTER_BEE));
        TROPICAL_BEE.setUnCompatibleBees(Arrays.asList(WINTER_BEE, PLAINS_BEE));
    }
}
