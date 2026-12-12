package com.mastermarisa.maid_restaurant.compat.jecharacters;

import net.minecraftforge.fml.ModList;

import java.util.Locale;

public final class JechCompat {
    public static final boolean LOADED = ModList.get().isLoaded("jecharacters");

    private JechCompat() {
    }

    public static boolean contains(String text, String query) {
        if (query.isEmpty()) {
            return true;
        }
        String lowerText = text.toLowerCase(Locale.ROOT);
        String lowerQuery = query.toLowerCase(Locale.ROOT);
        if (lowerText.contains(lowerQuery)) {
            return true;
        }
        return LOADED && JechSearch.contains(text, query);
    }
}
