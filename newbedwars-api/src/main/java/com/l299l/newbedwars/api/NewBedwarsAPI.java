package com.l299l.newbedwars.api;

import com.l299l.newbedwars.api.maintenance.MaintenanceResult;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.api.bossbar.BossBarService;
import com.l299l.newbedwars.api.chat.ChatService;
import com.l299l.newbedwars.api.display.BelowNameService;
import com.l299l.newbedwars.api.display.NametagService;
import com.l299l.newbedwars.api.mode.ModeService;
import com.l299l.newbedwars.api.scoreboard.ScoreboardService;
import com.l299l.newbedwars.api.tablist.TablistService;
import com.l299l.newbedwars.api.text.TextService;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.view.GamePlayerView;
import com.l299l.newbedwars.api.view.NetworkArenaView;
import com.l299l.newbedwars.api.view.NetworkMode;
import com.l299l.newbedwars.api.view.PlayerStatsView;
import com.l299l.newbedwars.api.view.StatType;
import com.l299l.newbedwars.api.view.LeaderboardEntry;
import java.util.concurrent.CompletableFuture;
import java.util.List;
import com.l299l.newbedwars.api.events.NetworkJoinRequestEvent;
import com.l299l.newbedwars.api.view.ArenaGroupView;
import com.l299l.newbedwars.api.view.ArenaState;
import com.l299l.newbedwars.api.edit.ArenaEditor;
import com.l299l.newbedwars.api.maintenance.ArenaMaintenance;
import com.l299l.newbedwars.api.game.ArenaCommandMode;
import com.l299l.newbedwars.api.game.GameControl;
import com.l299l.newbedwars.api.shop.ItemTexts;
import com.l299l.newbedwars.api.shop.ShopEditor;
import com.l299l.newbedwars.api.shop.ShopItem;
import com.l299l.newbedwars.api.shop.ShopOptions;
import com.l299l.newbedwars.api.command.AddonCommand;
import com.l299l.newbedwars.api.command.CommandContext;
import com.l299l.newbedwars.api.registry.UpgradeDefinition;
import com.l299l.newbedwars.api.registry.ArmorTierDefinition;
import com.l299l.newbedwars.api.registry.PhaseActionHandler;
import com.l299l.newbedwars.api.registry.ShopLogic;
import com.l299l.newbedwars.api.group.GroupResult;
import com.l299l.newbedwars.api.party.PartyProvider;
import com.l299l.newbedwars.api.party.PartyService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.l299l.newbedwars.api.game.JoinResult;
import com.l299l.newbedwars.api.view.PartyView;

