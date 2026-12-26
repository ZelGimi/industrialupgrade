package com.denfop.componets.client;

import com.denfop.api.windsystem.WindSystem;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blockentity.hydroturbine.BlockEntityHydroTurbineController;
import com.denfop.blockentity.mechanism.water.BlockEntityBaseWaterGenerator;
import com.denfop.componets.AbstractComponent;
import com.denfop.componets.CoolComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

public class ComponentClientEffectRender extends AbstractComponent {
    private final EffectType effectType;

    public ComponentClientEffectRender(final BlockEntityInventory parent, EffectType effectType) {
        super(parent);
        this.effectType = effectType;
    }

    @OnlyIn(Dist.CLIENT)
    public void render() {
        switch (effectType) {
            case HEAT:
                CoolComponent comp = parent.getComp(CoolComponent.class);
                if (comp == null || comp.upgrade) {
                    break;
                }

                RandomSource rnd = this.parent.getLevel().random;
                if (rnd.nextInt(8) == 0) {
                    int puffs = (int)(comp.getEnergy() / 10);

                    if (puffs > 0) {
                        puffs = rnd.nextInt(puffs);

                        int n;
                        for (n = 0; n < puffs; ++n) {
                            ((ClientLevel) parent.getLevel()).addParticle(
                                    ParticleTypes.SMOKE,
                                    (float) this.parent.getPos().getX() + rnd.nextFloat(),
                                    (float) this.parent.getPos().getY() + 0.95F,
                                    (float) this.parent.getPos().getZ() + rnd.nextFloat(),
                                    0.0D, 0.0D, 0.0D
                            );
                        }

                        puffs -= rnd.nextInt(4) + 3;

                        for (n = 0; n < puffs; ++n) {
                            ((ClientLevel) parent.getLevel()).addParticle(
                                    ParticleTypes.FLAME,
                                    (float) this.parent.getPos().getX() + rnd.nextFloat(),
                                    this.parent.getPos().getY() + 1,
                                    (float) this.parent.getPos().getZ() + rnd.nextFloat(),
                                    0.0D, 0.0D, 0.0D
                            );
                        }
                    }
                }
                break;
            case WATER_GENERATOR:
                if (!(this.parent instanceof BlockEntityHydroTurbineController)) {
                    if (!(this.parent instanceof BlockEntityBaseWaterGenerator))
                        break;
                    BlockEntityBaseWaterGenerator baseWaterGenerator = (BlockEntityBaseWaterGenerator) this.parent;
                    if (baseWaterGenerator.getActive()) {
                        rnd = this.parent.getLevel().random;
                        if (WindSystem.windSystem.getLevelWind() <= 3) {
                            break;
                        }
                        if (rnd.nextInt(20 / WindSystem.windSystem.getLevelWind()) != 0) {
                            break;
                        }
                        int box = baseWaterGenerator.getRotorDiameter() / 2;
                        if (box == 0) {
                            break;
                        }
                        Vector3f vec = baseWaterGenerator.getFacing().step();
                        BlockPos pos1 = baseWaterGenerator.pos.offset(new BlockPos((int) vec.x(),(int) vec.y(),
                                (int) vec.z()));

                        switch (baseWaterGenerator.getFacing().getAxis()) {
                            case Y:
                                break;
                            case X:
                                for (int z = pos1.getZ() - 1; z <= pos1.getZ() + 1; z++) {
                                    for (int y = pos1.getY() - 1; y <= pos1.getY() + 1; y++) {
                                        final BlockPos pos2 = new BlockPos(pos1.getX(), y, z);
                                        ((ClientLevel) parent.getLevel()).addParticle(
                                                ParticleTypes.BUBBLE,
                                                (float) pos2.getX() + rnd.nextFloat(),
                                                pos2.getY() + rnd.nextFloat(),
                                                (float) pos2.getZ() + rnd.nextFloat(),
                                                0.0D, 0.05D,
                                                -1D * (baseWaterGenerator
                                                        .getFacing()
                                                        .getAxisDirection() == Direction.AxisDirection.NEGATIVE
                                                        ? -1
                                                        : 1) * WindSystem.windSystem.getSpeed(Math.min(
                                                                24.7 + baseWaterGenerator.mind_speed,
                                                                WindSystem.windSystem.getSpeedFromPower(
                                                                        baseWaterGenerator.getPos(),
                                                                        baseWaterGenerator,
                                                                        baseWaterGenerator.generation
                                                                )
                                                        ) * baseWaterGenerator.getCoefficient()
                                                ) * 2
                                        );
                                    }
                                }
                                break;
                            case Z:
                                for (int x = pos1.getX() - 1; x <= pos1.getX() + 1; x++) {
                                    for (int y = pos1.getY() - 1; y <= pos1.getY() + 1; y++) {
                                        final BlockPos pos2 = new BlockPos(x, y, pos1.getZ());
                                        ((ClientLevel) parent.getLevel()).addParticle(
                                                ParticleTypes.BUBBLE,
                                                (float) pos2.getX() + rnd.nextFloat(),
                                                pos2.getY() + rnd.nextFloat(),
                                                (float) pos2.getZ() + rnd.nextFloat(),
                                                -1D * (baseWaterGenerator
                                                        .getFacing()
                                                        .getAxisDirection() == Direction.AxisDirection.NEGATIVE
                                                        ? -1
                                                        : 1) * WindSystem.windSystem.getSpeed(Math.min(
                                                                24.7 + baseWaterGenerator.mind_speed,
                                                                WindSystem.windSystem.getSpeedFromPower(
                                                                        baseWaterGenerator.getPos(),
                                                                        baseWaterGenerator,
                                                                        baseWaterGenerator.generation
                                                                )
                                                        ) * baseWaterGenerator.getCoefficient()
                                                ) * 2, 0.05D, 0.0D
                                        );
                                    }
                                }
                                break;
                        }
                    }
                    break;
                }
                BlockEntityHydroTurbineController baseWaterGenerator = (BlockEntityHydroTurbineController) this.parent;
                if (baseWaterGenerator.getActive()) {
                    rnd = this.parent.getLevel().random;
                    if (WindSystem.windSystem.getLevelWind() <= 3) {
                        break;
                    }
                    if (rnd.nextInt(20 / WindSystem.windSystem.getLevelWind()) != 0) {
                        break;
                    }
                    int box = baseWaterGenerator.getRotorDiameter() / 2;
                    if (box == 0) {
                        break;
                    }
                    Vector3f vec = baseWaterGenerator.getFacing().step();
                    BlockPos pos1 = baseWaterGenerator.pos.offset(new BlockPos((int) vec.x(),(int) vec.y(),
                            (int) vec.z()));

                    switch (baseWaterGenerator.getFacing().getAxis()) {
                        case Y:
                            break;
                        case X:
                            for (int z = pos1.getZ() - 1; z <= pos1.getZ() + 1; z++) {
                                for (int y = pos1.getY() - 1; y <= pos1.getY() + 1; y++) {
                                    final BlockPos pos2 = new BlockPos(pos1.getX(), y, z);
                                    ((ClientLevel) parent.getLevel()).addParticle(
                                            ParticleTypes.BUBBLE,
                                            (float) pos2.getX() + rnd.nextFloat(),
                                            pos2.getY() + rnd.nextFloat(),
                                            (float) pos2.getZ() + rnd.nextFloat(),
                                            0.0D, 0.05D,
                                            -1D * (baseWaterGenerator
                                                    .getFacing()
                                                    .getAxisDirection() == Direction.AxisDirection.NEGATIVE
                                                    ? -1
                                                    : 1) * WindSystem.windSystem.getSpeed(Math.min(
                                                            24.7 + baseWaterGenerator.mind_speed,
                                                            WindSystem.windSystem.getSpeedFromPower(
                                                                    baseWaterGenerator.getPos(),
                                                                    baseWaterGenerator,
                                                                    baseWaterGenerator.generation
                                                            )
                                                    ) * baseWaterGenerator.getCoefficient()
                                            ) * 2
                                    );
                                }
                            }
                            break;
                        case Z:
                            for (int x = pos1.getX() - 1; x <= pos1.getX() + 1; x++) {
                                for (int y = pos1.getY() - 1; y <= pos1.getY() + 1; y++) {
                                    final BlockPos pos2 = new BlockPos(x, y, pos1.getZ());
                                    ((ClientLevel) parent.getLevel()).addParticle(
                                            ParticleTypes.BUBBLE,
                                            (float) pos2.getX() + rnd.nextFloat(),
                                            pos2.getY() + rnd.nextFloat(),
                                            (float) pos2.getZ() + rnd.nextFloat(),
                                            -1D * (baseWaterGenerator
                                                    .getFacing()
                                                    .getAxisDirection() == Direction.AxisDirection.NEGATIVE
                                                    ? -1
                                                    : 1) * WindSystem.windSystem.getSpeed(Math.min(
                                                            24.7 + baseWaterGenerator.mind_speed,
                                                            WindSystem.windSystem.getSpeedFromPower(
                                                                    baseWaterGenerator.getPos(),
                                                                    baseWaterGenerator,
                                                                    baseWaterGenerator.generation
                                                            )
                                                    ) * baseWaterGenerator.getCoefficient()
                                            ) * 2, 0.05D, 0.0D
                                    );
                                }
                            }
                            break;
                    }
                }
                break;

            case REFRIGERATOR:
                comp = parent.getComp(CoolComponent.class);
                if (comp == null) {
                    break;
                }

                rnd = this.parent.getLevel().random;

                if (rnd.nextInt(8) == 0) {
                    int puffs = (int)(comp.getEnergy() / 4);

                    if (puffs > 0) {
                        puffs = rnd.nextInt(puffs);

                        int n;
                        for (n = 0; n < puffs; ++n) {
                            ((ClientLevel) parent.getLevel()).addParticle(
                                    ParticleTypes.SNOWFLAKE,
                                    (float) this.parent.getPos().getX() + rnd.nextFloat(),
                                    (float) this.parent.getPos().getY() + 1F,
                                    (float) this.parent.getPos().getZ() + rnd.nextFloat(),
                                    0.0D, 0.0D, 0.0D
                            );
                        }
                    }
                }
                break;
        }
    }
}
