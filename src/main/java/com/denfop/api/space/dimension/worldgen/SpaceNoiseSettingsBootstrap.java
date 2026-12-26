package com.denfop.api.space.dimension.worldgen;

import com.denfop.Constants;
import com.denfop.api.space.dimension.SpaceBodyCatalog;
import com.denfop.api.space.dimension.SpaceBodyProfiles;
import com.denfop.api.space.dimension.SpaceDimensionKeys;
import com.denfop.api.space.dimension.SpaceDimensionProfile;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;

public final class SpaceNoiseSettingsBootstrap {

    private SpaceNoiseSettingsBootstrap() {
    }

    public static void bootstrap(final BootstrapContext<NoiseGeneratorSettings> context) {
        bootstrap(context, SpaceBodyCatalog.allBodies().stream().map(SpaceBodyProfiles::byBody).toList());
    }

    static void bootstrap(BootstrapContext<NoiseGeneratorSettings> context, Iterable<SpaceDimensionProfile> profiles) {
        for (SpaceDimensionProfile profile : profiles) {
            String bodyName = profile.body().name();
            final NoiseGeneratorSettings base = NoiseGeneratorSettings.overworld(context, false, false);

            final SurfaceRules.RuleSource surfaceRules = createSurfaceRules(bodyName, profile);

            final NoiseGeneratorSettings settings;
            if (!profile.generatesTerrain()) {
                settings = new NoiseGeneratorSettings(
                        base.noiseSettings(),
                        Blocks.AIR.defaultBlockState(),
                        Blocks.AIR.defaultBlockState(),
                        base.noiseRouter(),
                        surfaceRules,
                        base.spawnTarget(),
                        -63,
                        false,
                        false,
                        false,
                        base.useLegacyRandomSource()
                );
            } else {
                settings = new NoiseGeneratorSettings(
                        base.noiseSettings(),
                        profile.defaultBlock(),
                        profile.defaultFluid(),
                        base.noiseRouter(),
                        surfaceRules,
                        base.spawnTarget(),
                        profile.seaLevel(),
                        false,
                        base.aquifersEnabled(),
                        false,
                        base.useLegacyRandomSource()
                );
            }

            context.register(SpaceDimensionKeys.noiseSettingsKey(bodyName), settings);
        }
    }

    private static SurfaceRules.RuleSource createSurfaceRules(
            final String bodyName,
            final SpaceDimensionProfile profile
    ) {
        final SurfaceRules.RuleSource bedrock = SurfaceRules.state(Blocks.BEDROCK.defaultBlockState());

        final SurfaceRules.RuleSource floorBedrock = SurfaceRules.ifTrue(
                SurfaceRules.verticalGradient(
                        Constants.MOD_ID + ":space_bedrock_floor_" + bodyName,
                        VerticalAnchor.aboveBottom(0),
                        VerticalAnchor.aboveBottom(5)
                ),
                bedrock
        );

        final SurfaceRules.RuleSource terrainOrAir = profile.generatesTerrain()
                ? SpaceSurfaceRuleFactory.create(profile)
                : SurfaceRules.state(Blocks.AIR.defaultBlockState());

        if (profile.hasCeiling()) {
            final SurfaceRules.RuleSource roofBedrock = SurfaceRules.ifTrue(
                    SurfaceRules.verticalGradient(
                            Constants.MOD_ID + ":space_bedrock_roof_" + bodyName,
                            VerticalAnchor.belowTop(5),
                            VerticalAnchor.belowTop(0)
                    ),
                    bedrock
            );

            return SurfaceRules.sequence(
                    roofBedrock,
                    floorBedrock,
                    terrainOrAir
            );
        }

        return SurfaceRules.sequence(
                floorBedrock,
                terrainOrAir
        );
    }
}