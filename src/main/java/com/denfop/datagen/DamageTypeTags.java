package com.denfop.datagen;

import com.denfop.Constants;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.DamageTypeTagsProvider;

import java.util.concurrent.CompletableFuture;

public class DamageTypeTags extends DamageTypeTagsProvider {
    public DamageTypeTags(PackOutput p_270719_, CompletableFuture<HolderLookup.Provider> p_270256_) {
        super(p_270719_, p_270256_, Constants.MOD_ID);
    }

    protected void addTags(HolderLookup.Provider pProvider) {
         this.tag(net.minecraft.tags.DamageTypeTags.IS_FIRE).addOptional(DamageTypes.radiationObject);
        this.tag(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR).addOptional(DamageTypes.beeObject);
        this.tag(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR).addOptional(DamageTypes.currentObject);
        this.tag(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR).addOptional(DamageTypes.frostbiteObject);
        this.tag(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR).addOptional(DamageTypes.poison_gasObject);
        this.tag(net.minecraft.tags.DamageTypeTags.NO_KNOCKBACK).addOptional(DamageTypes.radiationObject);
        this.tag(net.minecraft.tags.DamageTypeTags.NO_KNOCKBACK).addOptional(DamageTypes.beeObject);

    }
}
