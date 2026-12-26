package com.denfop.api.bee;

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
}
