package com.denfop.api.pollution.client;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.ToIntBiFunction;

public final class PollutionEnvironmentBlockColors {

    public static final BlockTintSource WATER_PLANT_HANDLER = new EnvironmentalTint(
            () -> 0xFF3F76E4, PollutionEnvironmentBlockColors::getWaterPlantTintFromWorld);

    private static int applyGrassTint(int base, BlockPos pos) {
        long cellKey = PollutionLocalTintCache.getCellKey(pos);
        PollutionLocalTintState local = PollutionLocalTintCache.get(pos);

        if (!local.isActive()) {
            return base;
        }

        return PollutionBlockColorCache.getOrCompute(
                cellKey,
                base,
                PollutionBlockColorCache.TintType.GRASS,
                local,
                () -> {
                    float radiationDominance = getRadiationDominance(local);
                    float soilDominance = getSoilDominance(local);

                    float strength = Mth.clamp(
                            local.getBiomeInfluence() * (0.78F + soilDominance * 0.08F - radiationDominance * 0.10F)
                                    + local.getSoilInfluence() * (0.18F + soilDominance * 0.08F)
                                    + local.getAirInfluence() * 0.05F
                                    + local.getRadiationInfluence() * 0.18F,
                            0.0F,
                            1.0F
                    );

                    int polluted = PollutionVisualColors.applyBiomeDegradation(
                            base,
                            local.getGrassTintColor(),
                            strength,
                            local.getSaturationLoss() * (1.00F - radiationDominance * 0.18F)
                    );

                    polluted = applyContextDarkening(
                            polluted,
                            local,
                            0.12F,
                            0.05F,
                            0.70F
                    );

                    if (local.getRadiationInfluence() > 0.0F) {
                        polluted = PollutionVisualColors.applyRadiationGreenBoost(
                                polluted,
                                local.getRadiationInfluence() * 0.95F
                        );
                    }

                    return polluted;
                }
        );
    }

    private static int applyFoliageTint(int base, BlockPos pos) {
        long cellKey = PollutionLocalTintCache.getCellKey(pos);
        PollutionLocalTintState local = PollutionLocalTintCache.get(pos);

        if (!local.isActive()) {
            return base;
        }

        return PollutionBlockColorCache.getOrCompute(
                cellKey,
                base,
                PollutionBlockColorCache.TintType.FOLIAGE,
                local,
                () -> {
                    float radiationDominance = getRadiationDominance(local);
                    float soilDominance = getSoilDominance(local);

                    float strength = Mth.clamp(
                            local.getBiomeInfluence() * (0.72F + soilDominance * 0.08F - radiationDominance * 0.08F)
                                    + local.getSoilInfluence() * (0.18F + soilDominance * 0.06F)
                                    + local.getAirInfluence() * 0.06F
                                    + local.getRadiationInfluence() * 0.22F,
                            0.0F,
                            1.0F
                    );

                    int polluted = PollutionVisualColors.applyBiomeDegradation(
                            base,
                            local.getFoliageTintColor(),
                            strength,
                            local.getSaturationLoss() * (1.00F - radiationDominance * 0.16F)
                    );

                    polluted = applyContextDarkening(
                            polluted,
                            local,
                            0.11F,
                            0.05F,
                            0.72F
                    );

                    if (local.getRadiationInfluence() > 0.0F) {
                        polluted = PollutionVisualColors.applyRadiationGreenBoost(
                                polluted,
                                local.getRadiationInfluence() * 1.00F
                        );
                    }

                    return polluted;
                }
        );
    }

    private record EnvironmentalTint(IntSupplier fallback,
                                     ToIntBiFunction<BlockAndTintGetter, BlockPos> worldTint) implements BlockTintSource {
        @Override
        public int color(BlockState state) {
            return fallback.getAsInt() | 0xFF000000;
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter getter, BlockPos pos) {
            return worldTint.applyAsInt(getter, pos) | 0xFF000000;
        }
    }

    private PollutionEnvironmentBlockColors() {
    }

    public static void register(RegisterColorHandlersEvent.BlockTintSources event) {
        wrapVanilla(event, PollutionBlockColorCache.TintType.GRASS,
                Blocks.GRASS_BLOCK, Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN);
        wrapVanilla(event, PollutionBlockColorCache.TintType.FOLIAGE,
                Blocks.OAK_LEAVES, Blocks.SPRUCE_LEAVES, Blocks.BIRCH_LEAVES, Blocks.JUNGLE_LEAVES,
                Blocks.ACACIA_LEAVES, Blocks.DARK_OAK_LEAVES, Blocks.MANGROVE_LEAVES,
                Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES, Blocks.VINE);
        wrapVanilla(event, PollutionBlockColorCache.TintType.WATER_PLANT,
                Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.KELP, Blocks.KELP_PLANT);
    }