/**
 * Entry point for addons. Get it with {@link #get()} (or from Bukkit's {@code ServicesManager}) after
 * NewBedwars has enabled; add {@code NewBedwars} to {@code depend}/{@code softdepend} in your plugin.yml.
 * <p>
 * The {@code com.l299l.newbedwars.api} package and its subpackages are the stable contract. The plugin's
 * other classes can change in any update.
 * <p>
 * <b>Registration contract.</b> Every {@code register*} method follows one rule: a key that is already taken
 * (by NewBedwars or another addon, or by the same addon) throws {@link IllegalArgumentException} before anything
 * was changed. Keys are compared ignoring case and surrounding whitespace. Everything an addon registers is removed
 * when that addon is disabled or {@link #unregisterAll} is called, and only what that addon registered is removed:
 * if the key was freed and registered again by someone else in the meantime, the other entry stays. Each
 * {@code unregister*} method removes one entry of the owner and returns {@code false} when the owner has no such
 * entry. Registrations survive {@code /bw reload}; addons are told about a reload by
 * {@link com.l299l.newbedwars.api.events.NewBedwarsReloadEvent}.
 * <p>
 * <b>Callbacks.</b> When NewBedwars calls code of an addon (phase actions, shop logic, commands, upgrade effects
 * and traps, placeholders) and it throws a {@link RuntimeException} or a {@link LinkageError} (for example
 * {@link NoSuchMethodError} of an addon built for an older API), the error is caught, logged once as a warning with
 * the addon's name, and NewBedwars carries on: the other phase actions still run, a shop logic that failed counts as
 * not used. Fix the addon, don't rely on the catch.
 * <p>
 * <b>Threads.</b> Every method that changes something (join, leave, spectate, send to lobby, add stat, edit, every
 * {@code register*}, {@code unregister*} and the display services' setters) must be called on the server main
 * thread and throws {@link IllegalStateException} from another thread. Methods that only read (the arena, group,
 * party, language, message and network lookups, and everything the views return) are safe from any thread: they
 * never throw because of the thread and return copies, but the result may be momentarily stale. Methods that return
 * a {@link CompletableFuture} can be called from any thread and complete as their documentation says. Events are
 * always fired on the main thread.
 * <p>
 * <b>Null rules.</b> Every parameter and return value of this API is non-null unless it is annotated
 * {@link Nullable}. Lookups by name or id return an {@link Optional}. Getters of views and events whose value can
 * be missing (a spawn that is not set, a killer that is not a player) are {@link Nullable}. Collections, maps and
 * arrays that are returned are never {@code null}; they are snapshots or copies, so changing them does not change
 * NewBedwars.
 */
public interface NewBedwarsAPI {
    /**
     * Returns the API instance.
     *
     * @throws IllegalStateException when NewBedwars is not enabled
     */
    static @NotNull NewBedwarsAPI get() {
        NewBedwarsAPI api = Bukkit.getServicesManager().load(NewBedwarsAPI.class);
        if (api == null) throw new IllegalStateException("NewBedwars is not enabled");
        return api;
    }

    /** The plugin version, for example {@code 3.0.0}. */
    @NotNull String getVersion();

    /**
     * The version of this addon API: a number that goes up by one in every NewBedwars release that adds
     * something to the API ({@code 1} = 2.8-beta, {@code 2} = 2.9-beta, {@code 3} = 3.0.0). Check it to find out whether a method, event or field
     * exists on the running server, instead of parsing {@link #getVersion()}. It is read from the running
     * plugin, not copied into your addon when it is compiled.
     * <p>
     * NewBedwars older than 2.8-beta does not have this method; calling it there throws
     * {@link NoSuchMethodError}.
     *
     * @return {@code 1} or higher
     * @since 2.8-beta
     */
    default int getApiVersion() {
        return 3;
    }

    @NotNull Collection<ArenaView> getArenas();

    @NotNull Optional<ArenaView> getArena(@NotNull String name);

    @NotNull Optional<ArenaView> getArena(@NotNull World world);

    /** The arena the player plays or spectates in. */
    @NotNull Optional<ArenaView> getArena(@NotNull Player player);

    /**
     * Whether the player is playing a game right now: they are a living player of an arena in the {@code PLAYING}
     * state, not waiting in the lobby, not a spectator, not waiting to respawn. For anti-cheat and similar plugins
     * that need to know whether to check a player. {@code false} for {@code null}. Safe from any thread.
     *
     * @since 3.0.0
     */
    default boolean isInGame(@Nullable Player player) {
        if (player == null) return false;
        return getArena(player).map(arena -> arena.getState() == ArenaState.PLAYING
                && arena.getGamePlayer(player.getUniqueId())
                .map(gamePlayer -> gamePlayer.getState() == GamePlayerView.State.ALIVE).orElse(false)).orElse(false);
    }

    /** All arena groups (maps that are voted between), read-only. */
    @NotNull Collection<ArenaGroupView> getGroups();

    /** Case-insensitive. */
    @NotNull Optional<ArenaGroupView> getGroup(@NotNull String name);

    /** How this server takes part in a Velocity network. */
    @NotNull NetworkMode getNetworkMode();

