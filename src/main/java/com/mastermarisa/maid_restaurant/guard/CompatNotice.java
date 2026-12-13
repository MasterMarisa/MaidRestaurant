package com.mastermarisa.maid_restaurant.guard;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

public final class CompatNotice {
    public static final String ISSUES_URL = "https://github.com/MasterMarisa/MaidRestaurant/issues";

    private static final int MAX_LISTED = 5;
    private static final String KEY_HEADER = "message.maid_restaurant.compat_warning.header";
    private static final String KEY_FOOTER = "message.maid_restaurant.compat_warning.footer";
    private static final String KEY_INTRO = "message.maid_restaurant.compat_warning.intro";
    private static final String KEY_ENTRY = "message.maid_restaurant.compat_warning.entry";
    private static final String KEY_MODULE = "message.maid_restaurant.compat_warning.module";
    private static final String KEY_MORE = "message.maid_restaurant.compat_warning.more";
    private static final String KEY_HINT = "message.maid_restaurant.compat_warning.hint";
    private static final String KEY_REPORT = "message.maid_restaurant.compat_warning.report";
    private static final String KEY_REPORT_LINK = "message.maid_restaurant.compat_warning.report_link";
    private static final String KEY_REPORT_HOVER = "message.maid_restaurant.compat_warning.report_hover";

    private CompatNotice() {
    }

    public static MutableComponent build(List<UnavailableEntry> entries) {
        MutableComponent root = Component.empty();

        root.append(Component.translatable(KEY_HEADER).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        root.append(newline());
        root.append(Component.translatable(KEY_INTRO).withStyle(ChatFormatting.RED));
        root.append(newline());

        int listed = Math.min(MAX_LISTED, entries.size());
        for (int i = 0; i < listed; i++) {
            root.append(line(entries.get(i)));
            root.append(newline());
        }
        if (entries.size() > listed) {
            root.append(Component.translatable(KEY_MORE, entries.size() - listed).withStyle(ChatFormatting.RED));
            root.append(newline());
        }

        root.append(Component.translatable(KEY_HINT).withStyle(ChatFormatting.RED));
        root.append(newline());
        root.append(Component.translatable(KEY_REPORT).withStyle(ChatFormatting.RED));
        root.append(link());
        root.append(newline());
        root.append(Component.translatable(KEY_FOOTER).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        return root;
    }

    private static MutableComponent line(UnavailableEntry entry) {
        Component name = nameOf(entry);
        if (entry.kind() == UnavailableEntry.Kind.MODULE) {
            return Component.translatable(KEY_MODULE, name, modIdOf(entry))
                    .withStyle(ChatFormatting.RED);
        }
        return Component.translatable(KEY_ENTRY, name, Component.translatable(kindKey(entry.kind())),
                modIdOf(entry), modNameOf(entry)).withStyle(ChatFormatting.RED);
    }

    private static Component nameOf(UnavailableEntry entry) {
        if (entry.kind() == UnavailableEntry.Kind.MODULE && entry.modId() != null) {
            return modNameOf(entry);
        }
        if (entry.id() == null) {
            return Component.literal(entry.fallbackName());
        }
        String key = switch (entry.kind()) {
            case COOK -> entry.id().getNamespace() + ".cook_capability." + entry.id().getPath() + ".name";
            case STORAGE -> entry.id().getNamespace() + ".storage." + entry.id().getPath() + ".name";
            case SERVE -> entry.id().getNamespace() + ".serve_behavior." + entry.id().getPath() + ".name";
            case MODULE -> null;
        };
        if (key == null) {
            return Component.literal(entry.fallbackName());
        }
        return Component.translatableWithFallback(key, entry.fallbackName());
    }

    private static String kindKey(UnavailableEntry.Kind kind) {
        return "message.maid_restaurant.compat_kind." + kind.name().toLowerCase();
    }

    private static String modIdOf(UnavailableEntry entry) {
        return entry.modId() == null ? "-" : entry.modId();
    }

    private static Component modNameOf(UnavailableEntry entry) {
        if (entry.modId() == null) {
            return Component.literal("-");
        }
        return Component.translatableWithFallback("mod." + entry.modId() + ".name",
                CompatGuard.modDisplayName(entry.modId()));
    }

    private static MutableComponent link() {
        return Component.translatable(KEY_REPORT_LINK).withStyle(style -> style
                .withColor(ChatFormatting.GOLD)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, ISSUES_URL))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.translatable(KEY_REPORT_HOVER, ISSUES_URL))));
    }

    private static MutableComponent newline() {
        return Component.literal("\n");
    }
}
