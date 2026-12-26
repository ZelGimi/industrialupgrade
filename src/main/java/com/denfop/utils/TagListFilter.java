package com.denfop.utils;

import java.util.Collection;
import java.util.List;

public final class TagListFilter {
    private TagListFilter() {}

    public static boolean hasEntries(List<String> filters) {
        return filters.stream().anyMatch(value -> value != null && !value.isBlank());
    }

    public static boolean matches(List<String> filters, String id) {
        if (id == null)
            return false;
        int colon = id.indexOf(':');
        String path = colon < 0 ? id : id.substring(colon + 1);
        for (String value : filters) {
            if (value == null || value.isBlank())
                continue;
            if (value.equals(id) || (value.indexOf(':') < 0 && value.equals(path)))
                return true;
        }
        return false;
    }

    public static boolean allows(List<String> blacklist, List<String> whitelist, Collection<String> tags) {
        boolean allowed = !hasEntries(whitelist);
        for (String tag : tags) {
            if (matches(blacklist, tag))
                return false;
            if (matches(whitelist, tag))
                allowed = true;
        }
        return allowed;
    }
}
