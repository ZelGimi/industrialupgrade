package com.denfop.world.vein;

import com.denfop.blocks.IMineral;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VeinType {

    public static Map<Integer, VeinType> veinTypeMap = new HashMap<>();
    public static int maxId = 0;
    private final List<ChanceOre> ores;
    private final IMineral heavyOre;
    private final int deposits_meta;
    private final int meta;
    private TypeVein vein;
    private int id;
    private BlockState deposits = null;

    public static VeinType fixedDeposit(int id, int depositMeta, TypeVein size, ChanceOre ore) {
        var vein = new VeinType(id, depositMeta, size, ore);
        if (veinTypeMap.putIfAbsent(id, vein) != null) {
            throw new IllegalStateException("Duplicate fixed vein ID " + id);
        }
        return vein;
    }

    private VeinType(int id, int depositMeta, TypeVein size, ChanceOre ore) {
        this.id = id;
        this.heavyOre = null;
        this.meta = 0;
        this.deposits_meta = depositMeta;
        this.vein = size;
        this.ores = new java.util.ArrayList<>(List.of(ore));
    }

    public VeinType(IMineral heavyOre, int meta, int deposits_meta, TypeVein vein, ChanceOre... ores) {
        this.heavyOre = heavyOre;
        this.vein = vein;
        this.meta = meta;
        this.deposits_meta = deposits_meta;
        this.ores = Arrays.asList(ores);
        this.id = maxId;
        veinTypeMap.put(id, this);
        maxId++;
    }

    public VeinType(IMineral heavyOre, int meta, TypeVein vein, ChanceOre... ores) {
        this.heavyOre = heavyOre;
        this.vein = vein;
        this.meta = meta;
        this.deposits_meta = meta;
        this.ores = Arrays.asList(ores);
        this.id = maxId;
        veinTypeMap.put(id, this);
        maxId++;
    }

    public VeinType(BlockState deposits, TypeVein vein, List<ChanceOre> ores) {
        this.heavyOre = null;
        this.vein = vein;
        this.meta = 0;
        this.deposits = deposits;
        this.deposits_meta = meta;
        this.ores = ores;
        this.id = maxId;
        veinTypeMap.put(id, this);
        maxId++;
    }

    public BlockState getDeposits() {
        return deposits;
    }

    public int getId() {
        return id;
    }

    public int getMeta() {
        return meta;
    }

    public int getDeposits_meta() {
        return deposits_meta;
    }

    public IMineral getHeavyOre() {
        return heavyOre;
    }

    public List<ChanceOre> getOres() {
        return ores;
    }

    public void addChanceOre(ChanceOre chanceOre) {
        ores.add(chanceOre);
    }

    public TypeVein getVein() {
        return vein;
    }

    public void setVein(final TypeVein vein) {
        this.vein = vein;
    }

}