    /**
     * Arenas of all game servers, as last reported by the proxy. Filled on {@code LOBBY} and {@code GAME}
     * servers, empty on {@link NetworkMode#NONE}.
     */
    @NotNull Collection<NetworkArenaView> getNetworkArenas();

    /** This server's name in the proxy, empty on {@link NetworkMode#NONE}. */
    @NotNull Optional<String> getServerId();

    /**
     * LOBBY servers: asks the proxy to send {@code player} (and their party, if they are its admin) to a game.
     * {@code target} is an arena name, a group (or name pattern / team size), or null for any arena; the same
     * checks as {@code /bw join} apply and the player gets the same messages.
     *
     * @return false when this is not a lobby server, a check failed, a {@link NetworkJoinRequestEvent} listener
     *         cancelled it, or the proxy can't be reached
     */
    boolean requestNetworkJoin(@NotNull Player player, @Nullable String target);

    /** LOBBY servers: sends {@code player} back to the game they left, like {@code /bw rejoin}. */
    boolean requestNetworkRejoin(@NotNull Player player);

    /** LOBBY servers: the network arena {@code player} can still rejoin, if any. */
    @NotNull Optional<NetworkArenaView> getNetworkRejoin(@NotNull Player player);

    /**
     * Stats of a player this server has loaded, i.e. who is online or joined since the server started. Other
     * players get all zeros; use {@link #loadStats(String)} for them. With MySQL storage the values are
     * network-wide.
     */
    @NotNull PlayerStatsView getStats(@NotNull String playerName);

    /**
     * The best players by one statistic, best first, ties sorted by name. Offline players are included.
     * <p>
     * Can be called from any thread. With MySQL storage the future completes on a database thread, so switch to
     * the server thread before using Bukkit.
     *
     * @param limit clamped to 1..100
     * @since 2.7-beta
     */
    @NotNull CompletableFuture<List<LeaderboardEntry>> getLeaderboard(@NotNull StatType stat, int limit);

    /**
     * Stats of any player who ever played, online or not. Empty when the player has none. Threading as in
     * {@link #getLeaderboard(StatType, int)}.
     *
     * @since 2.7-beta
     */
    @NotNull CompletableFuture<Optional<PlayerStatsView>> loadStats(@NotNull String playerName);

    /**
     * Names of players with stats that start with {@code prefix}, case-insensitive and sorted. Threading as in
     * {@link #getLeaderboard(StatType, int)}.
     *
     * @param limit clamped to 1..100
     * @since 2.7-beta
     */
    @NotNull CompletableFuture<List<String>> findPlayers(@NotNull String prefix, int limit);

    /**
     * {@link #getStats(String)} by UUID, which still works after a player changed their name.
     *
     * @since 2.8-beta
     */
    @NotNull PlayerStatsView getStats(@NotNull UUID player);

    /**
     * {@link #loadStats(String)} by UUID. Threading as in {@link #getLeaderboard(StatType, int)}.
     *
     * @since 2.8-beta
     */
    @NotNull CompletableFuture<Optional<PlayerStatsView>> loadStats(@NotNull UUID player);

    /**
     * Adds to a statistic of a player, e.g. a win for an addon game mode. It is saved like the stats of a game:
     * to {@code playerStats.json}, or to MySQL (then it is network-wide and shows up in the leaderboards).
     * {@link StatType#GAMES_PLAYED} can be raised too; it is not changed by the other types.
     * Call it on the server thread.
     *
     * @param name   the player's current name, kept for leaderboards and name lookups
     * @param amount 1 or more; stats can't be lowered
     * @throws IllegalArgumentException for a null player or stat, or an amount below 1
     * @throws IllegalStateException    when not called on the server thread
     * @since 2.8-beta
     */
    void addStat(@NotNull UUID player, @NotNull String name, @NotNull StatType stat, int amount);

