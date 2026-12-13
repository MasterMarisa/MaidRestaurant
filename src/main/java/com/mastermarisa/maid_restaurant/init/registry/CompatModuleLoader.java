package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import com.mastermarisa.maid_restaurant.config.CommonConfig;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.guard.UnavailableEntry;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.forgespi.language.ModFileScanData;
import org.objectweb.asm.Type;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.annotation.ElementType;
import java.util.*;

public final class CompatModuleLoader {
    private static final Type EXTENSION_TYPE = Type.getType(RestaurantExtension.class);
    private static final Logger LOGGER = MaidRestaurant.LOGGER;

    private CompatModuleLoader() {
    }

    public static List<ICompatModule> load() {
        Set<String> candidates = new LinkedHashSet<>();
        collectCandidates(candidates);

        List<String> names = new ArrayList<>(candidates);
        names.sort(Comparator.naturalOrder());

        List<ICompatModule> modules = new ArrayList<>();
        List<String> loaded = new ArrayList<>();
        for (String name : names) {
            ICompatModule module = instantiate(name);
            if (module != null) {
                modules.add(module);
                loaded.add(name);
            }
        }

        LOGGER.info("Loaded {} compat module(s){}", modules.size(),
                loaded.isEmpty() ? "" : ": " + String.join(", ", loaded));
        return modules;
    }

    private static void collectCandidates(Set<String> candidates) {
        Collection<ModFileScanData> scanData;
        try {
            scanData = ModList.get().getAllScanData();
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            LOGGER.error("Failed to enumerate mod scan data; every compat module is skipped.", throwable);
            return;
        }

        for (ModFileScanData scan : scanData) {
            String owner = ownerModId(scan);
            if (CommonConfig.isCompatDisabled(owner)) {
                LOGGER.info("Skipping compat modules from {}: disabled in the config.", owner);
                continue;
            }
            try {
                collectFrom(scan, owner, candidates);
            } catch (Throwable throwable) {
                CompatGuard.rethrowIfFatal(throwable);
                LOGGER.warn("Unable to read compat annotations from {}: {}",
                        owner == null ? "an unknown mod file" : owner, throwable.toString());
            }
        }
    }

    private static void collectFrom(ModFileScanData scan, @Nullable String owner, Set<String> candidates) {
        for (ModFileScanData.AnnotationData data : scan.getAnnotations()) {
            if (data.targetType() != ElementType.TYPE) continue;
            if (!EXTENSION_TYPE.equals(data.annotationType())) continue;

            Map<String, Object> annotationData = data.annotationData();
            if (!modsPresent(annotationData)) continue;

            String disabled = firstDisabledMod(annotationData, owner);
            if (disabled != null) {
                LOGGER.info("Skipping compat module {}: {} is disabled in the config.", data.memberName(), disabled);
                continue;
            }
            candidates.add(data.memberName());
        }
    }

    @Nullable
    private static String firstDisabledMod(Map<String, Object> annotationData, @Nullable String owner) {
        Object value = annotationData.get("mods");
        if (value instanceof String single) {
            return CommonConfig.isCompatDisabled(single) ? single : null;
        }
        if (value instanceof Collection<?> all) {
            for (Object mod : all) {
                String id = String.valueOf(mod);
                if (CommonConfig.isCompatDisabled(id)) {
                    return id;
                }
            }
        }
        if (CommonConfig.isCompatDisabled(owner)) {
            return owner;
        }
        return null;
    }

    @Nullable
    private static ICompatModule instantiate(String name) {
        Class<?> clazz;
        try {
            clazz = Class.forName(name, false, CompatModuleLoader.class.getClassLoader());
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            LOGGER.error("Failed to load compat module {}; its compatibility is skipped.", name, throwable);
            CompatGuard.recordUnavailable(UnavailableEntry.module(null, simpleName(name)));
            return null;
        }

        if (!ICompatModule.class.isAssignableFrom(clazz)) {
            LOGGER.warn("Ignoring {}: not an ICompatModule", name);
            CompatGuard.recordUnavailable(UnavailableEntry.module(null, simpleName(name)));
            return null;
        }

        try {
            return (ICompatModule) clazz.getDeclaredConstructor().newInstance();
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            LOGGER.error("Failed to create compat module {}; its compatibility is skipped.", name, throwable);
            CompatGuard.recordUnavailable(UnavailableEntry.module(null, simpleName(name)));
            return null;
        }
    }

    private static String simpleName(String className) {
        int separator = className.lastIndexOf('.');
        return separator < 0 ? className : className.substring(separator + 1);
    }

    private static boolean modsPresent(Map<String, Object> data) {
        Object value = data.get("mods");
        if (value == null) return true;
        if (value instanceof String single) return ModList.get().isLoaded(single);
        if (value instanceof Collection<?> all) {
            for (Object mod : all) {
                if (!ModList.get().isLoaded(String.valueOf(mod))) return false;
            }
            return true;
        }
        return true;
    }

    @Nullable
    private static String ownerModId(ModFileScanData scan) {
        try {
            List<IModFileInfo> files = scan.getIModInfoData();
            if (files == null || files.isEmpty()) return null;
            List<IModInfo> mods = files.get(0).getMods();
            if (mods == null || mods.isEmpty()) return null;
            return mods.get(0).getModId();
        } catch (Throwable throwable) {
            return null;
        }
    }
}
