package com.denfop.events.client;

import com.denfop.Constants;
import com.denfop.render.base.SpacePreviewGeometry;
import com.denfop.render.base.WorldOverlayRenderTypes;
import org.joml.Vector3f;
import com.denfop.api.space.*;
import com.denfop.api.space.fakebody.IFakeBody;
import com.denfop.blockentity.mechanism.TileEntityHologramSpace;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;

import java.util.*;

public class SolarSystemRenderer {
    public static final Identifier SATURN_RING_TEXTURE =
            Identifier.tryBuild(Constants.MOD_ID, "textures/planet/saturn_ring" + ".png");

    static Map<IBody, Map<IBody, Float[]>> trajectories = new HashMap<>();
    static Random random = new Random(42);
    private final ISystem system;
    boolean writeData = false;
    IStar star;
    List<IPlanet> planets;
    List<ISatellite> satellites = new ArrayList<>();
    private float time;
    private List<IAsteroid> asteroids;

    public SolarSystemRenderer(int indexSystem) {
        var systems = SpaceNet.instance.getSystem();
        this.system =
                systems.isEmpty() ? null : systems.get(Math.floorMod(indexSystem, systems.size()));
    }

    public static void renderParabolicTrajectory(
            PoseStack poseStack,
            RenderLevelStageEvent event,
            float time,
            IBody planets,
            IBody planets1,
            float progress,
            ItemStack item) {

        float x1 = (float) planets.getRotationTimeX(time);
        float z1 = (float) planets.getRotationTimeZ(time);
        float x2 = (float) planets1.getRotationTimeX(time);
        float z2 = (float) planets1.getRotationTimeZ(time);
        if (planets instanceof IAsteroid) {
            IAsteroid asteroid = (IAsteroid) planets;
            float currentAngle =
                    asteroid.getMiniAsteroid().get(0).getY()
                            + asteroid.getMiniAsteroid().get(0).getRotationSpeed() * time;
            x1 = asteroid.getMiniAsteroid().get(0).getX() * (float) Math.cos(currentAngle);
            z1 = asteroid.getMiniAsteroid().get(0).getX() * (float) Math.sin(currentAngle);
        }
        if (planets1 instanceof IAsteroid) {
            IAsteroid asteroid = (IAsteroid) planets1;
            float currentAngle =
                    asteroid.getMiniAsteroid().get(0).getY()
                            + asteroid.getMiniAsteroid().get(0).getRotationSpeed() * time;
            x2 = asteroid.getMiniAsteroid().get(0).getX() * (float) Math.cos(currentAngle);
            z2 = asteroid.getMiniAsteroid().get(0).getX() * (float) Math.sin(currentAngle);
        }
        float y1 = 0.5F;
        float y2 = 0.5F;
        float centerY = -0.2F;
        int steps = 400;
        final float finalX = x1;
        final float finalZ = z1;
        final float finalX1 = x2;
        final float finalZ1 = z2;
        Float[] trajectory =
                calculateTrajectory(finalX, y1, finalZ, finalX1, y2, finalZ1, centerY, steps);
        BufferBuilder lines =
                Tesselator.getInstance()
                        .begin(
                                VertexFormat.Mode.LINES,
                                DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
        var pose = poseStack.last();
        for (int i = 0; i < steps - 1; i++) {
            int a = i * 3;
            int b = a + 3;
            Vector3f direction =
                    new Vector3f(
                            trajectory[b] - trajectory[a],
                            trajectory[b + 1] - trajectory[a + 1],
                            trajectory[b + 2] - trajectory[a + 2]);
            if (direction.lengthSquared() <= 1.0e-12F) continue;
            direction.normalize();
            int color = progress * steps >= i ? 0xFF00FF00 : 0xFF0000A6;
            lines.addVertex(pose, trajectory[a], trajectory[a + 1], trajectory[a + 2])
                    .setColor(color)
                    .setNormal(pose, direction.x, direction.y, direction.z)
                    .setLineWidth(2.0F);
            lines.addVertex(pose, trajectory[b], trajectory[b + 1], trajectory[b + 2])
                    .setColor(color)
                    .setNormal(pose, direction.x, direction.y, direction.z)
                    .setLineWidth(2.0F);
        }
        MeshData mesh = lines.build();
        if (mesh != null) {
            RenderTypes.lines().draw(mesh);
        }
    }

    private static Float[] calculateTrajectory(
            float x1, float y1, float z1, float x2, float y2, float z2, float centerY, int steps) {

        float centerX = (x1 + x2) / 2.0F;
        float centerZ = (z1 + z2) / 2.0F;

        float a = (centerY - y1) / ((centerX - x1) * (centerX - x1));
        a = Math.max(a, -0.5f);
        Float[] trajectory = new Float[steps * 3];

        for (int i = 0; i < steps; i++) {
            float t = (float) i / (steps - 1);
            float x = x1 + t * (x2 - x1);
            float z = z1 + t * (z2 - z1);
            float y = a * (x - x1) * (x - x2) + y1;

            trajectory[i * 3] = x;
            trajectory[i * 3 + 1] = y;
            trajectory[i * 3 + 2] = z;
        }
        return trajectory;
    }

    private void renderPlanet(
            PoseStack poseStack,
            RenderLevelStageEvent event,
            float radius,
            Identifier texture,
            float x,
            float y,
            float z,
            float rotation,
            float rotationAngle) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotationAngle));
        SpacePreviewGeometry.drawCube(poseStack, texture, radius, -1);
        poseStack.popPose();
    }

    private void renderRings(
            PoseStack poseStack,
            RenderLevelStageEvent event,
            float radius,
            Identifier texture,
            float x,
            float y,
            float z,
            boolean isSaturn) {
        poseStack.pushPose();
        try {
            poseStack.translate(x, y, z);
            if (!isSaturn) {
                Vector3f axis = new Vector3f(1.0F, 1.0F, 0.0F).normalize();
                poseStack.mulPose(
                        new Quaternionf()
                                .rotateAxis((float) Math.PI, axis.x(), axis.y(), axis.z()));
                poseStack.scale(0.35F, 0.35F, 0.35F);
            } else {
                poseStack.scale(0.8F, 0.8F, 0.8F);
            }
            SpacePreviewGeometry.drawRing(poseStack, texture, radius);
        } finally {
            poseStack.popPose();
        }
    }

    public void writeDataInfo() {
        if (system != null && !system.getStarList().isEmpty()) {
            this.star = system.getStarList().get(0);
            this.planets = star.getPlanetList();
            this.planets.forEach(planets -> satellites.addAll(planets.getSatelliteList()));
            this.asteroids = star.getAsteroidList();
        } else {
            star = null;
            this.planets = Collections.emptyList();
            this.satellites = Collections.emptyList();
            this.asteroids = Collections.emptyList();
        }
        writeData = true;
        time = (float) (75 * random.nextDouble());
    }

    public void render(final TileEntityHologramSpace te, RenderLevelStageEvent event) {
        if (!writeData) {
            writeDataInfo();
        }
        if (star == null) return;
        if (!Minecraft.getInstance().isPaused()) {
            time += 0.00025F;
        }

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        try {
            poseStack.translate(
                    te.getPos().getX() + 0.5D, te.getPos().getY() + 1, te.getPos().getZ() + 0.5D);
            WorldOverlayRenderTypes.withView(
                    event.getModelViewMatrix(), () -> renderSystem(te, event, poseStack));
        } finally {
            poseStack.popPose();
        }
    }

    private void renderSystem(
            TileEntityHologramSpace te, RenderLevelStageEvent event, PoseStack poseStack) {
        for (IFakeBody fakeBody : te.fakeBodyList) {
            IBody body = SpaceNet.instance.getBodyFromName(fakeBody.getBody());
            if (body == null || !body.getSystem().equals(system)) continue;
            if (fakeBody.getTimerTo().canWork()) {
                renderParabolicTrajectory(
                        poseStack,
                        event,
                        time,
                        SpaceInit.earth,
                        SpaceNet.instance.getBodyFromName(fakeBody.getBody()),
                        (float) fakeBody.getTimerTo().getProgressBar(),
                        fakeBody.getRover().getItemStack());
            } else {
                renderParabolicTrajectory(
                        poseStack,
                        event,
                        time,
                        SpaceNet.instance.getBodyFromName(fakeBody.getBody()),
                        SpaceInit.earth,
                        (float) fakeBody.getTimerFrom().getProgressBar(),
                        fakeBody.getRover().getItemStack());
            }
        }
        renderPlanet(
                poseStack,
                event,
                (float) star.getSize(),
                star.getLocation(),
                (float) star.getRotationTimeX(time),
                0.5F,
                (float) star.getRotationTimeZ(time),
                (float) star.getRotation(time),
                star.getRotationAngle());

        this.planets.forEach(
                planets -> {
                    renderPlanet(
                            poseStack,
                            event,
                            (float) planets.getSize(),
                            planets.getLocation(),
                            (float) planets.getRotationTimeX(time),
                            0.5F,
                            (float) planets.getRotationTimeZ(time),
                            (float) planets.getRotation(time),
                            planets.getRotationAngle());
                    if (planets.getRing() != null) {
                        renderRings(
                                poseStack,
                                event,
                                (float) planets.getSize(),
                                SATURN_RING_TEXTURE,
                                (float) planets.getRotationTimeX(time),
                                0.5F,
                                (float) planets.getRotationTimeZ(time),
                                planets.getRing() == EnumRing.HORIZONTAL);
                    }
                });
        this.satellites.forEach(
                planets -> {
                    renderPlanet(
                            poseStack,
                            event,
                            (float) planets.getSize(),
                            planets.getLocation(),
                            (float) planets.getRotationTimeX(time),
                            0.5F,
                            (float) planets.getRotationTimeZ(time),
                            (float) planets.getRotation(time),
                            planets.getRotationAngle());
                });
        final float deltaTime = time;
        asteroids.forEach(
                asteroids -> {
                    asteroids
                            .getMiniAsteroid()
                            .forEach(
                                    miniAsteroid -> {
                                        float currentAngle =
                                                miniAsteroid.getY()
                                                        + miniAsteroid.getRotationSpeed()
                                                                * deltaTime;

                                        float x =
                                                miniAsteroid.getX()
                                                        * (float) Math.cos(currentAngle);
                                        float z =
                                                miniAsteroid.getX()
                                                        * (float) Math.sin(currentAngle);

                                        renderAsteroid(
                                                poseStack,
                                                event,
                                                miniAsteroid.getSize(),
                                                x,
                                                0.5f,
                                                z,
                                                miniAsteroid.getRotationSpeed(),
                                                asteroids);
                                    });
                });
    }

    private void renderAsteroid(
            PoseStack poseStack,
            RenderLevelStageEvent event,
            float size,
            float x,
            float y,
            float z,
            float rotationSpeed,
            IAsteroid asteroid) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(rotationSpeed));
        SpacePreviewGeometry.drawCube(poseStack, asteroid.getLocation(), size, 0xFF808080);

        poseStack.popPose();
    }
}