    /**
     * Joins the waiting lobby of an arena like {@code /bw join <arena>}: a party leader brings their party,
     * a player who left a running game of this arena rejoins it. The {@code newbedwars.bw.join} permission is
     * not checked, so addons can decide who may join. The player gets the usual chat messages.
     * Call it on the server thread.
     *
     * @since 2.8-beta
     */
    @NotNull JoinResult join(@NotNull Player player, @NotNull ArenaView arena);

    /**
     * Spectates a running game like {@code /bw spectate <arena>}, without checking the
     * {@code newbedwars.bw.spectate} permission. A player who plays in another arena can't spectate
     * ({@link JoinResult#FAILED}). Call it on the server thread.
     *
     * @since 2.8-beta
     */
    @NotNull JoinResult spectate(@NotNull Player player, @NotNull ArenaView arena);

    /**
     * Takes a player out of the arena they play, wait or spectate in, like {@code /bw lobby} in a game, and sends
     * them to the lobby. During a running game the player can rejoin if rejoining is allowed.
     * Call it on the server thread.
     *
     * @return {@code false} when the player is not in an arena
     * @since 2.8-beta
     */
    boolean leave(@NotNull Player player);

    /**
     * Sends a player to the lobby. A player in an arena leaves it first ({@link #leave(Player)}); otherwise
     * {@link com.l299l.newbedwars.api.events.PlayerSendToLobbyEvent} is fired with
     * {@link com.l299l.newbedwars.api.events.PlayerSendToLobbyEvent.Reason#ADDON}. Call it on the server thread.
     *
     * @return {@code false} when there is no lobby or the teleport was cancelled
     * @since 2.8-beta
     */
    boolean sendToLobby(@NotNull Player player);

    /**
     * The party of a player on this server. In network mode this is the copy the proxy sends.
     *
     * @since 2.8-beta
     */
    @NotNull Optional<PartyView> getParty(@NotNull Player player);

    /**
     * The code of the language a player chose with {@code /lang}: {@code en}, {@code pl}, {@code de},
     * {@code es}, {@code fr} or {@code ru}.
     *
     * @since 2.8-beta
     */
    @NotNull String getLanguage(@NotNull Player player);

    /**
     * A message in the player's language: a message an addon registered with {@link #registerMessages}, or
     * one of NewBedwars' language files. A missing translation falls back to English; an unknown key gives
     * an empty string. {@code &} color codes are already translated.
     *
     * @since 2.8-beta
     */
    @NotNull String getMessage(@NotNull Player player, @NotNull String key);

    /**
     * {@link #getMessage(Player, String)} with placeholders replaced, e.g. {@code Map.of("/player/", name)}.
     *
     * @since 2.8-beta
     */
    default @NotNull String getMessage(@NotNull Player player, @NotNull String key, @Nullable Map<String, String> replacements) {
        String message = getMessage(player, key);
        if (replacements != null) {
            for (Map.Entry<String, String> e : replacements.entrySet()) {
                message = message.replace(e.getKey(), e.getValue());
            }
        }
        return message;
    }

    /**
     * Adds messages for {@link #getMessage(Player, String)} in one language. Register English ({@code en})
     * at least, since the other languages fall back to it. Calling it again for the same language replaces that
     * language's messages. Addon messages win over NewBedwars messages with the same key, so prefix your keys
     * (e.g. {@code MyAddon-Welcome}). They are removed when {@code owner} is disabled.
     *
     * @param language {@code en}, {@code pl}, {@code de}, {@code es}, {@code fr} or {@code ru}
     * @throws IllegalArgumentException for an unknown language
     * @since 2.8-beta
     */
    void registerMessages(@NotNull Plugin owner, @NotNull String language, @NotNull Map<String, String> messages);

    /**
     * Changes the setup of an arena.
     *
     * @throws IllegalStateException    when the arena is not {@link ArenaState#WAITING}
     * @throws IllegalArgumentException when the arena no longer exists
     */
    @NotNull ArenaEditor edit(@NotNull ArenaView arena);

