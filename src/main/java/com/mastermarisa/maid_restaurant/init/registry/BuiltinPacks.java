package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Mod.EventBusSubscriber(modid = MaidRestaurant.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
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
                    Pack pack = Pack.readMetaAndCreate(MaidRestaurant.MOD_ID + "/" + name,
                            Component.translatableWithFallback("resourcepack.maid_restaurant." + name, name),
                            false,
                            id -> new PathPackResources(id, root, true),
                            PackType.CLIENT_RESOURCES,
                            Pack.Position.TOP,
                            PackSource.BUILT_IN);
                    if (pack != null) {
                        consumer.accept(pack);
                    }
                });
            }
        } catch (Throwable throwable) {
            MaidRestaurant.LOGGER.warn("Failed to register built-in resource packs: {}", throwable.toString());
        }
    }
}
