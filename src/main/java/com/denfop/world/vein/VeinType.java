package com.denfop.world.vein;

import com.denfop.blocks.IMineral;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VeinType {
    public static volatile Map<Integer, VeinType> veinTypeMap = new HashMap<>();
    public static int maxId = 0;
    private final List<ChanceOre> ores;
    private final IMineral heavyOre;
    private final int deposits_meta;
    private final int meta;
    private TypeVein vein;
    private int id;
    private final ResourceLocation identifier;
    private BlockState deposits = null;

    public VeinType(IMineral heavyOre, int meta, int deposits_meta, TypeVein vein, ChanceOre... ores) {
        this.heavyOre = heavyOre;
        this.vein = vein;
        this.meta = meta;
        this.deposits_meta = deposits_meta;
        this.ores = Arrays.asList(ores);
        this.id = -1;
        this.identifier = null;
    }

    public VeinType(IMineral heavyOre, int meta, TypeVein vein, ChanceOre... ores) {
        this.heavyOre = heavyOre;
        this.vein = vein;
        this.meta = meta;
        this.deposits_meta = meta;
        this.ores = Arrays.asList(ores);
        this.id = -1;
        this.identifier = null;
    }

    public VeinType(BlockState deposits, TypeVein vein, List<ChanceOre> ores) {
        this.heavyOre = null;
        this.vein = vein;
        this.meta = 0;
        this.deposits = deposits;
        this.deposits_meta = meta;
        this.ores = ores;
        this.id = -1;
        this.identifier = null;
    }

    public BlockState getDeposits() {
        return deposits;
    }

    public VeinType(ResourceLocation identifier, int id, IMineral heavyOre, int meta, int depositMeta,
                    BlockState deposits, TypeVein type, List<ChanceOre> ores) {
        this.identifier = java.util.Objects.requireNonNull(identifier);
        this.id = id;
        this.heavyOre = heavyOre;
        this.meta = meta;
        this.deposits_meta = depositMeta;
        this.deposits = deposits;
        this.vein = type;
        this.ores = List.copyOf(ores);
    }

    public ResourceLocation getIdentifier() {
        return identifier;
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