    /** Enables, disables, backs up, restores, exports, imports, copies, resets and deletes arenas. */
    @NotNull ArenaMaintenance getMaintenance();

    /**
     * Start, stop, skip a phase or broadcast in a game, like {@code /bw game}.
     *
     * @since 2.7-beta
     */
    @NotNull GameControl getGameControl();

    /**
     * Reads and changes shop items, their texts and shop GUIs, like the web panel's shop editor.
     *
     * @since 2.7-beta
     */
    @NotNull ShopEditor getShop();

    /**
     * Game modes and phase lists from {@code modes.yml}, and applying a mode to an arena.
     *
     * @since 2.8-beta
     */
    @NotNull ModeService getModes();

    /**
     * The custom tab list: layouts, your own placeholders and per-player layouts.
     *
     * @since 2.8-beta
     */
    @NotNull TablistService getTablists();

    /**
     * The sidebar scoreboards: which exist, per-player overrides, hiding and refreshing.
     *
     * @since 2.8-beta
     */
    @NotNull ScoreboardService getScoreboards();

    /**
     * The boss bars of {@code bossBars.yml} and boss bars shown by addons.
     *
     * @since 2.8-beta
     */
    @NotNull BossBarService getBossBars();

    /**
     * Text parsing and rendering, your own placeholders and addon messages with components.
     *
     * @since 2.9-beta
     */
    @NotNull TextService getText();

    /**
     * Name tags above players: addon prefixes and suffixes that win over {@code tablists.yml}.
     *
     * @since 2.9-beta
     */
    @NotNull NametagService getNametags();

    /**
     * The text below player names ({@code BelowName} of {@code tablists.yml}).
     *
     * @since 2.9-beta
     */
    @NotNull BelowNameService getBelowNames();

    /**
     * Chat routing of players in arenas.
     *
     * @since 3.0.0
     */
    @NotNull ChatService getChat();

    /**
     * Opens the item shop of the player's team, like clicking the shop NPC. {@code ShopOpenEvent} fires first and
     * can cancel it. Server thread only.
     *
     * @return {@code true} when the menu opened; {@code false} when the player is not alive in a running
     *         ({@code PLAYING}) arena, has no team or no shop is set up for the team, or when an addon cancelled
     *         the {@code ShopOpenEvent}
     * @since 3.0.0
     */
    boolean openShop(@NotNull Player player);

    /**
     * Opens the team upgrade shop of the player's team. Same rules as {@link #openShop(Player)}.
     *
     * @since 3.0.0
     */
    boolean openUpgrades(@NotNull Player player);

    /**
     * The name in items.yml of a shop item (NewBedwars' own or registered by an addon) that this stack is,
     * read from the item's data tag; empty for any other stack, {@code null} or air. Safe from any thread.
     *
     * @since 3.0.0
     */
    @NotNull Optional<String> getShopItemName(@Nullable ItemStack item);

    /**
     * Builds one stack of the shop item {@code name} (items.yml, case-insensitive) as {@code viewer} would get it
     * from the shop: texts in their language, team-colored blocks in their team's color (a viewer without a team
     * gets the plain item), {@code ShopItemStackEvent} with use {@code GIVEN} fired. Nothing is given or paid. Main
     * thread only.
     *
     * @return empty when there is no shop item with that name
     * @since 3.0.0
     */
    @NotNull Optional<ItemStack> createShopItem(@NotNull String name, @NotNull Player viewer);

    /**
     * Gives {@code player} {@code amount} of the shop item {@code name} like a purchase does, but free: what does
     * not fit in the inventory drops at their feet. Needs {@code amount} 1 or more. Server thread only.
     *
     * @return {@code false} when there is no shop item with that name or {@code amount} is below 1
     * @since 3.0.0
     */
    boolean giveShopItem(@NotNull Player player, @NotNull String name, int amount);

