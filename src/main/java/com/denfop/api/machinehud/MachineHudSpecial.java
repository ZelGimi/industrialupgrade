package com.denfop.api.machinehud;

import com.denfop.api.primitive.EnumPrimitive;
import com.denfop.api.primitive.PrimitiveHandler;
import com.denfop.blockentity.base.*;
import com.denfop.blockentity.bee.BlockEntityApiary;
import com.denfop.blockentity.crop.TileEntityCrop;
import com.denfop.blockentity.mechanism.*;
import com.denfop.items.bee.ItemBeeAnalyzer;
import com.denfop.items.crop.ItemAgriculturalAnalyzer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.Locale;
import java.util.UUID;

public final class MachineHudSpecial {
    private MachineHudSpecial() {}

    private static final int AMBER = 0xFFFFC75A,
            GREEN = 0xFF80E59B,
            VIOLET = 0xFFC5A4FF,
            RED = 0xFFFF8585;
    private static final String PREFIX = "iu.hud.special.";

    public static boolean analyzer(BlockEntityBase base, Player player) {
        var main = player.getMainHandItem().getItem();
        var off = player.getOffhandItem().getItem();
        return (base instanceof BlockEntityApiary
                        && (main instanceof ItemBeeAnalyzer || off instanceof ItemBeeAnalyzer))
                || (base instanceof TileEntityCrop
                        && (main instanceof ItemAgriculturalAnalyzer
                                || off instanceof ItemAgriculturalAnalyzer));
    }

    public static boolean add(CompoundTag snapshot, BlockEntityBase base, Player player) {
        ListTag rows = new ListTag();
        boolean biological = true;
        boolean detailed = analyzer(base, player);
        if (base instanceof BlockEntityApiary apiary) bees(rows, apiary, detailed);
        else if (base instanceof TileEntityCrop crop) crops(rows, crop, detailed);
        else {
            biological = false;
            skill(rows, base, player);
        }
        if (!rows.isEmpty()) snapshot.put("special_rows", rows);
        if (biological) {
            snapshot.putBoolean("biological", true);
            snapshot.putBoolean("analyzer", detailed);
        }
        return biological;
    }

