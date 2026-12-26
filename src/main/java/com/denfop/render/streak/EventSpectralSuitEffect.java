package com.denfop.render.streak;

import net.minecraft.world.entity.EquipmentSlot;

import com.denfop.Constants;
import com.denfop.IUItem;
import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.context.ContextKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

import static com.denfop.IUCore.mapStreakInfo;

public class EventSpectralSuitEffect {

    public static final Identifier texture = Identifier.parse(Constants.TEXTURES_ITEMS + "effect.png");
    private static final Map<String, ArrayList<StreakLocation>> playerLoc = new HashMap<>();

    public static final int[] red = {255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 240, 222, 186, 150, 124, 96, 67, 40, 27, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 18, 34, 56, 78, 102, 121, 145, 176, 201, 218, 230, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255};
    public static final int[] green = {0, 24, 36, 54, 72, 96, 120, 145, 172, 192, 216, 234, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 234, 214, 195, 176, 153, 137, 112, 94, 86, 55, 31, 15, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    public static final int[] blue = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 18, 32, 45, 68, 78, 103, 118, 138, 151, 178, 205, 221, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 255, 240, 228, 208, 186, 165, 149, 132, 115, 102, 97, 76, 53, 32, 15, 0};

    private static final ContextKey<List<TrailVertex>> TRAIL =
            new ContextKey<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "spectral_suit_trail"));
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/spectral_suit_trail"))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();
    private static final RenderType RENDER_TYPE = RenderType.create("spectral_suit_trail",
            RenderSetup.builder(PIPELINE).withTexture("Sampler0", texture, () ->
                    RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.CLAMP_TO_EDGE,
                            FilterMode.LINEAR, FilterMode.LINEAR, false)).sortOnUpload().createRenderSetup());

    @EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent
        public static void registerPipeline(RegisterRenderPipelinesEvent event) {
            event.registerPipeline(PIPELINE);
        }

        @SubscribeEvent
        public static void registerExtractor(RegisterRenderStateModifiersEvent event) {
            event.registerEntityModifier(new TypeToken<AvatarRenderer<?>>() {}, (avatar, state) ->
                    state.setRenderData(TRAIL, avatar instanceof Player player ? extract(player, state) : null));
        }
    }

    public EventSpectralSuitEffect() {
    }

    public static ArrayList<StreakLocation> getPlayerStreakLocationInfo(Player player) {
        ArrayList<StreakLocation> loc = playerLoc.computeIfAbsent(
                player.getName().getString(),
                k -> new ArrayList<>()
        );

        while (loc.size() < 40) {
            loc.add(0, new StreakLocation(player));
        }

        return loc;
    }

    public static float clamp(float num, float min, float max) {
        if (num < min) {
            return min;
        }
        return Math.min(num, max);
    }

    @SubscribeEvent
    public void onRenderPlayer(RenderPlayerEvent.Post<?> event) {
        var vertices = event.getRenderState().getRenderData(TRAIL);
        if (vertices == null || vertices.isEmpty()) return;
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RENDER_TYPE, (pose, output) -> {
            for (TrailVertex vertex : vertices) {
                output.addVertex(pose, vertex.x(), vertex.y(), vertex.z())
                        .setUv(vertex.u(), vertex.v()).setColor(vertex.argb());
            }
        });
    }

    @SubscribeEvent
    public void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        playerLoc.clear();
    }

    private static List<TrailVertex> extract(Player player, AvatarRenderState state) {
        if (!isRenderStreak(player)) return null;
        ArrayList<StreakLocation> loc = getPlayerStreakLocationInfo(player);
        float partialTicks = state.partialTick;

        float startGrad = 5.0F - partialTicks;
        float endGrad = 40.0F - partialTicks;

        PlayerStreakInfo playerStreak = mapStreakInfo.get(player.getName().getString());
        if (playerStreak == null) {
            playerStreak = new PlayerStreakInfo(new RGB((short) 0, (short) 0, (short) 0), false);
            mapStreakInfo.put(player.getName().getString(), playerStreak);
        }

        double red = playerStreak.getRgb().getRed() / 255d;
        double green = playerStreak.getRgb().getGreen() / 255d;
        double blue = playerStreak.getRgb().getBlue() / 255d;
        boolean rgb = playerStreak.isRainbow();
        if (rgb) {
            long worldTime = player.level().getGameTime();
            red = EventSpectralSuitEffect.red[(int) (worldTime % EventSpectralSuitEffect.red.length)] / 255f;
            green = EventSpectralSuitEffect.green[(int) (worldTime % EventSpectralSuitEffect.green.length)] / 255f;
            blue = EventSpectralSuitEffect.blue[(int) (worldTime % EventSpectralSuitEffect.blue.length)] / 255f;
        }

        int colorR = (int) (red * 255.0D);
        int colorG = (int) (green * 255.0D);
        int colorB = (int) (blue * 255.0D);

        List<TrailVertex> vertices = new ArrayList<>(4 * (loc.size() - 1));
        long tick = player.level().getGameTime();
        int color = colorR << 16 | colorG << 8 | colorB;
        for (int i = 0; i < loc.size() - 1; i++) {
            StreakLocation infoStart = loc.get(i);
            StreakLocation infoEnd = loc.get(i + 1);

            if (tick - infoStart.lastTick > 40L) {
                continue;
            }
            float startAlpha = (float) i < endGrad
                    ? clamp(0.8F * (float) i / endGrad, 0.0F, 0.8F)
                    : ((float) i > (float) (loc.size() - 2) - startGrad
                    ? clamp(0.8F * (float) (loc.size() - 2 - i) / startGrad, 0.0F, 0.8F)
                    : 0.8F);

            float endAlphaIndex = i + 1;
            float endAlpha = endAlphaIndex < endGrad
                    ? clamp(0.8F * endAlphaIndex / endGrad, 0.0F, 0.8F)
                    : (endAlphaIndex > (float) (loc.size() - 1) - startGrad
                    ? clamp(0.8F * ((float) (loc.size() - 1) - endAlphaIndex) / startGrad, 0.0F, 0.8F)
                    : 0.8F);

            int alphaStart = (int) (startAlpha * 255.0F);
            int alphaEnd = (int) (endAlpha * 255.0F);

            float x0 = (float) (infoStart.posX - state.x);
            float y0 = (float) (infoStart.posY - state.y);
            float z0 = (float) (infoStart.posZ - state.z);

            float x1 = (float) (infoEnd.posX - state.x);
            float y1 = (float) (infoEnd.posY - state.y);
            float z1 = (float) (infoEnd.posZ - state.z);

            vertices.add(new TrailVertex(x0, y0, z0, (float) infoStart.startU, 1.0F, color | alphaStart << 24));
            vertices.add(new TrailVertex(x0, y0 + infoStart.height, z0, (float) infoStart.startU, 0.0F, color | alphaStart << 24));
            vertices.add(new TrailVertex(x1, y1 + infoEnd.height, z1, (float) infoEnd.startU, 0.0F, color | alphaEnd << 24));
            vertices.add(new TrailVertex(x1, y1, z1, (float) infoEnd.startU, 1.0F, color | alphaEnd << 24));
        }
        return vertices;
    }

    private record TrailVertex(float x, float y, float z, float u, float v, int argb) {}

    @net.neoforged.bus.api.SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();

        if (!player.level().isClientSide()) {
            return;
        }

        if (isRenderStreak(player)) {
            ArrayList<StreakLocation> loc = getPlayerStreakLocationInfo(player);
            StreakLocation oldest = loc.get(0);
            loc.remove(0);
            loc.add(oldest);
            oldest.update(player);

            StreakLocation newest = loc.get(loc.size() - 2);
            double distX = newest.posX - oldest.posX;
            double distZ = newest.posZ - oldest.posZ;

            newest.startU += Math.sqrt(distX * distX + distZ * distZ) / (double) newest.height;
            while (oldest.startU > 1.0D) {
                --oldest.startU;
            }
        }
    }

    private static boolean isRenderStreak(Player player) {
        return Minecraft.getInstance().screen == null
                && player.getItemBySlot(EquipmentSlot.CHEST).is(IUItem.spectral_chestplate.getItem());
    }

    public static class StreakLocation {

        public double posX;
        public double posY;
        public double posZ;
        public float renderYawOffset;
        public float rotationYawHead;
        public float rotationPitch;
        public boolean isSprinting;
        public long lastTick;
        public float height;
        public double startU;

        public StreakLocation(Player player) {
            this.update(player);
        }

        public void update(Player player) {
            this.posX = player.getX();
            this.posY = player.getBoundingBox().minY;
            this.posZ = player.getZ();
            this.renderYawOffset = player.yBodyRot;
            this.rotationYawHead = player.getYRot();
            this.rotationPitch = player.getXRot();
            this.isSprinting = player.isSprinting();
            this.lastTick = player.level().getGameTime();
            this.height = player.getBbHeight();
        }

        public boolean hasSameCoords(StreakLocation loc) {
            return loc.posX == this.posX
                    && loc.posY == this.posY
                    && loc.posZ == this.posZ
                    && loc.height == this.height;
        }
    }
}