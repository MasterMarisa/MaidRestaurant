package com.mastermarisa.maid_restaurant.datagen;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.datagen.loottable.LootTableGenerator;
import com.mastermarisa.maid_restaurant.datagen.model.BlockModelGenerator;
import com.mastermarisa.maid_restaurant.datagen.model.BlockStateGenerator;
import com.mastermarisa.maid_restaurant.datagen.model.ItemModelGenerator;
import com.mastermarisa.maid_restaurant.datagen.recipe.ModRecipeGenerator;
import com.mastermarisa.maid_restaurant.datagen.sound.SoundDefinitionsGenerator;
import com.mastermarisa.maid_restaurant.datagen.tag.TagBlock;
import com.mastermarisa.maid_restaurant.datagen.tag.TagItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class DataGenerators {
    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        var generator = event.getGenerator();
        var registries = event.getLookupProvider();
        var helper = event.getExistingFileHelper();
        var pack = generator.getPackOutput();

        event.createBlockAndItemTags(
                (output, lookupProvider) -> new TagBlock(output, lookupProvider, helper),
                (output, lookupProvider, blockTags) -> new TagItem(output, lookupProvider, blockTags, helper));

        generator.addProvider(event.includeServer(), new LootTableGenerator(pack, registries));
        generator.addProvider(event.includeServer(), new ModRecipeGenerator(pack, registries));
        generator.addProvider(event.includeClient(), new BlockModelGenerator(pack, helper));
        generator.addProvider(event.includeClient(), new BlockStateGenerator(pack, helper));
        generator.addProvider(event.includeClient(), new ItemModelGenerator(pack, helper));
        generator.addProvider(event.includeClient(), new SoundDefinitionsGenerator(pack, helper));
    }
}
