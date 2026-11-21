package com.mastermarisa.maid_restaurant.datagen.model;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.init.ModBlocks;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class BlockStateGenerator extends BlockStateProvider {
    public BlockStateGenerator(PackOutput output, ExistingFileHelper exFileHelper) {
        super(output, MaidRestaurant.MOD_ID, exFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        horizontalBlock(ModBlocks.CREATIVE_CRATE.get(), new ModelFile.UncheckedModelFile(modLoc("block/creative_crate")));
        horizontalBlock(ModBlocks.RESTAURANT_CORE.get(), new ModelFile.UncheckedModelFile(modLoc("block/restaurant_core")));
        // The bell is drawn by its block entity renderer (RenderShape.ENTITYBLOCK_ANIMATED), so the
        // block state is never used for rendering; it is generated anyway so the block owns a model
        // instead of falling back to the missing model.
        horizontalBlock(ModBlocks.ORDER_BELL.get(), new ModelFile.UncheckedModelFile(modLoc("block/order_bell")));
    }
}
