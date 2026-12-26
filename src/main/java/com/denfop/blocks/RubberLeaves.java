package com.denfop.blocks;

import com.denfop.IUItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.Tags;

import java.util.List;

import static com.denfop.utils.ParticleUtils.spawnFallingLeavesParticles;

public class RubberLeaves extends TintedParticleLeavesBlock {
    public static final MapCodec<RubberLeaves> CODEC = simpleCodec(RubberLeaves::new);

    public RubberLeaves(Identifier id) {
        this(Properties.of().setId(ResourceKey.create(Registries.BLOCK, id)).mapColor(MapColor.PLANT).strength(0.2F).randomTicks()
                .sound(SoundType.GRASS).noOcclusion()
                .isValidSpawn((state, level, pos, entity) -> entity == EntityType.OCELOT || entity == EntityType.PARROT)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false));
    }

    private RubberLeaves(Properties properties) {

        super(0.0F, properties);
    }

    @Override
    public MapCodec<RubberLeaves> codec() {
        return CODEC;
    }

    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 30;
    }

    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 60;
    }

    @Override
    public void tick(BlockState pState, ServerLevel pLevel, BlockPos pPos, RandomSource pRandom) {
        super.tick(pState, pLevel, pPos, pRandom);
        spawnFallingLeavesParticles(pLevel, pPos, this);
        pLevel.scheduleTick(pPos, this, pRandom.nextInt(200) + 100);
    }

    public RenderType getType() {
        return Minecraft.getInstance().options.cutoutLeaves().get() ? RenderTypes.cutoutMovingBlock() : RenderTypes.solidMovingBlock();
    }

    public List<ItemStack> getDrops(BlockState p_60537_, LootParams.Builder p_60538_) {
        if (!p_60538_.getLevel().isClientSide()) {
            var stack = p_60538_.getParameter(LootContextParams.TOOL);
            if (stack.is(Tags.Items.TOOLS_SHEAR))
                return List.of(new ItemStack(IUItem.leaves.getItem()));
            if (p_60538_.getLevel().getRandom().nextInt(20) == 0) {
                return List.of(new ItemStack(IUItem.rubberSapling.getItem()));
            }
        }
        return super.getDrops(p_60537_, p_60538_);
    }
}
