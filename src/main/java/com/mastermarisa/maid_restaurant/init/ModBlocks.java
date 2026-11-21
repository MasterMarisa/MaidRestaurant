package com.mastermarisa.maid_restaurant.init;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.block.HorizontalDirectionalOnlyBlock;
import com.mastermarisa.maid_restaurant.block.OrderBellBlock;
import com.mastermarisa.maid_restaurant.block.RestaurantCoreBlock;
import com.mastermarisa.maid_restaurant.blockentity.OrderBellBlockEntity;
import com.mastermarisa.maid_restaurant.blockentity.RestaurantCoreBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@SuppressWarnings({"DataFlowIssue"})
public interface ModBlocks {
    DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MaidRestaurant.MOD_ID);
    DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MaidRestaurant.MOD_ID);

    DeferredBlock<Block> CREATIVE_CRATE = BLOCKS.register("creative_crate",
            () -> new HorizontalDirectionalOnlyBlock(
                    BlockBehaviour.Properties.of()
                            .sound(SoundType.WOOD)
                            .strength(-1, 3600000)
                            .ignitedByLava()
                            .forceSolidOn(),
                    null));

    DeferredBlock<Block> ORDER_BELL = BLOCKS.register("order_bell",
            () -> new OrderBellBlock(
                    BlockBehaviour.Properties.of()
                            .sound(SoundType.LANTERN)
                            .noOcclusion()
                            .strength(4, 10)
            ));

    DeferredHolder<BlockEntityType<?>, BlockEntityType<OrderBellBlockEntity>> ORDER_BELL_BE = BLOCK_ENTITIES.register("order_bell",
            () -> BlockEntityType.Builder.of(OrderBellBlockEntity::new, ORDER_BELL.get()).build(null));

    DeferredBlock<Block> RESTAURANT_CORE = BLOCKS.register("restaurant_core",
            () -> new RestaurantCoreBlock(
                    BlockBehaviour.Properties.of()
                            .sound(SoundType.WOOD)
                            .noOcclusion()
                            .strength(4, 10)
            ));

    DeferredHolder<BlockEntityType<?>, BlockEntityType<RestaurantCoreBlockEntity>> RESTAURANT_CORE_BE = BLOCK_ENTITIES.register("restaurant_core",
            () -> BlockEntityType.Builder.of(RestaurantCoreBlockEntity::new, RESTAURANT_CORE.get()).build(null));
}
