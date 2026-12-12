package com.mastermarisa.maid_restaurant.compat.jecharacters;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import me.towdium.jecharacters.utils.Match;

final class JechSearch {
    private static boolean broken;

    private JechSearch() {
    }

    static boolean contains(String text, String query) {
        if (broken) {
            return false;
        }
        try {
            return Match.contains(text, query, true);
        } catch (Throwable throwable) {
            broken = true;
            MaidRestaurant.LOGGER.warn("JECh pinyin matching failed, falling back to plain substring", throwable);
            return false;
        }
    }
}