    /**
     * The {@code ArenaCommands.Mode} setting: how commands are restricted for players in arenas.
     *
     * @since 2.9-beta
     */
    @NotNull ArenaCommandMode getArenaCommandMode();

    /**
     * The {@code ArenaCommands.Commands} setting: lowercase command names without a slash. Unmodifiable.
     *
     * @since 2.9-beta
     */
    @NotNull List<String> getArenaCommands();

    /**
     * Whether NewBedwars would block {@code commandLine} (with or without the leading slash) for {@code player}.
     * Uses the same rules as the listener: the player must be in an arena (player or spectator, not in setup,
     * not restarting) and not have {@code newbedwars.bw.admin} or {@code newbedwars.commands.bypass}; the command
     * and its aliases are matched against the list, and NewBedwars' own commands are never blocked.
     * False for players outside arenas. Surrounding whitespace is trimmed. A {@code null} {@code commandLine}
     * returns false; a {@code null} {@code player} throws {@link NullPointerException}. Safe from any thread.
     *
     * @since 2.9-beta
     */
    boolean isCommandBlocked(@NotNull Player player, @Nullable String commandLine);

    /**
     * The arena {@code player} is setting up in setup mode.
     *
     * @since 2.7-beta
     */
    @NotNull Optional<ArenaView> getSetupArena(@NotNull Player player);

    /**
     * Everyone in setup mode right now, with the arena they are setting up.
     *
     * @since 2.7-beta
     */
    @NotNull Map<Player, ArenaView> getSetupPlayers();

    /**
     * Adds an action that admins can use in the {@code GamePhases} of config.yml, as {@code NAME} or
     * {@code NAME:argument}. The handler runs on the server thread when the phase that lists it starts (the previous phase's time ran out or an admin skipped to it).
     */
    void registerPhaseAction(@NotNull Plugin owner, @NotNull String name, @NotNull PhaseActionHandler handler);

    /** Adds a {@code /bw} subcommand in one context. */
    default void registerCommand(@NotNull Plugin owner, @NotNull AddonCommand command, @NotNull CommandContext context) {
        registerCommand(owner, command, context, new CommandContext[0]);
    }

    /**
     * Adds one {@code /bw} subcommand in several contexts, e.g. {@code LOBBY, GAME, CONSOLE}. It is the same
     * command object everywhere; {@code arena} in {@link AddonCommand#perform} is {@code null} outside arenas.
     *
     * @throws IllegalArgumentException when a subcommand with the same name already exists in one of these
     *                                  places. {@code LOBBY} and {@code LOBBY_ADMIN} count as one place, so do
     *                                  {@code GAME} and {@code GAME_ADMIN}, and all {@code SETUP_*} contexts.
     * @since 2.7-beta
     */
    void registerCommand(@NotNull Plugin owner, @NotNull AddonCommand command, @NotNull CommandContext context, @NotNull CommandContext... more);

    /** Adds shop item logic. Admins use {@code key} as {@code itemLogic} in items.yml. */
    void registerShopLogic(@NotNull Plugin owner, @NotNull String key, @NotNull ShopLogic logic);

    /** Adds an armor tier that shop items with {@code onBuyEvent: GIVE_ARMOR} can give. */
    void registerArmorTier(@NotNull Plugin owner, @NotNull ArmorTierDefinition tier);

    /**
     * Adds a team upgrade or trap. Its shop icon item, named like the upgrade, is added to items.yml when it
     * doesn't exist yet.
     */
    void registerUpgrade(@NotNull Plugin owner, @NotNull UpgradeDefinition upgrade);

