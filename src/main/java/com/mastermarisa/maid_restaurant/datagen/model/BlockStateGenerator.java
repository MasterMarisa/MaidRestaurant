package com.mastermarisa.maid_restaurant.datagen.model;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.block.OrderBellBlock;
import com.mastermarisa.maid_restaurant.init.ModBlocks;
import net.minecraft.data.PackOutput;
import net.minecraftforge.client.model.generators.BlockStateProvider;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.common.data.ExistingFileHelper;

public class BlockStateGenerator extends BlockStateProvider {
    public BlockStateGenerator(PackOutput output, ExistingFileHelper exFileHelper) {
        super(output, MaidRestaurant.MOD_ID, exFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        horizontalBlock(ModBlocks.CREATIVE_CRATE.get(), new ModelFile.UncheckedModelFile(modLoc("block/creative_crate")));
        horizontalBlock(ModBlocks.RESTAURANT_CORE.get(), new ModelFile.UncheckedModelFile(modLoc("block/restaurant_core")));
        getVariantBuilder(ModBlocks.ORDER_BELL.get()).forAllStates(state -> {
            int rotation = (int) state.getValue(OrderBellBlock.FACING).toYRot();
            return ConfiguredModel.builder()
                    .modelFile(new ModelFile.UncheckedModelFile(modLoc("block/order_bell")))
                    .rotationY(rotation)
                    .build();
        });
    }
}