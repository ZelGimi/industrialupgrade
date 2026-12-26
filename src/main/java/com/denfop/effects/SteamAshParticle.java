package com.denfop.effects;

import com.denfop.api.windsystem.WindSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.AshParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class SteamAshParticle extends AshParticle {
    private final float smokeParticleScale;

    protected SteamAshParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x + 0.5, y, z + 0.5, dx, dy, dz, 1.5f, sprites);
        this.lifetime = 20 + this.random.nextInt(10);
        this.hasPhysics = false;
        this.setSpriteFromAge(sprites);
        this.smokeParticleScale = this.quadSize;
    }

    @Override
    public void extract(QuadParticleRenderState output, Camera camera, float partialTick) {
        Vec3 wind = WindSystem.windSystem.getWindSide().getDirectionVector();
        float speed = (float) (WindSystem.windSystem.getSpeed() / 32f);
        this.xd += wind.x * speed * 0.0625;
        this.zd += wind.z * speed * 0.0625;
        this.setColor(1, 1, 1);
        float f = ((float) this.age + partialTick) / (float) this.lifetime * 32.0F;
        f = Mth.clamp(f, 0.0F, 1.0F);
        this.quadSize = f * smokeParticleScale;
        super.extract(output, camera, partialTick);
    }


    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Factory(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel world, double x, double y, double z,
                                       double dx, double dy, double dz, RandomSource random) {
            return new SteamAshParticle(world, x, y, z, dx, dy, dz, sprites);
        }
    }

}