    /**
     * Adds a shop item to items.yml unless an item with that name already exists. An existing item is never
     * changed, since the server owner may have edited it, and the item stays when the addon is disabled.
     * <p>
     * Register the {@link ShopLogic} it uses first. To be sold, the item still has to be put into a shop GUI.
     * Call it on the server thread, e.g. in {@code onEnable}.
     *
     * @param texts display texts per language code (see {@link ShopOptions#languages()}), or {@code null} to use
     *              the item name
     * @return {@code true} when the item was added, {@code false} when an item with that name already exists
     * @throws IllegalArgumentException when a value of {@code item} or {@code texts} is not valid (same rules as
     *                                  {@link ShopEditor#saveItem})
     * @throws IllegalStateException    when not called on the server thread
     * @since 2.7-beta
     */
    boolean registerShopItem(@NotNull Plugin owner, @NotNull ShopItem item, @Nullable Map<String, ItemTexts> texts);

    /** {@link #registerShopItem(Plugin, ShopItem, Map)} without texts. */
    default boolean registerShopItem(@NotNull Plugin owner, @NotNull ShopItem item) {
        return registerShopItem(owner, item, null);
    }

    /**
     * Removes a phase action {@code owner} registered with {@link #registerPhaseAction}.
     *
     * @return {@code false} when {@code owner} didn't register that action
     * @since 3.0.0
     */
    boolean unregisterPhaseAction(@NotNull Plugin owner, @NotNull String name);

    /**
     * Removes a shop logic {@code owner} registered with {@link #registerShopLogic}.
     *
     * @return {@code false} when {@code owner} didn't register that key
     * @since 3.0.0
     */
    boolean unregisterShopLogic(@NotNull Plugin owner, @NotNull String key);

    /**
     * Removes a {@code /bw} subcommand {@code owner} registered with {@link #registerCommand}, in all its contexts.
     *
     * @param name the command's {@link AddonCommand#getName() name}
     * @return {@code false} when {@code owner} didn't register that command
     * @since 3.0.0
     */
    boolean unregisterCommand(@NotNull Plugin owner, @NotNull String name);

    /**
     * Removes an upgrade or trap {@code owner} registered with {@link #registerUpgrade}. Its shop item stays in
     * items.yml.
     *
     * @return {@code false} when {@code owner} didn't register that upgrade
     * @since 3.0.0
     */
    boolean unregisterUpgrade(@NotNull Plugin owner, @NotNull String name);

    /**
     * Removes an armor tier {@code owner} registered with {@link #registerArmorTier}.
     *
     * @return {@code false} when {@code owner} didn't register that tier
     * @since 3.0.0
     */
    boolean unregisterArmorTier(@NotNull Plugin owner, @NotNull String name);

    /**
     * Removes the messages {@code owner} registered with {@link #registerMessages} for one language.
     *
     * @return {@code false} when {@code owner} registered no messages for that language
     * @since 3.0.0
     */
    boolean unregisterMessages(@NotNull Plugin owner, @NotNull String language);

    /**
     * Creating and changing parties like {@code /party}. Always the same instance.
     *
     * @since 3.0.0
     */
    @NotNull PartyService getParties();

    /**
     * Makes an addon's parties count when players join arenas, see {@link PartyProvider}. Unlike other
     * {@code register*} methods this one never fails for a taken key: the provider registered last is the active
     * one, and when it is removed the one before it takes over. Registering again replaces the owner's provider.
     * Server thread only.
     *
     * @since 3.0.0
     */
    void registerPartyProvider(@NotNull Plugin owner, @NotNull PartyProvider provider);

    /**
     * Removes the party provider of {@code owner}.
     *
     * @return {@code false} when {@code owner} has none
     * @since 3.0.0
     */
    boolean unregisterPartyProvider(@NotNull Plugin owner);

    /**
     * Creates an arena group like {@code /bw group create}; it is saved. Server thread only.
     *
     * @param item icon of the group's maps in the vote menu, or {@code null} for the default
     * @since 3.0.0
     */
    @NotNull GroupResult createGroup(@NotNull String name, @Nullable Material item);

    /**
     * Deletes an arena group; its arenas stay. Server thread only.
     *
     * @since 3.0.0
     */
    @NotNull GroupResult deleteGroup(@NotNull String name);

