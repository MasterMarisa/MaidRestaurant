package com.mastermarisa.maid_restaurant.guard;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public record UnavailableEntry(Kind kind, @Nullable String modId, @Nullable ResourceLocation id, String fallbackName) {
    public enum Kind {
        COOK("cook capability"),
        STORAGE("storage"),
        SERVE("serve behavior"),
        MODULE("module");

        private final String logName;

        Kind(String logName) {
            this.logName = logName;
        }

        public String logName() {
            return logName;
        }
    }

    public static UnavailableEntry cook(ResourceLocation id) {
        return new UnavailableEntry(Kind.COOK, id.getNamespace(), id, prettify(id.getPath()));
    }

    public static UnavailableEntry storage(ResourceLocation id) {
        return new UnavailableEntry(Kind.STORAGE, id.getNamespace(), id, prettify(id.getPath()));
    }

    public static UnavailableEntry serve(ResourceLocation id) {
        return new UnavailableEntry(Kind.SERVE, id.getNamespace(), id, prettify(id.getPath()));
    }

    public static UnavailableEntry module(@Nullable String modId, String name) {
        return new UnavailableEntry(Kind.MODULE, modId, null, name);
    }

    public static UnavailableEntry unknown(Kind kind, String fallbackName) {
        return new UnavailableEntry(kind, null, null, fallbackName);
    }

    public static UnavailableEntry of(Kind kind, String label) {
        ResourceLocation id = ResourceLocation.tryParse(label);
        if (id == null) {
            return unknown(kind, label);
        }
        return switch (kind) {
            case COOK -> cook(id);
            case STORAGE -> storage(id);
            case SERVE -> serve(id);
            case MODULE -> module(id.getNamespace(), prettify(id.getPath()));
        };
    }

    public String logName() {
        if (kind == Kind.MODULE) {
            return "module " + fallbackName;
        }
        return kind.logName() + " " + (id != null ? id : fallbackName);
    }

    public static String prettify(@Nullable String path) {
        if (path == null || path.isEmpty()) {
            return "-";
        }
        StringBuilder builder = new StringBuilder(path.length());
        boolean upper = true;
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '_' || c == '/' || c == '.') {
                builder.append(' ');
                upper = true;
                continue;
            }
            builder.append(upper ? Character.toUpperCase(c) : c);
            upper = false;
        }
        return builder.toString().trim();
    }
}
