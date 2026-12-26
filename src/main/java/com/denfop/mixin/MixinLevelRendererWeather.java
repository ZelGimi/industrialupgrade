package com.denfop.mixin;

import com.denfop.api.pollution.client.PollutionWeatherReplacementHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
public abstract class MixinLevelRendererWeather {
    @Inject(
            method = "render(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/state/level/WeatherRenderState;Lnet/minecraft/client/renderer/state/level/LevelRenderState;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/List;size()I", ordinal = 0),
            cancellable = true
    )
    private void iu$suppressVanillaWeather(Vec3 camera, WeatherRenderState weatherState, LevelRenderState levelState,
                                          CallbackInfo callback) {
        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (PollutionWeatherReplacementHook.shouldSuppressVanillaWeather(partialTick)) {
            callback.cancel();
        }
    }
}
