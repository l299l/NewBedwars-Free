package com.l299l.newbedwars.tablist;

import java.util.List;

public record TablistSection(List<String> header, List<String> footer, String playerFormat,
                             TabFrames headerFrames, TabFrames footerFrames, NametagConfig nametag, List<String> sort) {
    public static final List<String> DEFAULT_SORT = List.of("team", "name");
    public static final TablistSection EMPTY = new TablistSection(null, null, null);

    public TablistSection(List<String> header, List<String> footer, String playerFormat) {
        this(header, footer, playerFormat, null, null, NametagConfig.EMPTY, null);
    }

    public TablistSection merge(TablistSection fallback) {
        if (fallback == null) return this;
        boolean ownHeader = header != null;
        boolean ownFooter = footer != null;
        return new TablistSection(ownHeader ? header : fallback.header,
                ownFooter ? footer : fallback.footer,
                playerFormat != null ? playerFormat : fallback.playerFormat,
                ownHeader ? headerFrames : fallback.headerFrames,
                ownFooter ? footerFrames : fallback.footerFrames,
                nametag.merge(fallback.nametag),
                sort != null ? sort : fallback.sort);
    }

    public List<String> headerAt(long tick) {
        return headerFrames != null ? headerFrames.at(tick) : header;
    }

    public List<String> footerAt(long tick) {
        return footerFrames != null ? footerFrames.at(tick) : footer;
    }

    public List<String> sortRules() {
        return sort == null ? DEFAULT_SORT : sort;
    }
}
