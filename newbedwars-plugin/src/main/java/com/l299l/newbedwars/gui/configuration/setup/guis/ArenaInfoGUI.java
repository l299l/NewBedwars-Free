package com.l299l.newbedwars.gui.configuration.setup.guis;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.gui.ItemBuilder;

import com.l299l.newbedwars.utils.TeamColor;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.GeneratorType;
import com.l299l.newbedwars.arena.generators.leveling.GeneratorLeveling;
import com.l299l.newbedwars.arena.setup.ArenaInfo;
import com.l299l.newbedwars.arena.setup.Setup;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Bukkit;
import com.l299l.newbedwars.gui.GuiText;
import com.l299l.newbedwars.text.RenderContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ArenaInfoGUI implements InventoryHolder {
    private final Inventory inv;
    private final IArena arena;
    private final Player viewer;
    private final Map<Integer, Team> slotToTeam = new HashMap<>();
    private final int page;
    static final int TEAMS_PER_PAGE = 8;

    public ArenaInfoGUI(Player viewer, IArena arena) {
        this(viewer, arena, 0);
    }

    public ArenaInfoGUI(Player viewer, IArena arena, int page) {
        this.viewer = viewer;
        this.arena = arena;
        this.page = page;
        boolean isAdvanced = arena.getSetupMode() == Setup.ADVANCED_SETUP;
        int totalPages = (int) Math.ceil(arena.getTeams().size() / (double) TEAMS_PER_PAGE);
        Component title = GuiText.bold(text(Msg.INFO_GUI_TITLE).colorIfAbsent(NamedTextColor.DARK_AQUA));
        if (totalPages > 1) {
            RenderContext ctx = RenderContext.of(viewer).with("page", page + 1).with("pages", totalPages);
            title = title.append(Component.text(" ")).append(ArenaInfo.text(viewer, Msg.INFO_GUI_PAGE, ctx));
        }
        inv = Bukkit.createInventory(this, 54, title);
        init(isAdvanced);
    }

    private Component head(MessageKey key) {
        return GuiText.bold(text(key).colorIfAbsent(NamedTextColor.AQUA));
    }

    private Component gray(MessageKey key) {
        return text(key).colorIfAbsent(NamedTextColor.GRAY);
    }

    private Component plain(Object value) {
        return Component.text(String.valueOf(value), NamedTextColor.WHITE);
    }

    private Component field(MessageKey key, Component value) {
        return GuiText.line(gray(key), Component.text(": ", NamedTextColor.GRAY), value);
    }

    private void init(boolean isAdvanced) {
        fillBorder();

        int slot = 9;

        slot = addItem(slot, Material.NAME_TAG, head(Msg.INFO_NAME), value(plain(arena.getArenaName())));

        slot = addItem(slot, Material.COMPASS, head(Msg.INFO_SETUP_MODE), value(plain(arena.getSetupMode().name())));

        slot = addItem(slot, Material.CLOCK, head(Msg.INFO_WAITING_TIME), value(ArenaInfo.seconds(viewer, arena.getWaitingTime())));

        slot = addItem(slot, Material.PLAYER_HEAD, head(Msg.INFO_MIN_PLAYERS), value(plain(arena.getMinPlayers())));

        slot = addItem(slot, Material.GOLD_INGOT, head(Msg.INFO_MAX_PER_TEAM), value(plain(arena.getMaxInTeam())));

        slot = addItem(slot, Material.IRON_BARS, head(Msg.INFO_QUICK_VOID_Y), value(ArenaInfo.value(viewer, arena.getQuickVoidY())));

        slot = addItem(slot, Material.BEDROCK, head(Msg.INFO_WAITING_SPAWN), value(ArenaInfo.loc(viewer, arena.getWaitingSpawn())));

        slot = addItem(slot, Material.RED_CONCRETE, head(Msg.INFO_WAITING_POS1), value(ArenaInfo.loc(viewer, arena.getWaitingPos1())));

        slot = addItem(slot, Material.GREEN_CONCRETE, head(Msg.INFO_WAITING_POS2), value(ArenaInfo.loc(viewer, arena.getWaitingPos2())));

        List<Team> allTeams = new ArrayList<>(arena.getTeams().values());
        int totalPages = (int) Math.ceil(allTeams.size() / (double) TEAMS_PER_PAGE);
        int start = page * TEAMS_PER_PAGE;
        int end = Math.min(start + TEAMS_PER_PAGE, allTeams.size());
        List<Team> pageTeams = allTeams.subList(start, end);

        int teamSlot = 18;
        for (int i = 0; i < pageTeams.size(); i++) {
            Team team = pageTeams.get(i);
            List<Component> teamLore = new ArrayList<>();
            teamLore.add(gray(Msg.INFO_TEAM_CLICK));
            teamLore.add(Component.empty());
            for (ArenaInfo.TeamSetting setting : ArenaInfo.teamSettings(team)) {
                teamLore.add(GuiText.line(setting.labelText(viewer).colorIfAbsent(NamedTextColor.GRAY),
                        Component.text(": ", NamedTextColor.GRAY), ArenaInfo.tickText(viewer, setting.set())));
            }
            ItemStack teamItem = ItemBuilder.of(TeamColor.wool(team.getColor()))
                    .name(GuiText.bold(Component.text(team.getName(), team.textColor())))
                    .lore(teamLore).build();
            inv.setItem(teamSlot + i * 2, teamItem);
            slotToTeam.put(teamSlot + i * 2, team);
        }

        if (totalPages > 1) {
            if (page > 0) {
                inv.setItem(34, ItemBuilder.of(Material.ARROW).name(gray(Msg.INFO_PREV_PAGE)).build());
            }
            if (page < totalPages - 1) {
                inv.setItem(35, ItemBuilder.of(Material.ARROW).name(gray(Msg.INFO_NEXT_PAGE)).build());
            }
        }

        int diamond = ArenaInfo.generatorCount(arena, GeneratorType.DIAMOND);
        int emerald = ArenaInfo.generatorCount(arena, GeneratorType.EMERALD);

        inv.setItem(39, createItem(Material.DIAMOND, head(Msg.INFO_DIAMOND_GENERATORS), field(Msg.INFO_COUNT, plain(diamond))));
        inv.setItem(41, createItem(Material.EMERALD, head(Msg.INFO_EMERALD_GENERATORS), field(Msg.INFO_COUNT, plain(emerald))));

        if (isAdvanced) {
            int advSlot = 46;

            List<Component> gamerulesLore = new ArrayList<>();
            ArenaInfo.gamerules(arena.getGamerules()).forEach((name, value) ->
                    gamerulesLore.add(GuiText.line(ArenaInfo.ruleLabel(viewer, name).colorIfAbsent(NamedTextColor.GRAY),
                            Component.text(": ", NamedTextColor.GRAY), ArenaInfo.bool(viewer, value))));
            inv.setItem(advSlot++, createItem(Material.JIGSAW, head(Msg.INFO_GAMERULES), gamerulesLore));

            List<Component> rpLore = new ArrayList<>();
            if (arena.getResourcePackUrl() != null) {
                rpLore.add(field(Msg.INFO_URL, plain(arena.getResourcePackUrl())));
                if (arena.getResourcePackHash() != null) {
                    rpLore.add(field(Msg.INFO_HASH, plain(arena.getResourcePackHash())));
                }
            } else {
                rpLore.add(ArenaInfo.notSet(viewer));
            }
            inv.setItem(advSlot++, createItem(Material.MUSIC_DISC_13, head(Msg.INFO_RESOURCE_PACK), rpLore));

            List<Component> shopGuiLore = new ArrayList<>();
            shopGuiLore.add(field(Msg.INFO_SHOP, ArenaInfo.value(viewer, arena.getShopGuiId())));
            shopGuiLore.add(field(Msg.INFO_UPGRADES, ArenaInfo.value(viewer, arena.getUpgradeGuiId())));
            inv.setItem(advSlot++, createItem(Material.CHEST, head(Msg.INFO_GU_IS), shopGuiLore));

            List<Component> genLore = new ArrayList<>();
            GeneratorLeveling leveling = arena.getGeneratorsLeveling();
            genLore.add(field(Msg.INFO_CONFIG, ArenaInfo.value(viewer, leveling != null ? leveling.getId() : null)));
            inv.setItem(advSlot++, createItem(Material.HOPPER, head(Msg.INFO_GENERATOR_LEVELING), genLore));
        }

        boolean canEnable = arena.canBeEnabled();
        RenderContext hint = RenderContext.of(viewer).withText("arena", arena.getArenaName());
        inv.setItem(49, createItem(
                canEnable ? Material.GREEN_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                canEnable ? GuiText.bold(GuiText.line(ArenaInfo.tickText(viewer, true), Component.text(" "),
                        text(Msg.INFO_READY_SHORT).colorIfAbsent(NamedTextColor.GREEN)))
                        : GuiText.bold(GuiText.line(ArenaInfo.tickText(viewer, false), Component.text(" "),
                        text(Msg.INFO_NOT_READY_SHORT).colorIfAbsent(NamedTextColor.RED))),
                canEnable ? ArenaInfo.text(viewer, Msg.INFO_READY_HINT, hint).colorIfAbsent(NamedTextColor.GREEN)
                        : text(Msg.INFO_NOT_READY_HINT).colorIfAbsent(NamedTextColor.RED)));
    }

    private int addItem(int slot, Material material, Component name, Component... loreLines) {
        if (slot >= 54) return slot;
        inv.setItem(slot, createItem(material, name, List.of(loreLines)));
        return slot + 1;
    }

    private void fillBorder() {
        Material border = Material.BLACK_STAINED_GLASS_PANE;
        for (int i = 0; i < 9; i++) inv.setItem(i, new ItemStack(border));
        for (int row = 1; row < 6; row++) {
            inv.setItem(row * 9, new ItemStack(border));
            inv.setItem(row * 9 + 8, new ItemStack(border));
        }
        inv.setItem(45, new ItemStack(border));
        inv.setItem(53, new ItemStack(border));
    }

    private ItemStack createItem(Material material, Component name, Component... loreLines) {
        return ItemBuilder.of(material).name(name).lore(loreLines).build();
    }

    private ItemStack createItem(Material material, Component name, List<Component> lore) {
        return ItemBuilder.of(material).name(name).lore(lore).build();
    }

    private Component text(MessageKey key) {
        return ArenaInfo.text(viewer, key);
    }

    private Component value(Component value) {
        return field(Msg.INFO_VALUE, value);
    }

    public Team getTeam(int slot) {
        return slotToTeam.get(slot);
    }

    public IArena getArena() {
        return arena;
    }

    public Player getViewer() {
        return viewer;
    }

    public int getPage() {
        return page;
    }

    public int getTotalPages() {
        return (int) Math.ceil(arena.getTeams().size() / (double) TEAMS_PER_PAGE);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }
}
