package com.denfop.render.crop;

import com.denfop.blockentity.crop.TileEntityCrop;
import com.denfop.blocks.BlockTileEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;

public final class CropBakedModel extends BakedModelWrapper<BakedModel> {
    private static final ChunkRenderTypeSet CUTOUT = ChunkRenderTypeSet.of(RenderType.cutout());

    public CropBakedModel(BakedModel original) {
        super(original);
    }

    private static String stage(BlockState state, ModelData data) {
        String stage = data.get(TileEntityCrop.CROP_STAGE);
        if (stage != null)
            return stage;

        if (state != null && state.getBlock() instanceof BlockTileEntity<?> block
                && state.hasProperty(block.typeProperty)) {
            return state.getValue(block.typeProperty).state;
        }
        return "";
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return getQuads(state, side, random, ModelData.EMPTY, null);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
            ModelData data, RenderType type) {
        List<BakedQuad> base = originalModel.getQuads(state, side, random, data, type);

        if (side != null || (type != null && !RenderType.cutout().equals(type)))
            return base;
        List<BakedQuad> plant = CropModelCache.quads(stage(state, data));
        if (plant.isEmpty())
            return base;
        if (base.isEmpty())
            return plant;
        List<BakedQuad> merged = new ArrayList<>(base.size() + plant.size());
        merged.addAll(base);
        merged.addAll(plant);
        return merged;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        ChunkRenderTypeSet base = originalModel.getRenderTypes(state, random, data);
        if (CropModelCache.quads(stage(state, data)).isEmpty() || base.contains(RenderType.cutout()))
            return base;
        return ChunkRenderTypeSet.union(base, CUTOUT);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }

    @Override
    public net.neoforged.neoforge.common.util.TriState useAmbientOcclusion(BlockState state, ModelData data,
            RenderType type) {
        return RenderType.cutout().equals(type) || type == null
                ? net.neoforged.neoforge.common.util.TriState.FALSE : originalModel.useAmbientOcclusion(state,
                data, type);
    }
}
