package com.evirapo.diversityofcritters.client.guidebook;

import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class GuidebookSearch {

    public static final List<String> FILTER_TAGS = List.of("mammal", "carnivora", "primates", "rodentia",
            "carnivore", "herbivore", "diurnal", "nocturnal");

    public static boolean matches(String name, List<String> tags, boolean discovered, String query, Set<String> filters) {
        if (!tags.containsAll(filters)) return false;
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return true;
        if (discovered && name.toLowerCase(Locale.ROOT).contains(q)) return true;
        for (String tag : tags) {
            if ((discovered || FILTER_TAGS.contains(tag)) && tag.contains(q)) return true;
        }
        return false;
    }

    private GuidebookSearch() {
    }
}