    private static void wrapVanilla(RegisterColorHandlersEvent.BlockTintSources event,
                                   PollutionBlockColorCache.TintType type, Block... blocks) {
        for (Block block : blocks) {
            List<BlockTintSource> original = event.getBlockColors().getTintSources(block.defaultBlockState());

            if (original == null || original.isEmpty()) continue;
            List<BlockTintSource> wrapped = new ArrayList<>(original);
            for (int i = 0; i < original.size(); i++) {
                BlockTintSource source = original.get(i);
                if (source != null) wrapped.set(i, new VanillaPollutionTint(source, type));
            }
            event.register(wrapped, block);
        }
    }

    private record VanillaPollutionTint(BlockTintSource original, PollutionBlockColorCache.TintType type)
            implements BlockTintSource {
        @Override
        public int color(BlockState state) { return original.color(state); }

        @Override
        public Set<Property<?>> relevantProperties() { return original.relevantProperties(); }

        @Override
        public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter getter, BlockPos pos) {
            int base = original.colorAsTerrainParticle(state, getter, pos);
            return pos == null || getter == null ? base : applyTint(base, pos);
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter getter, BlockPos pos) {
            if (getter == null || pos == null) return original.color(state);
            return applyTint(original.colorInWorld(state, getter, pos), pos);
        }

        private int applyTint(int base, BlockPos pos) {

            int rgb = base & 0xFFFFFF;
            int polluted = switch (type) {
                case GRASS -> applyGrassTint(rgb, pos);
                case FOLIAGE -> applyFoliageTint(rgb, pos);
                case WATER_PLANT -> applyWaterPlantTint(PollutionLocalTintCache.getCellKey(pos), rgb, pos);
            };
            return (base & 0xFF000000) | (polluted & 0xFFFFFF);
        }
    }

    public static int getWaterPlantTintFromWorld(BlockAndTintGetter getter, BlockPos pos) {
        return applyWaterPlantTint(PollutionLocalTintCache.getCellKey(pos),
                BiomeColors.getAverageWaterColor(getter, pos), pos);
    }

    public static int applyWaterPlantTint(long cellKey, int baseColor, BlockPos pos) {
        PollutionLocalTintState local = PollutionLocalTintCache.get(pos);
        if (!local.isActive()) {
            return baseColor;
        }

        return PollutionBlockColorCache.getOrCompute(
                cellKey,
                baseColor,
                PollutionBlockColorCache.TintType.WATER_PLANT,
                local,
                () -> computeWaterTint(baseColor, local)
        );
    }

    private static int computeWaterTint(int base, PollutionLocalTintState local) {
        float radiationDominance = getRadiationDominance(local);
        float soilDominance = getSoilDominance(local);

        float strength = Mth.clamp(
                Math.max(
                        local.getBiomeInfluence() * (0.88F + soilDominance * 0.05F - radiationDominance * 0.14F),
                        local.getAirInfluence() * 0.40F
                )
                        + local.getSoilInfluence() * (0.12F + soilDominance * 0.05F)
                        + local.getRadiationInfluence() * 0.22F,
                0.0F,
                1.0F
        );

        int polluted = PollutionVisualColors.applyBiomeDegradation(
                base,
                local.getWaterTintColor(),
                strength,
                local.getSaturationLoss() * 0.82F
        );

        polluted = applyContextDarkening(
                polluted,
                local,
                0.08F,
                0.04F,
                0.76F
        );

        if (local.getRadiationInfluence() > 0.0F) {
            polluted = PollutionVisualColors.applyRadiationWaterBoost(
                    polluted,
                    local.getRadiationInfluence() * 0.90F
            );
        }

        return polluted;
    }

    private static float getRadiationDominance(PollutionLocalTintState local) {
        float sum = local.getAirInfluence() + local.getSoilInfluence() + local.getRadiationInfluence();
        if (sum <= 0.0001F) {
            return 0.0F;
        }
        return Mth.clamp(local.getRadiationInfluence() / sum, 0.0F, 1.0F);
    }

    private static float getSoilDominance(PollutionLocalTintState local) {
        float sum = local.getAirInfluence() + local.getSoilInfluence() + local.getRadiationInfluence();
        if (sum <= 0.0001F) {
            return 0.0F;
        }
        return Mth.clamp(local.getSoilInfluence() / sum, 0.0F, 1.0F);
    }

    private static int applyContextDarkening(
            int color,
            PollutionLocalTintState local,
            float soilFactor,
            float biomeFactor,
            float minBrightness
    ) {
        float radiationDominance = getRadiationDominance(local);

        float darkness = Mth.clamp(
                local.getSoilInfluence() * soilFactor
                        + local.getBiomeInfluence() * biomeFactor,
                0.0F,
                0.24F
        );

        darkness *= (1.0F - radiationDominance * 0.55F);

        float brightness = Mth.clamp(1.0F - darkness, minBrightness, 1.0F);
        return PollutionVisualColors.multiply(color, brightness);
    }
}