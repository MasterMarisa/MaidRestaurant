package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public final class BuiltinPacks {
    private static final String PACK_FOLDER = "resourcepacks";

    private BuiltinPacks() {
    }

    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }

        Path folder;
        try {
            folder = ModList.get().getModFileById(MaidRestaurant.MOD_ID).getFile().findResource(PACK_FOLDER);
        } catch (Throwable throwable) {
            MaidRestaurant.LOGGER.warn("Built-in resource pack folder {} is missing: {}", PACK_FOLDER, throwable.toString());
            return;
        }
        if (folder == null || !Files.isDirectory(folder)) {
            return;
        }

        try (DirectoryStream<Path> packs = Files.newDirectoryStream(folder)) {
            for (Path root : packs) {
                if (!Files.isDirectory(root) || !Files.isRegularFile(root.resolve("pack.mcmeta"))) {
                    continue;
                }
                String name = root.getFileName().toString();
                event.addRepositorySource(consumer -> {
                    PackLocationInfo location = new PackLocationInfo(
                            MaidRestaurant.MOD_ID + "/" + name,
                            Component.translatableWithFallback("resourcepack.maid_restaurant." + name, name),
                            PackSource.BUILT_IN,
                            Optional.empty());
                    Pack pack = Pack.readMetaAndCreate(
                            location,
                            new PathPackResources.PathResourcesSupplier(root),
                            PackType.CLIENT_RESOURCES,
                            new PackSelectionConfig(false, Pack.Position.TOP, false));
                    if (pack != null) {
                        MaidRestaurant.LOGGER.debug("Registered built-in resource pack {}", location.id());
                        consumer.accept(pack);
                    }
                });
            }
        } catch (Throwable throwable) {
            MaidRestaurant.LOGGER.warn("Failed to register built-in resource packs: {}", throwable.toString());
        }
    }
}
