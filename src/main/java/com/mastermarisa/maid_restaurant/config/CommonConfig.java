package com.mastermarisa.maid_restaurant.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public class CommonConfig {
    public static final ModConfigSpec.Builder BUILDER;
    public static final ModConfigSpec SPEC;
    public static ModConfigSpec.BooleanValue GIVE_PATCHOULI_BOOK;
    public static ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_COMPAT_MODULES;

    public static void build(ModConfigSpec.Builder builder) {
        GIVE_PATCHOULI_BOOK = builder.comment("在玩家第一次加入游戏时是否给予其教程书。")
                .define("give_patchouli_book", true);

        DISABLED_COMPAT_MODULES = builder.comment("不加载哪些模组的兼容模块，用于某个联动模组更新后与本模组不兼容、但暂时不想卸载它的情况。")
                .defineListAllowEmpty("disabled_compat_modules", List.of(), entry -> entry instanceof String);
    }

    public static boolean isCompatDisabled(String modId) {
        if (modId == null || modId.isEmpty()) {
            return false;
        }
        try {
            for (String disabled : DISABLED_COMPAT_MODULES.get()) {
                if (modId.equalsIgnoreCase(disabled)) {
                    return true;
                }
            }
        } catch (IllegalStateException ignored) {
            // 配置还没加载，按"未禁用"处理，避免把兼容模块误伤掉
        }
        return false;
    }

    static {
        BUILDER = new ModConfigSpec.Builder();
        CommonConfig.build(BUILDER);
        SPEC = BUILDER.build();
    }
}
