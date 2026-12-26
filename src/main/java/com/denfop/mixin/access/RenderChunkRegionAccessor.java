package com.denfop.mixin.access;

import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderSectionRegion.class)
public interface RenderChunkRegionAccessor {
    @Accessor
    ClientLevel getLevel();


}
