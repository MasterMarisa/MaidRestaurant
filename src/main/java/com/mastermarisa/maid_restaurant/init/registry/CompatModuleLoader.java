package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.ICompatModule;
import com.mastermarisa.maid_restaurant.api.RestaurantExtension;
import net.minecraftforge.forgespi.language.ModFileScanData;
import net.minecraftforge.fml.ModList;
import org.objectweb.asm.Type;

import java.lang.annotation.ElementType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CompatModuleLoader {
    private static final Type EXTENSION_TYPE = Type.getType(RestaurantExtension.class);

    private CompatModuleLoader() {
    }

    public static List<ICompatModule> load() {
        Set<String> candidates = new LinkedHashSet<>();
        for (ModFileScanData scan : ModList.get().getAllScanData()) {
            for (ModFileScanData.AnnotationData data : scan.getAnnotations()) {
                if (data.targetType() != ElementType.TYPE) continue;
                if (!EXTENSION_TYPE.equals(data.annotationType())) continue;
                if (!modsPresent(data.annotationData())) continue;
                candidates.add(data.memberName());
            }
        }

        List<String> names = new ArrayList<>(candidates);
        names.sort(Comparator.naturalOrder());

        List<ICompatModule> modules = new ArrayList<>();
        for (String name : names) {
            Class<?> clazz;
            try {
                clazz = Class.forName(name, false, CompatModuleLoader.class.getClassLoader());
            } catch (Throwable throwable) {
                MaidRestaurant.LOGGER.error("Failed to load compat module {}", name, throwable);
                continue;
            }
            if (!ICompatModule.class.isAssignableFrom(clazz)) {
                MaidRestaurant.LOGGER.warn("Ignoring {}: not an ICompatModule", name);
                continue;
            }
            try {
                modules.add((ICompatModule) clazz.getDeclaredConstructor().newInstance());
            } catch (Throwable throwable) {
                MaidRestaurant.LOGGER.error("Failed to create compat module {}", name, throwable);
            }
        }
        MaidRestaurant.LOGGER.info("Loaded {} compat module(s)", modules.size());
        return modules;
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
}
