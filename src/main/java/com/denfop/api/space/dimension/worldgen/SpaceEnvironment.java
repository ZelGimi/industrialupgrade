package com.denfop.api.space.dimension.worldgen;

import com.denfop.api.space.dimension.SpaceDimensionProfile;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.util.ARGB;
import net.minecraft.util.EasingType;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.BackgroundMusic;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.timeline.Timeline;
import net.neoforged.neoforge.common.world.NeoForgeEnvironmentAttributes;

import java.util.List;
import java.util.Optional;

final class SpaceEnvironment {

    private SpaceEnvironment() {}

    static Timeline createTimeline(SpaceDimensionProfile profile, Holder<WorldClock> clock) {
        int period = Math.toIntExact(profile.dayLength());
        EasingType rotation = EasingType.symmetricCubicBezier(0.362F, 0.241F);
        int noon = period / 4;
        return Timeline.builder(clock).setPeriodTicks(period)
                .addTrack(EnvironmentAttributes.SUN_ANGLE, track -> track.setEasing(rotation)
                        .addKeyframe(noon, 360F).addKeyframe(noon, 0F))
                .addTrack(EnvironmentAttributes.MOON_ANGLE, track -> track.setEasing(rotation)
                        .addKeyframe(noon, 540F).addKeyframe(noon, 180F))
                .addTrack(EnvironmentAttributes.STAR_ANGLE, track -> track.setEasing(rotation)
                        .addKeyframe(noon, 360F).addKeyframe(noon, 0F))
                .addTrack(EnvironmentAttributes.SKY_LIGHT_LEVEL, track -> track
                        .addKeyframe(scale(133, period), 15F).addKeyframe(scale(11867, period), 15F)
                        .addKeyframe(scale(13670, period), 4F).addKeyframe(scale(22330, period), 4F))
                .build();
    }

    private static int scale(int tick, int period) {
        return (int) ((long) tick * period / 24000);
    }

    static DimensionType createType(SpaceDimensionProfile profile, Holder<WorldClock> clock,
                                    HolderSet<Timeline> timeline) {
        EnvironmentAttributeMap.Builder attributes = EnvironmentAttributeMap.builder()
                .set(NeoForgeEnvironmentAttributes.CUSTOM_SKYBOX, SpaceDimensionProfile.SKYBOX_RENDERER)
                .set(EnvironmentAttributes.BED_RULE, profile.bedWorks() ? BedRule.CAN_SLEEP_WHEN_DARK : BedRule.EXPLODES)
                .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, profile.respawnAnchorWorks())
                .set(EnvironmentAttributes.PIGLINS_ZOMBIFY, !profile.piglinSafe())
                .set(EnvironmentAttributes.CAN_START_RAID, profile.hasRaids())
                .set(EnvironmentAttributes.WATER_EVAPORATES, profile.ultraWarm())
                .set(EnvironmentAttributes.FAST_LAVA, profile.ultraWarm())
                .set(EnvironmentAttributes.CLOUD_HEIGHT, profile.cloudHeight())
                .set(EnvironmentAttributes.CLOUD_COLOR, profile.hasAtmosphere() ? 0xCCFFFFFF : 0)
                .set(EnvironmentAttributes.STAR_BRIGHTNESS, profile.drawStars() ? profile.starBrightness() : 0F);
        if (profile.hasAtmosphere()) {
            float tint = profile.atmosphereDensity() * 0.10F;
            attributes.set(EnvironmentAttributes.AMBIENT_LIGHT_COLOR,
                    ARGB.colorFromFloat(1F, tint * 0.80F, tint * 0.50F, tint * 0.25F));
        }
        boolean fixed = profile.fixedTime() != null;
        if (fixed) {
            float angle = fixedAngle(profile.fixedTime());
            attributes.set(EnvironmentAttributes.SUN_ANGLE, angle)
                    .set(EnvironmentAttributes.MOON_ANGLE, (angle + 180F) % 360F)
                    .set(EnvironmentAttributes.STAR_ANGLE, angle);
        }
        return new DimensionType(fixed, profile.hasSkyLight(), profile.hasCeiling(), false,
                profile.coordinateScale(), profile.minY(), profile.height(), profile.logicalHeight(),
                profile.infiniburn(), profile.ambientLight(),
                new DimensionType.MonsterSettings(ConstantInt.of(profile.hasSkyLight() ? 7 : 0), profile.hasSkyLight() ? 0 : 15),
                DimensionType.Skybox.OVERWORLD,
                CardinalLighting.Type.DEFAULT, attributes.build(), timeline,
                fixed ? Optional.empty() : Optional.of(clock));
    }

    private static float fixedAngle(long tick) {
        double fraction = (Math.floorMod(tick - 6000, 24000) / 24000.0);
        double eased = (1.0 - Math.cos(fraction * Math.PI)) * 0.5;
        return (float) ((fraction * 2.0 + eased) * 120.0);
    }
    static Biome createBiome(SpaceDimensionProfile profile, BiomeGenerationSettings generation, boolean hasPrecipitation) {
        EnvironmentAttributeMap.Builder attributes = EnvironmentAttributeMap.builder()
                .set(EnvironmentAttributes.SKY_COLOR, rgb(profile.skyColor()))
                .set(EnvironmentAttributes.FOG_COLOR, rgb(profile.fogColor()))
                .set(EnvironmentAttributes.WATER_FOG_COLOR, profile.waterFogColor())
                .set(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS);
        if (profile.ambientParticle() != null) {
            attributes.set(EnvironmentAttributes.AMBIENT_PARTICLES, List.of(profile.ambientParticle()));
        }
        if (profile.music() != null) {
            attributes.set(EnvironmentAttributes.BACKGROUND_MUSIC, new BackgroundMusic(profile.music()));
        }
        return new Biome.BiomeBuilder()
                .temperature(profile.temperatureForBiome())
                .downfall(hasPrecipitation ? profile.downfall() : 0.0F)
                .hasPrecipitation(hasPrecipitation)
                .putAttributes(attributes)
                .specialEffects(new BiomeSpecialEffects.Builder().waterColor(profile.waterColor()).build())
                .mobSpawnSettings(MobSpawnSettings.EMPTY)
                .generationSettings(generation)
                .build();
    }

    private static int rgb(final net.minecraft.world.phys.Vec3 color) {
        final int r = (int) Math.round(color.x * 255.0D);
        final int g = (int) Math.round(color.y * 255.0D);
        final int b = (int) Math.round(color.z * 255.0D);
        return (r << 16) | (g << 8) | b;
    }
}
