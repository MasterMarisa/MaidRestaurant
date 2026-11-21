package com.mastermarisa.maid_restaurant.core.recipe;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Rebuilds the mod's recipe caches once the server resource reload has applied every recipe.
 * <p>
 * 1.20.1 hooked this onto {@code ReloadableServerResources#updateRegistryTags} with a mixin. NeoForge 1.21.1 exposes
 * {@code AddReloadListenerEvent} for exactly this, and a listener registered there is appended after the vanilla
 * listeners, so its apply phase runs once the {@code RecipeManager} holds the new recipes.
 */
public class RecipeCacheReloadListener extends SimplePreparableReloadListener<Void> {
    private final ReloadableServerResources serverResources;
    private final HolderLookup.Provider registries;

    public RecipeCacheReloadListener(ReloadableServerResources serverResources, HolderLookup.Provider registries) {
        this.serverResources = serverResources;
        this.registries = registries;
    }

    @Override
    protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        return null;
    }

    @Override
    protected void apply(Void unused, ResourceManager resourceManager, ProfilerFiller profiler) {
        RecipeCacheBuilder.buildCache(this.serverResources.getRecipeManager(), this.registries);
    }
}
