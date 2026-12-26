package com.denfop.render.rocketpad;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import com.mojang.math.Axis;
import java.util.*;
import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

public final class RocketLaunchHigh {
    private static final int MAX_FLIGHTS = 64, MAX_PARTICLES_PER_TICK = 60,
            PER_FLIGHT = 8;
    private static final double DISTANCE_SQ = RocketHighModels.VIEW_DISTANCE * RocketHighModels.VIEW_DISTANCE;
    private static Level world;
    private static final Map<Long, Flight> flights = new LinkedHashMap<>();
    private static int cursor;
    private static long lastTick = Long.MIN_VALUE;

    private RocketLaunchHigh() {}

    public static void clear() {
        for (Flight f : flights.values())
            if (f.sound != null)
                Minecraft.getInstance().getSoundManager().stop(f.sound);
        flights.clear();
        world = null;
        cursor = 0;
        lastTick = Long.MIN_VALUE;
    }

    public static void clear(Level level) {
        if (world == level) {
            clear();
        }
    }

    private static boolean world(Level level) {
        if (world != level) {
            clear();
            world = level;
        }
        return level != null;
    }

    public static void start(Level level, BlockPos pad, int tier, long start, long id) {
        if (level == null || tier < 1 || tier > 4)
            return;
        BlockPos immutable = pad.immutable();
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.level != level || !world(level) || level.getGameTime() - start >= RocketHighMath.DURATION
                    || flights.containsKey(id))
                return;
            if (flights.size() >= MAX_FLIGHTS) {
                Iterator<Flight> iterator = flights.values().iterator();
                Flight first = iterator.next();
                if (first.sound != null)
                    mc.getSoundManager().stop(first.sound);
                iterator.remove();
            }
            flights.put(id, new Flight(immutable, tier, start, id));
        });
    }

    public record Telemetry(int tier, double age, double height, double speed, int phase) {}

    public static Telemetry telemetry(Level level, BlockPos pad) {
        if (world != level || level == null)
            return null;
        Flight latest = null;
        for (Flight f : flights.values())
            if (f.pad.equals(pad) && (latest == null || f.start > latest.start || f.start == latest.start && f.id > latest
                    .id))
                latest = f;
        if (latest == null)
            return null;
        double a = latest.age(level, 0);
        if (a >= RocketHighMath.DURATION)
            return null;
        return new Telemetry(latest.tier, a, RocketHighMath.height(a), RocketHighMath.speed(a), RocketHighMath.phase(a));
    }

    public static boolean onPad(Level level, BlockPos pos) {
        if (world != level)
            return false;
        for (Flight f : flights.values())
            if (f.pad.equals(pos) && f.age(level, 0) < RocketHighMath.LIFTOFF)
                return true;
        return false;
    }

    private static final class Flight {
        final BlockPos pad;
        final int tier;
        final long start, id;
        final ItemStack stack;
        final RandomSource rng;
        final double headingX, headingZ;
        EngineSound sound;
        boolean ignitionPlayed;

        Flight(BlockPos pad, int tier, long start, long id) {
            this.pad = pad;
            this.tier = tier;
            this.start = start;
            this.id = id;
            stack = RocketHighModels.stack(tier);
            rng = RandomSource.create(id ^ pad.asLong());
            double angle = rng.nextDouble() * Math.PI * 2;
            headingX = Math.cos(angle);
            headingZ = Math.sin(angle);
        }

        double age(Level level, float partial) {
            return Math.max(0, level.getGameTime() - start + partial);
        }

        Vec3 position(double a) {
            double d = RocketHighMath.drift(a);
            return new Vec3(pad.getX() + .5 + headingX * d + RocketHighMath.shake(a, id, 0), pad.getY() + RocketHighModels.PAD_HEIGHT
                    + RocketHighMath.height(a), pad.getZ() + .5 + headingZ * d + RocketHighMath.shake(a, id,
                    1));
        }
    }

    public static void tick(Level level) {
        if (!world(level))
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || lastTick == level.getGameTime()) {
            return;
        }
        lastTick = level.getGameTime();
        for (Iterator<Flight> it = flights.values().iterator(); it.hasNext();) {
            Flight f = it.next();
            if (f.age(level, 0) >= RocketHighMath.DURATION) {
                if (f.sound != null)
                    mc.getSoundManager().stop(f.sound);
                it.remove();
            }
        }
        if (flights.isEmpty())
            return;
        List<Flight> list = new ArrayList<>(flights.values());
        int budget = MAX_PARTICLES_PER_TICK;
        int sounds = 0;
        for (Flight f : list)
            if (f.sound != null)
                sounds++;

        for (int i = 0; i < list.size(); i++) {
            Flight f = list.get(Math.floorMod(cursor + i, list.size()));
            double age = f.age(level, 0), strength = RocketHighMath.thrust(age);
            Vec3 p = f.position(age);
            double distance = mc.player.distanceToSqr(p.x, p.y, p.z);
            if (age >= 80 && !f.ignitionPlayed) {
                f.ignitionPlayed = true;
                if (age < 115 && distance < 96 * 96)
                    level.playLocalSound(p.x, p.y, p.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS,
                            1.1f, .65f, false);
            }
            if (f.sound != null && (distance > 112 * 112 || age >= 350)) {
                mc.getSoundManager().stop(f.sound);
                f.sound = null;
                sounds--;
            }
            if (age >= 80 && age < 330 && distance < 96 * 96 && f.sound == null && sounds < 8) {
                f.sound = new EngineSound(level, f);
                mc.getSoundManager().play(f.sound);
                sounds++;
            }
            if (distance > 160 * 160 || budget <= 0 || age < 40 || age >= 350)
                continue;
            int count = age < 80 ? 2 : Math.min(PER_FLIGHT,(int) Math.ceil(strength * PER_FLIGHT));
            if (distance > 64 * 64)
                count = (count + 1) / 2;
            count = Math.min(budget, count);
            budget -= count;
            boolean ground = RocketHighMath.height(age) < 2;
            RandomSource rng = f.rng;
            for (int n = 0; n < count; n++) {
                double theta = rng.nextDouble() * Math.PI * 2,
                        rad = .16 + rng.nextDouble() * .45;
                double dx = Math.cos(theta), dz = Math.sin(theta);
                double horizontal = ground ? .07 + rng.nextDouble() * .15 : .015 + rng.nextDouble() * .035;
                double y = ground ? f.pad.getY() + .48 : p.y - .2 - rng.nextDouble() * .45;
                mc.level.addParticle(age < 80 ? ParticleTypes.CLOUD : ground && n == 0 && strength > .2 ? ParticleTypes.FLAME
                        : ParticleTypes.LARGE_SMOKE, p.x + dx * rad, y, p.z + dz * rad, dx * horizontal, ground
                        ? .015 + rng.nextDouble() * .03 : -.065 * strength, dz * horizontal);
            }
        }
        cursor = (cursor + 1) % Math.max(1, list.size());
    }

    private static final ContextKey<List<FlightFrame>> FLIGHT_STATE = new ContextKey<>(
            Identifier.fromNamespaceAndPath("industrialupgrade", "rocket_flights"));

    private record FlightFrame(ItemStackRenderState model, int tier, Vec3 offset, float roll,
                               float pitch, int light, double age, double distance) {}

    public static void extract(ExtractLevelRenderStateEvent event) {
        var level = event.getLevel();
        if (world != level || flights.isEmpty()) {
            event.getRenderState().setRenderData(FLIGHT_STATE, null);
            return;
        }
        var resolver = Minecraft.getInstance().getItemModelResolver();
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getRenderState().cameraRenderState.pos;
        List<FlightFrame> frames = new ArrayList<>();
        for (Flight flight : flights.values()) {
            double age = flight.age(level, partial);
            if (age >= RocketHighMath.DURATION) {
                continue;
            }
            Vec3 position = flight.position(age);
            double distance = camera.distanceToSqr(position);
            if (distance > DISTANCE_SQ || (event.getFrustum() != null && !event.getFrustum().isVisible(new net.minecraft.world.phys.AABB(
                    position.x - 5, position.y - 6, position.z - 5,
                    position.x + 5, position.y + 13, position.z + 5)))) {
                continue;
            }
            BlockPos sample = BlockPos.containing(position);
            int light = level.hasChunkAt(sample) && !level.isOutsideBuildHeight(sample)
                    ? LevelRenderer.getLightCoords(level, sample)
                    : LightCoordsUtil.pack(0, level.dimensionType().hasSkyLight() ? 15 : 0);
            var model = new ItemStackRenderState();
            resolver.updateForTopItem(model, RocketHighModels.forDistance(flight.tier, flight.stack, distance),
                    ItemDisplayContext.GROUND, level, null, 0);
            double tilt = RocketHighMath.tilt(age);
            frames.add(new FlightFrame(model, flight.tier, position.subtract(camera),
                    (float) (-flight.headingX * tilt), (float) (flight.headingZ * tilt), light, age, distance));
        }
        event.getRenderState().setRenderData(FLIGHT_STATE, frames);
    }

    public static void submit(SubmitCustomGeometryEvent event) {
        List<FlightFrame> frames = event.getLevelRenderState().getRenderData(FLIGHT_STATE);
        if (frames == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        var collector = event.getSubmitNodeCollector();
        for (FlightFrame frame : frames) {
            pose.pushPose();
            try {
                pose.translate(frame.offset.x, frame.offset.y, frame.offset.z);
                pose.mulPose(Axis.ZP.rotationDegrees(frame.roll));
                pose.mulPose(Axis.XP.rotationDegrees(frame.pitch));
                pose.pushPose();
                try {
                    RocketHighModels.applyModelTransform(pose, frame.tier);
                    frame.model.submit(pose, collector, frame.light, NO_OVERLAY, 0);
                } finally {
                    pose.popPose();
                }
                double thrust = RocketHighMath.thrust(frame.age);
                if (thrust > .01 && frame.distance <= 160 * 160) {
                    collector.submitCustomGeometry(pose, RenderTypes.lightning(), (placement, vertices) ->
                            RocketHighExhaust.render(placement, vertices, frame.tier, frame.age, thrust,
                                    RocketHighMath.height(frame.age), frame.distance));
                }
            } finally {
                pose.popPose();
            }
        }
    }

    private static final class EngineSound extends AbstractTickableSoundInstance {
        private final Level level;
        private final Flight f;

        EngineSound(Level level, Flight f) {
            super(SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, level.getRandom());
            this.level = level;
            this.f = f;
            looping = true;
            delay = 0;
            volume = .01f;
            pitch = .55f;
            Vec3 p = f.position(f.age(level, 0));
            x = p.x;
            y = p.y;
            z = p.z;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            double age = f.age(level, 0);
            if (Minecraft.getInstance().level != level || age >= RocketHighMath.DURATION) {
                stop();
                return;
            }
            Vec3 p = f.position(age);
            x = p.x;
            y = p.y;
            z = p.z;
            double thrust = RocketHighMath.thrust(age);
            volume = (float)(.85 * thrust);
            pitch = (float)(.55 + .35 * thrust);
        }
    }
}