    private static String num(double value) {
        if (!Double.isFinite(value)) return "—";
        return java.math.BigDecimal.valueOf(value)
                .setScale(2, java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }

    private static String pct(double value) {
        return num(value) + "%";
    }

    private static String lower(Enum<?> e) {
        return e.name().toLowerCase(Locale.ROOT);
    }

    private static void line(
            ListTag rows, String label, String value, boolean translated, int color) {
        if (rows.size() >= 100 || value == null || value.length() > 256) return;
        CompoundTag row = new CompoundTag();
        row.putString("label", PREFIX + label);
        row.putString("text", value);
        row.putBoolean("translated", translated);
        row.putInt("color", color);
        rows.add(row);
    }

    private static void text(ListTag rows, String label, String value, int color) {
        line(rows, label, value, false, color);
    }

    private static void key(ListTag rows, String label, String value, int color) {
        line(rows, label, value, true, color);
    }

    private static void count(ListTag rows, String label, double value, int color) {
        text(rows, label, num(value), color);
    }

    private static void yes(ListTag rows, String label, boolean value, int color) {
        key(rows, label, PREFIX + (value ? "yes" : "no"), color);
    }

    private static void gauge(
            ListTag rows, String label, double value, double max, String unit, int color) {
        if (rows.size() >= 100 || !Double.isFinite(value) || !Double.isFinite(max) || max <= 0)
            return;
        CompoundTag row = new CompoundTag();
        row.putString("key", PREFIX + label);
        row.putString("unit", unit);
        row.putDouble("value", Math.max(0, value));
        row.putDouble("max", max);
        row.putInt("color", color);
        row.putBoolean("meter", true);
        rows.add(row);
    }

    private static double beeFactor(
            BlockEntityApiary apiary, com.denfop.api.bee.genetics.EnumGenetic gene) {
        var genome = apiary.getGenome();
        if (genome == null) return 1;
        var trait = genome.getGeneticTraitsMap().get(gene);
        if (trait == null) return 1;
        Object value = trait.getValue(Object.class);
        return value instanceof Number n && Double.isFinite(n.doubleValue()) ? n.doubleValue() : 1;
    }

    private static boolean beeGene(
            BlockEntityApiary apiary, com.denfop.api.bee.genetics.EnumGenetic gene) {
        return apiary.getGenome() != null && apiary.getGenome().hasGenome(gene);
    }

    private static void bees(ListTag rows, BlockEntityApiary a, boolean detailed) {
        var queen = a.getQueen();
        key(rows, "queen", queen == null ? PREFIX + "empty" : "bee_" + queen.getName(), AMBER);
        if (queen != null) {
            double max =
                    queen.getMaxSwarm()
                            * beeFactor(a, com.denfop.api.bee.genetics.EnumGenetic.SWARM);
            gauge(rows, "population", a.bees, Math.max(1, Math.ceil(max)), "", AMBER);
        } else count(rows, "population", a.bees, AMBER);
        gauge(rows, "food", a.food, a.maxFood, "", AMBER);
        gauge(rows, "jelly", a.royalJelly, a.maxJelly, "", 0xFFFFE6A5);
        if (queen == null) return;
        for (var issue : a.problemList)
            if (issue != null) key(rows, "warning", PREFIX + "problem_" + lower(issue), RED);
        count(rows, "ill", a.ill, a.ill > 0 ? RED : GREEN);
        boolean day = a.getLevel() != null && a.getLevel().isBrightOutside();
        boolean sun = queen.isSun() || beeGene(a, com.denfop.api.bee.genetics.EnumGenetic.SUN);
        boolean night =
                queen.isNight() || beeGene(a, com.denfop.api.bee.genetics.EnumGenetic.NIGHT);
        boolean active = a.bees > 0 && (day ? sun : night);

        key(rows, "task", PREFIX + (active ? "work_window" : "rest"), AMBER);
        if (!detailed) {
            key(rows, "details", PREFIX + "hold_bee", VIOLET);
            return;
        }
        count(rows, "workers", a.workers, AMBER);
        count(rows, "builders", a.builders, AMBER);
        count(rows, "guards", a.attacks, AMBER);
        count(rows, "doctors", a.doctors, AMBER);
        count(rows, "birth", a.birth, GREEN);
        count(rows, "death", a.death, RED);
        if (queen.getCropFlower() != null)
            key(rows, "flower", "crop." + queen.getCropFlower().getName(), GREEN);
        yes(rows, "day", sun, AMBER);
        yes(rows, "night", night, VIOLET);
        text(rows, "biome_efficiency", pct(a.coef * 100), GREEN);
        text(rows, "cross", pct(a.getChanceCrossing()), VIOLET);
        text(
                rows,
                "life",
                num(
                                queen.getTickLifecycles()
                                        * beeFactor(
                                                a,
                                                com.denfop.api.bee.genetics.EnumGenetic.POPULATION)
                                        / 20)
                        + " s",
                AMBER);
        count(
                rows,
                "offspring",
                queen.getOffspring() * beeFactor(a, com.denfop.api.bee.genetics.EnumGenetic.BIRTH),
                AMBER);
        text(
                rows,
                "mortality",
                pct(
                        queen.getMaxMortalityRate()
                                * beeFactor(
                                        a, com.denfop.api.bee.genetics.EnumGenetic.MORTALITY_RATE)
                                * 100),
                RED);
        if (a.getGenome() != null) {
            for (var gene : a.getGenome().getGeneticTraitsMap().values())
                if (gene != null) key(rows, "gene", "iu.info.bee_genome_" + lower(gene), VIOLET);
        }
        for (var product : queen.getProduct()) {
            if (product != null && product.getCrop() != null)
                key(rows, "product", "crop." + product.getCrop().getName(), AMBER);
        }
    }

    private static void crops(ListTag rows, TileEntityCrop tile, boolean detailed) {
        var crop = tile.getCrop();
        key(rows, "plant", crop == null ? PREFIX + "empty" : "crop." + crop.getName(), GREEN);
        yes(rows, "double_sticks", tile.isHasDouble(), GREEN);
        if (crop == null) return;
        if (crop.getMaxTick() > 0)
            gauge(
                    rows,
                    "growth",
                    Math.min(100, 100.0 * crop.getTick() / crop.getMaxTick()),
                    100,
                    "%",
                    GREEN);
        key(
                rows,
                "state",
                PREFIX + (crop.getTick() >= crop.getMaxTick() ? "mature" : "immature"),
                GREEN);
        if (crop.getMaxTick() > 0)
            text(rows, "stage", crop.getStage() + " / " + crop.getMaxStage(), GREEN);
        count(rows, "generation", crop.getGeneration(), GREEN);
        if (!detailed) {
            key(rows, "details", PREFIX + "hold_crop", VIOLET);
            return;
        }
        count(rows, "yield", crop.getYield(), GREEN);
        count(rows, "seeds", crop.getSizeSeed(), GREEN);
        text(rows, "growth_speed", "×" + num(crop.getGrowthSpeed()), GREEN);
        text(rows, "pest_resistance", pct(crop.getPestResistance()), GREEN);
        text(rows, "pesticide", num(tile.getTickPest() / 20.0) + " s", GREEN);
        count(rows, "light", crop.getLightLevel(), AMBER);
        count(rows, "water", crop.getWaterRequirement(), 0xFF77CAFF);
        key(
                rows,
                "weather",
                PREFIX
                        + (crop.getWeatherResistance() >= 2
                                ? "thunder"
                                : crop.getWeatherResistance() == 1 ? "rain" : "no"),
                GREEN);
        if (crop.getSoilRequirements() != null)
            key(rows, "soil_limit", PREFIX + "level_" + lower(crop.getSoilRequirements()), GREEN);
        if (crop.getAirRequirements() != null)
            key(rows, "air_limit", PREFIX + "level_" + lower(crop.getAirRequirements()), GREEN);
        if (crop.getRadiationRequirements() != null)
            key(
                    rows,
                    "rad_limit",
                    PREFIX + "level_" + lower(crop.getRadiationRequirements()),
                    GREEN);
        yes(rows, "day", crop.isSun(), AMBER);
        yes(rows, "night", crop.isNight(), VIOLET);
        if (crop.getSoil() != null && !crop.isIgnoreSoil()) {
            ItemStack soil = crop.getSoil().getStack();
            if (soil != null && !soil.isEmpty())
                key(rows, "soil", soil.getItem().getDescriptionId(), GREEN);
        } else key(rows, "soil", PREFIX + "any", GREEN);
        if (tile.getGenome() != null)
            for (var gene : tile.getGenome().getGeneticTraitsMap().values())
                if (gene != null) key(rows, "gene", "iu.info.crop_genome_" + lower(gene), VIOLET);
        for (ItemStack stack : crop.getDrop())
            if (stack != null && !stack.isEmpty())
                key(rows, "product", stack.getItem().getDescriptionId(), GREEN);
    }

    private record Skill(EnumPrimitive type, double min, double max) {}

    private static Skill skillType(BlockEntityBase tile) {
        if (tile instanceof BlockEntityStrongAnvil)
            return new Skill(EnumPrimitive.STRONG_ANVIL, .5, .5);
        if (tile instanceof BlockEntityAnvil) return new Skill(EnumPrimitive.ANVIL, .5, .5);
        if (tile instanceof BlockEntityMacerator)
            return new Skill(EnumPrimitive.MACERATOR, .75, .75);
        if (tile instanceof BlockEntityCompressor)
            return new Skill(EnumPrimitive.COMPRESSOR, .75, .75);
        if (tile instanceof BlockEntityRollingMachine)
            return new Skill(EnumPrimitive.ROLLING, .5, .5);
        if (tile instanceof BlockEntitySqueezer) return new Skill(EnumPrimitive.SQUEEZER, .5, .5);
        if (tile instanceof BlockEntityDryer) return new Skill(EnumPrimitive.DRYER, .25, .25);
        if (tile instanceof BlockEntityPrimalLaserPolisher)
            return new Skill(EnumPrimitive.LASER, .5, .5);
        if (tile instanceof BlockEntityPrimalWireInsulator)
            return new Skill(EnumPrimitive.WIRE_INSULATOR, .5, .5);
        if (tile instanceof BlockEntityPrimalElectronicsAssembler)
            return new Skill(EnumPrimitive.ELECTRONIC, .75, .75);
        if (tile instanceof BlockEntityPrimalProgrammingTable)
            return new Skill(EnumPrimitive.PCB, .5, .75);
        return null;
    }

    private static double bonus(EnumPrimitive skill, double xp) {
        return switch (skill) {
            case ANVIL, ROLLING -> (int) (xp / 5);
            case STRONG_ANVIL, SQUEEZER -> (int) (xp / 2.5);
            case MACERATOR, COMPRESSOR, LASER -> (int) (xp / 10);
            case WIRE_INSULATOR -> (int) (xp / 3.3);
            case DRYER -> (int) (1 + xp / 20) - 1;
            case PCB, ELECTRONIC -> (int) (60 * (1 + xp / 66)) - 60;
        };
    }

    private static void skill(ListTag rows, BlockEntityBase base, Player player) {
        Skill skill = skillType(base);
        if (skill == null) return;
        UUID owner = player.getUUID();
        boolean dryer = base instanceof BlockEntityDryer;
        if (dryer) {
            var privacy = ((BlockEntityDryer) base).getComponentPrivate();
            if (privacy == null || privacy.getPlayersUUID().isEmpty()) {
                key(rows, "skill", PREFIX + "no_owner", VIOLET);
                return;
            }
            owner = privacy.getPlayersUUID().get(0);
            if (!owner.equals(player.getUUID())) {
                key(rows, "skill", PREFIX + "owner_only", VIOLET);
                return;
            }
        }

        var players = PrimitiveHandler.getMapPrimitives().get(skill.type());
        double xp = players == null ? 0 : players.getOrDefault(owner, 0.0);
        xp = Double.isFinite(xp) ? Math.max(0, Math.min(100, xp)) : 0;
        gauge(rows, "skill", xp, 100, "", VIOLET);
        double min = Math.min(100 - xp, skill.min()), max = Math.min(100 - xp, skill.max());
        if (max <= 0) key(rows, "next_gain", PREFIX + "maxed", GREEN);
        else text(rows, "next_gain", "+" + num(min) + (min == max ? "" : " / +" + num(max)), GREEN);
        String next = num(xp + min) + (min == max ? "" : " / " + num(xp + max));
        text(rows, "next_skill", next, VIOLET);
        double current = bonus(skill.type(), xp),
                low = bonus(skill.type(), xp + min),
                high = bonus(skill.type(), xp + max);
        text(rows, dryer ? "tick_bonus" : "action_bonus", "+" + num(current), VIOLET);
        text(rows, "next_bonus", "+" + num(low) + (low == high ? "" : " / +" + num(high)), GREEN);
    }
}
