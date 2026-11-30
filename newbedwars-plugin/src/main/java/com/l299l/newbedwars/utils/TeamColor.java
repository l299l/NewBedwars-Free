package com.l299l.newbedwars.utils;

import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Material;

public final class TeamColor {
    private TeamColor() {}

    public enum Kind {
        WOOL("WOOL"),
        TERRACOTTA("TERRACOTTA"),
        GLASS("STAINED_GLASS"),
        GLASS_PANE("STAINED_GLASS_PANE"),
        CONCRETE("CONCRETE"),
        CONCRETE_POWDER("CONCRETE_POWDER"),
        CARPET("CARPET"),
        BED("BED");

        private final String suffix;

        Kind(String suffix) {
            this.suffix = suffix;
        }
    }

    public static DyeColor dye(TeamColorId color) {
        if (color == null) return DyeColor.GRAY;
        return switch (color) {
            case WHITE -> DyeColor.WHITE;
            case GRAY -> DyeColor.LIGHT_GRAY;
            case DARK_GRAY -> DyeColor.GRAY;
            case BLACK -> DyeColor.BLACK;
            case RED, DARK_RED -> DyeColor.RED;
            case GOLD -> DyeColor.ORANGE;
            case YELLOW -> DyeColor.YELLOW;
            case GREEN -> DyeColor.LIME;
            case DARK_GREEN -> DyeColor.GREEN;
            case AQUA -> DyeColor.LIGHT_BLUE;
            case DARK_AQUA -> DyeColor.CYAN;
            case BLUE, DARK_BLUE -> DyeColor.BLUE;
            case DARK_PURPLE -> DyeColor.PURPLE;
            case LIGHT_PURPLE -> DyeColor.PINK;
            default -> DyeColor.WHITE;
        };
    }

    public static Material block(TeamColorId color, Kind kind) {
        return Material.valueOf(dye(color).name() + "_" + kind.suffix);
    }

    public static Material wool(TeamColorId color) {
        return block(color, Kind.WOOL);
    }

    public static Color leather(TeamColorId color) {
        return dye(color).getColor();
    }

    public static Color firework(TeamColorId color) {
        return dye(color).getFireworkColor();
    }

    public static Kind undyedKind(Material material) {
        if (material == null) return null;
        if (material == Material.TERRACOTTA) return Kind.TERRACOTTA;
        String name = material.name();
        for (Kind kind : Kind.values()) {
            if (name.equals("WHITE_" + kind.suffix)) return kind;
        }
        return null;
    }

    public static Kind kindOf(Material material) {
        if (material == null) return null;
        String name = material.name();
        for (Kind kind : Kind.values()) {
            String end = "_" + kind.suffix;
            if (!name.endsWith(end)) continue;
            try {
                DyeColor.valueOf(name.substring(0, name.length() - end.length()));
                return kind;
            } catch (IllegalArgumentException ignored) {

            }
        }
        return null;
    }

    public static Material recolor(Material material, TeamColorId color) {
        Kind kind = undyedKind(material);
        return kind == null ? material : block(color, kind);
    }

    public static TeamColorId fromDye(DyeColor dye) {
        if (dye == null) return null;
        try {
            TeamColorId color = parse(dye.name());
            return dye(color) == dye ? color : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static TeamColorId fromMaterial(Material material) {
        if (material == null || kindOf(material) == null) return null;
        String name = material.name();
        Kind kind = kindOf(material);
        String dye = name.substring(0, name.length() - kind.suffix.length() - 1);
        try {
            return fromDye(DyeColor.valueOf(dye));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static String displayName(TeamColorId color) {
        DyeColor dye = dye(color);
        StringBuilder out = new StringBuilder();
        for (String part : dye.name().split("_")) {
            out.append(part.charAt(0)).append(part.substring(1).toLowerCase());
        }
        return out.toString();
    }

    public static TeamColorId parse(String name) {
        return switch (name.toUpperCase()) {
            case "PINK" -> TeamColorId.LIGHT_PURPLE;
            case "ORANGE" -> TeamColorId.GOLD;
            case "LIME" -> TeamColorId.GREEN;
            case "LIGHT_GRAY" -> TeamColorId.GRAY;
            case "GRAY" -> TeamColorId.DARK_GRAY;
            case "CYAN" -> TeamColorId.DARK_AQUA;
            case "LIGHT_BLUE" -> TeamColorId.AQUA;
            case "BLUE" -> TeamColorId.DARK_BLUE;
            case "PURPLE" -> TeamColorId.DARK_PURPLE;
            case "GREEN" -> TeamColorId.DARK_GREEN;
            default -> {
                yield TeamColorId.valueOf(name.toUpperCase());
            }
        };
    }
}
