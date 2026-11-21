package com.mastermarisa.maid_restaurant.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class CommonConfig {
    public static final ModConfigSpec.Builder BUILDER;
    public static final ModConfigSpec SPEC;
    public static ModConfigSpec.BooleanValue GIVE_PATCHOULI_BOOK;

    public static void build(ModConfigSpec.Builder builder) {
        GIVE_PATCHOULI_BOOK = builder.comment("在玩家第一次加入游戏时是否给予其教程书")
                .define("give_patchouli_book", true);
    }

    static {
        BUILDER = new ModConfigSpec.Builder();
        CommonConfig.build(BUILDER);
        SPEC = BUILDER.build();
    }
}
