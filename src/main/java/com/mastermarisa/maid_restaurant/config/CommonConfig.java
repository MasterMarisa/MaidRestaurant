package com.mastermarisa.maid_restaurant.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public class CommonConfig {
    private static final ForgeConfigSpec.Builder BUILDER;
    private static final ForgeConfigSpec SPEC;
    public static ForgeConfigSpec.BooleanValue GIVE_PATCHOULI_BOOK;

    public static void register(ModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, SPEC);
    }

    public static void build(ForgeConfigSpec.Builder builder) {
        GIVE_PATCHOULI_BOOK = builder.comment("在玩家第一次加入游戏时是否给予其教程书")
                .define("give_patchouli_book", true);
    }

    static {
        BUILDER = new ForgeConfigSpec.Builder();
        CommonConfig.build(BUILDER);
        SPEC = BUILDER.build();
    }
}
