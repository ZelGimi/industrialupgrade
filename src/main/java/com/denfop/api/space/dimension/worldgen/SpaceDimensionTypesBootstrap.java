package com.denfop.api.space.dimension.worldgen;

import com.denfop.api.space.dimension.SpaceBodyCatalog;
import com.denfop.api.space.dimension.SpaceBodyProfiles;
import com.denfop.api.space.dimension.SpaceDimensionKeys;
import com.denfop.api.space.dimension.SpaceDimensionProfile;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.timeline.Timeline;

public final class SpaceDimensionTypesBootstrap {

    private SpaceDimensionTypesBootstrap() {}

    public static void bootstrapTimelines(BootstrapContext<Timeline> context) {
        Holder<WorldClock> clock = context.lookup(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
        for (var body : SpaceBodyCatalog.allBodies()) {
            SpaceDimensionProfile profile = SpaceBodyProfiles.byBody(body);
            if (profile.fixedTime() == null) {
                context.register(SpaceDimensionKeys.timelineKey(body.name()), SpaceEnvironment.createTimeline(profile, clock));
            }
        }
    }

    public static void bootstrap(BootstrapContext<DimensionType> context) {
        var timelines = context.lookup(Registries.TIMELINE);
        Holder<WorldClock> clock = context.lookup(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
        for (var body : SpaceBodyCatalog.allBodies()) {
            SpaceDimensionProfile profile = SpaceBodyProfiles.byBody(body);
            HolderSet<Timeline> timeline = profile.fixedTime() == null
                    ? HolderSet.direct(timelines.getOrThrow(SpaceDimensionKeys.timelineKey(body.name())))
                    : HolderSet.empty();
            context.register(SpaceDimensionKeys.dimensionTypeKey(body.name()), SpaceEnvironment.createType(profile, clock, timeline));
        }
    }
}