    /**
     * Adds an arena to a group like {@code /bw group add}. On a network lobby server {@code arena} can name an arena
     * of a game server, as {@code arena} or {@code server:arena}. Server thread only.
     *
     * @since 3.0.0
     */
    @NotNull GroupResult addArenaToGroup(@NotNull String group, @NotNull String arena);

    /**
     * Removes an arena from a group. Server thread only.
     *
     * @since 3.0.0
     */
    @NotNull GroupResult removeArenaFromGroup(@NotNull String group, @NotNull String arena);

    /**
     * Changes the language of a player like {@code /bw lang} (without its cooldown and message) and saves it.
     * Server thread only.
     *
     * @param code one of {@link #getLanguages()}, any capitalization
     * @return {@code false} for an unknown code
     * @since 3.0.0
     */
    boolean setLanguage(@NotNull Player player, @NotNull String code);

    /**
     * The codes of the loaded language files. Safe from any thread.
     *
     * @return a copy
     * @since 3.0.0
     */
    @NotNull List<String> getLanguages();

    /**
     * One arena of {@link #getNetworkArenas()}; both names are compared ignoring case. Safe from any thread.
     *
     * @since 3.0.0
     */
    @NotNull Optional<NetworkArenaView> getNetworkArena(@NotNull String server, @NotNull String name);

    /**
     * Removes everything {@code owner} registered, including placeholders and the stats opt-out of
     * {@link ArenaView#setStatsRecorded}. Happens automatically when the plugin is disabled.
     */
    void unregisterAll(@NotNull Plugin owner);
    /**
     * Data an addon keeps on a player. Unlike the data of arenas it is stored with the player data (JSON file or
     * MySQL) and stays when the addon is disabled. Each addon has its own namespace, by plugin name.
     * <p>
     * Limits: keys are 1 to 64 characters and don't end with a space, a value is at most 64 KB (UTF-8), and an
     * addon keeps at most 256 keys per player. {@code set} throws {@link IllegalArgumentException} otherwise.
     * <p>
     * With MySQL the data arrives shortly after a player joins. Until then the getters return the defaults and
     * {@code set} and {@code remove} throw {@link IllegalStateException}; use {@link #loadPlayerData} to wait for it.
     *
     * @throws IllegalArgumentException when the player is not online
     * @since 3.0.0
     */
    @NotNull ExtraData getPlayerData(@NotNull Plugin owner, @NotNull Player player);

    /**
     * Like {@link #getPlayerData} for any player, also offline. Completes on the main thread once the data is
     * loaded; changes made to it are saved.
     *
     * @since 3.0.0
     */
    @NotNull CompletableFuture<ExtraData> loadPlayerData(@NotNull Plugin owner, @NotNull UUID player);

    /**
     * Sets one saved stat of a player. {@code stat} is one of {@code wins}, {@code losses}, {@code kills},
     * {@code deaths}, {@code final_kills}, {@code beds_broken}, {@code games_played}, {@code win_streak},
     * {@code best_win_streak}, {@code playtime_seconds}, {@code first_played}, {@code last_played}. Any thread;
     * completes on the main thread. An unknown stat or a negative or too large value gives
     * {@link MaintenanceResult.Code#INVALID_NAME}. {@code arena} of the result is the player's UUID.
     *
     * @param actor who did it, for the console log
     * @since 3.0.0
     */
    @NotNull CompletableFuture<MaintenanceResult> setStat(@NotNull UUID player, @NotNull String stat, long value,
                                                          @NotNull String actor);

    /**
     * Sets every saved stat of a player to 0; {@link MaintenanceResult.Code#NOT_FOUND} when there are none.
     * Otherwise like {@link #setStat}.
     *
     * @since 3.0.0
     */
    @NotNull CompletableFuture<MaintenanceResult> resetStats(@NotNull UUID player, @NotNull String actor);

}
