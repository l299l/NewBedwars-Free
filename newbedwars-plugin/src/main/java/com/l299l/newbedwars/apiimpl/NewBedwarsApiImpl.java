package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.bossbar.BossBarService;
import com.l299l.newbedwars.api.display.BelowNameService;
import com.l299l.newbedwars.api.display.NametagService;
import com.l299l.newbedwars.api.events.LeaveReason;
import com.l299l.newbedwars.api.events.PlayerSendToLobbyEvent;
import com.l299l.newbedwars.api.game.ArenaCommandMode;
import com.l299l.newbedwars.api.game.GameControl;
import com.l299l.newbedwars.api.game.JoinResult;
import com.l299l.newbedwars.api.maintenance.ArenaMaintenance;
import com.l299l.newbedwars.api.mode.ModeService;
import com.l299l.newbedwars.api.scoreboard.ScoreboardService;
import com.l299l.newbedwars.api.shop.ShopEditor;
import com.l299l.newbedwars.api.tablist.TablistService;
import com.l299l.newbedwars.api.text.TextPlaceholder;
import com.l299l.newbedwars.api.text.TextService;
import com.l299l.newbedwars.api.view.NetworkArenaView;
import com.l299l.newbedwars.api.view.NetworkMode;
import com.l299l.newbedwars.api.view.PartyView;
import com.l299l.newbedwars.apiimpl.view.ApiParty;
import com.l299l.newbedwars.apiimpl.view.ApiPlayerStats;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.apiimpl.view.ApiArena;
import com.l299l.newbedwars.apiimpl.edit.ApiEditor;
import com.l299l.newbedwars.apiimpl.adapter.ApiShopLogic;
import com.l299l.newbedwars.apiimpl.adapter.ApiUpgradeHandler;
import com.l299l.newbedwars.apiimpl.adapter.ApiSubCommand;
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.command.AddonCommand;
import com.l299l.newbedwars.api.edit.ArenaEditor;
import com.l299l.newbedwars.api.registry.ArmorTierDefinition;
import com.l299l.newbedwars.api.command.CommandContext;
import com.l299l.newbedwars.api.registry.PhaseActionHandler;
import com.l299l.newbedwars.api.registry.ShopLogic;
import com.l299l.newbedwars.api.registry.UpgradeDefinition;
import com.l299l.newbedwars.arena.join.ArenaJoinService;
import com.l299l.newbedwars.arena.phases.PhaseActionRegistry;
import com.l299l.newbedwars.arena.player.inventory.ArmorTier;
import com.l299l.newbedwars.arena.shops.Upgrade;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.CustomLogicRegistry;
import com.l299l.newbedwars.commands.ArenaCommandFilter;
import com.l299l.newbedwars.commands.bedwars.MainCommand;
import com.l299l.newbedwars.config.Languages;
import com.l299l.newbedwars.config.MessageChannel;
import com.l299l.newbedwars.config.properties.Properties;
import com.l299l.newbedwars.config.data.DataManager;
import com.l299l.newbedwars.network.NetworkManager;
import com.l299l.newbedwars.parties.Party;
import com.l299l.newbedwars.parties.PartyManager;
import com.l299l.newbedwars.player.LobbyService;
import com.l299l.newbedwars.player.PlayerManager;
import com.l299l.newbedwars.player.PlayerProfile;
import com.l299l.newbedwars.player.PlayerStats;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextOut;
import com.l299l.newbedwars.text.TextRenderer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import com.l299l.newbedwars.api.view.ArenaView;
import com.l299l.newbedwars.api.NewBedwarsAPI;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.api.shop.ItemTexts;
import com.l299l.newbedwars.api.shop.ShopItem;
import com.l299l.newbedwars.api.shop.ShopResult;
import com.l299l.newbedwars.arena.shops.editor.ShopEditService;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.l299l.newbedwars.api.view.ArenaGroupView;
import com.l299l.newbedwars.apiimpl.view.ApiArenaGroup;
import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.arena.group.ArenaGroupManager;

import com.l299l.newbedwars.api.view.LeaderboardEntry;
import com.l299l.newbedwars.api.view.PlayerStatsView;
import com.l299l.newbedwars.api.view.StatType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class NewBedwarsApiImpl implements NewBedwarsAPI, Listener {
    private final ApiRegistrations registrations = new ApiRegistrations();
    private final ApiMaintenance maintenance = new ApiMaintenance();
    private final ApiStats stats = ApiStats.create();
    private final ApiGameControl gameControl = new ApiGameControl();
    private final ApiShopEditor shopEditor = new ApiShopEditor();
    private final ApiModeService modeService = new ApiModeService();
    private final ApiMessages messages = new ApiMessages();
    private final ApiTablists tablists = new ApiTablists(registrations);
    private final ApiPlaceholders placeholders = new ApiPlaceholders(registrations);
    private final ApiScoreboards scoreboards = new ApiScoreboards();
    private final ApiBossBars bossBars = new ApiBossBars(registrations);
    private final ApiText text = new ApiText(registrations, messages);
    private final ApiNametags nametags = new ApiNametags(registrations);
    private final ApiBelowNames belowNames = new ApiBelowNames(registrations);

    @Override
    public String getVersion() {
        return NewBedwars.plugin.getPluginMeta().getVersion();
    }

    @Override
    public Collection<ArenaView> getArenas() {
        Collection<ArenaView> result = new ArrayList<>();
        for (IArena arena : ArenaRegistry.all()) result.add(new ApiArena(arena));
        return result;
    }

    @Override
    public Optional<ArenaView> getArena(String name) {
        IArena arena = ArenaRegistry.byName(name);
        return arena == null ? Optional.empty() : Optional.of(new ApiArena(arena));
    }

    @Override
    public Optional<ArenaView> getArena(World world) {
        IArena arena = ArenaRegistry.byWorld(world);
        return arena == null ? Optional.empty() : Optional.of(new ApiArena(arena));
    }

    @Override
    public Optional<ArenaView> getArena(Player player) {
        for (IArena arena : ArenaRegistry.all()) {
            if (arena.isPlayerInArena(player) || arena.getSpectators().contains(player)) {
                return Optional.of(new ApiArena(arena));
            }
        }
        return Optional.empty();
    }

    @Override
    public ArenaCommandMode getArenaCommandMode() {
        return Properties.ArenaCommandsMode;
    }

    @Override
    public List<String> getArenaCommands() {
        return List.copyOf(Properties.ArenaCommands);
    }

    @Override
    public boolean isCommandBlocked(Player player, String commandLine) {
        return ArenaCommandFilter.isBlocked(player, commandLine);
    }

    @Override
    public NetworkMode getNetworkMode() {
        return NetworkManager.mode();
    }

    @Override
    public Collection<NetworkArenaView> getNetworkArenas() {
        NetworkManager network = NetworkManager.get();
        if (network == null) return List.of();
        return List.copyOf(network.getRemoteArenas().all());
    }

    @Override
    public Optional<String> getServerId() {
        NetworkManager network = NetworkManager.get();
        return network == null ? Optional.empty() : Optional.of(network.getServerId());
    }

    private static NetworkManager lobby() {
        NetworkManager network = NetworkManager.get();
        return network != null && NetworkManager.isLobby() ? network : null;
    }

    @Override
    public boolean requestNetworkJoin(Player player, String target) {
        NetworkManager network = lobby();
        return network != null && player != null && network.requestJoinByName(player, target);
    }

    @Override
    public boolean requestNetworkRejoin(Player player) {
        NetworkManager network = lobby();
        return network != null && player != null && network.requestRejoin(player);
    }

    @Override
    public Optional<NetworkArenaView> getNetworkRejoin(Player player) {
        NetworkManager network = lobby();
        if (network == null || player == null) return Optional.empty();
        return Optional.ofNullable(network.findRejoin(player));
    }

    @Override
    public PlayerStatsView getStats(String playerName) {
        PlayerStats s = playerName == null || NewBedwars.plugin.getPlayerManager() == null
                ? null : NewBedwars.plugin.getPlayerManager().getStats(playerName);
        return new ApiPlayerStats(s == null ? PlayerStats.empty() : s);
    }

    @Override
    public GameControl getGameControl() {
        return gameControl;
    }

    @Override
    public ShopEditor getShop() {
        return shopEditor;
    }

    @Override
    public ModeService getModes() {
        return modeService;
    }

    @Override
    public TablistService getTablists() {
        return tablists;
    }

    @Override
    public ScoreboardService getScoreboards() {
        return scoreboards;
    }

    @Override
    public BossBarService getBossBars() {
        return bossBars;
    }

    @Override
    public TextService getText() {
        return text;
    }

    @Override
    public NametagService getNametags() {
        return nametags;
    }

    @Override
    public BelowNameService getBelowNames() {
        return belowNames;
    }

    @Override
    public void registerPlaceholder(Plugin owner, String name, TextPlaceholder placeholder) {
        placeholders.register(owner, name, placeholder);
    }

    @Override
    public CompletableFuture<List<LeaderboardEntry>> getLeaderboard(StatType stat, int limit) {
        return stats.leaderboard(stat, limit);
    }

    @Override
    public CompletableFuture<Optional<PlayerStatsView>> loadStats(String playerName) {
        return stats.load(playerName);
    }

    @Override
    public CompletableFuture<List<String>> findPlayers(String prefix, int limit) {
        return stats.find(prefix, limit);
    }

    @Override
    public Collection<ArenaGroupView> getGroups() {
        Collection<ArenaGroupView> result = new ArrayList<>();
        ArenaGroupManager groups = ArenaGroupManager.get();
        if (groups != null) {
            for (ArenaGroup g : groups.getGroups()) result.add(new ApiArenaGroup(g));
        }
        return result;
    }

    @Override
    public Optional<ArenaGroupView> getGroup(String name) {
        ArenaGroup g = ArenaGroupManager.lookup(name);
        return g == null ? Optional.empty() : Optional.of(new ApiArenaGroup(g));
    }

    @Override
    public ArenaEditor edit(ArenaView arena) {
        IArena internal = ArenaRegistry.byName(arena.getName());
        if (internal == null) throw new IllegalArgumentException("arena " + arena.getName() + " does not exist (any more)");
        return new ApiEditor(internal);
    }

    @Override
    public ArenaMaintenance getMaintenance() {
        return maintenance;
    }

    @Override
    public void registerPhaseAction(Plugin owner, String name, PhaseActionHandler handler) {
        PhaseActionRegistry.register(name, (arena, argument) -> handler.execute(new ApiArena(arena), argument));
        registrations.add(owner, () -> PhaseActionRegistry.unregister(name));
    }

    @Override
    public void registerCommand(Plugin owner, AddonCommand command, CommandContext context, CommandContext... more) {
        ApiSubCommand subCommand = new ApiSubCommand(command);
        MainCommand main = NewBedwars.plugin.getMainCommand();
        MainCommand.Context[] contexts = new MainCommand.Context[1 + (more == null ? 0 : more.length)];
        contexts[0] = toInternal(context);
        for (int i = 1; i < contexts.length; i++) contexts[i] = toInternal(more[i - 1]);
        main.register(subCommand, contexts);
        registrations.add(owner, () -> main.unregister(subCommand));
    }

    @SuppressWarnings("deprecation")
    static MainCommand.Context toInternal(CommandContext context) {
        if (context == null) throw new IllegalArgumentException("null command context");
        if (context == CommandContext.SETUP_BUILDING) return MainCommand.Context.SETUP_AUTOMATIC;
        return MainCommand.Context.valueOf(context.name());
    }

    @Override
    public void registerShopLogic(Plugin owner, String key, ShopLogic logic) {
        CustomLogicRegistry.register(key, () -> new ApiShopLogic(logic));
        registrations.add(owner, () -> CustomLogicRegistry.unregister(key));
    }

    @Override
    public void registerArmorTier(Plugin owner, ArmorTierDefinition tier) {
        ArmorTier registered = ArmorTier.register(tier.name(), tier.rank(), tier.boots(), tier.leggings(),
                tier.chestplate(), tier.helmet());
        registrations.add(owner, () -> ArmorTier.unregister(registered));
    }

    @Override
    public void registerUpgrade(Plugin owner, UpgradeDefinition upgrade) {
        if (upgrade.getEffect() == null && upgrade.getTrap() == null) {
            throw new IllegalArgumentException("an upgrade needs an effect or a trap");
        }
        Upgrade registered = Upgrade.register(upgrade.getName(), upgrade.getMaxLevel(), new ApiUpgradeHandler(upgrade), upgrade.getPrices());
        registrations.add(owner, () -> Upgrade.unregister(registered));
        if (NewBedwars.plugin.getDataManager() != null) NewBedwars.plugin.getDataManager().getUpgradePricing().addMissing(registered);
        var items = NewBedwars.plugin.getCustomItemManager();
        if (items.getCustomItem(upgrade.getName()) == null) {
            items.createCustomUpdateItem(upgrade.getName(), upgrade.getIcon());
            var data = NewBedwars.plugin.getDataManager();
            if (data != null) {
                data.getItemsDataManager().save();
                data.getGuiDataManager().rebuild();
                NewBedwars.plugin.getGuiManager().refresh();
            }
        }
    }

    @Override
    public Optional<ArenaView> getSetupArena(Player player) {
        for (IArena arena : ArenaRegistry.all()) {
            if (arena.getPlayersOnSetup().contains(player.getUniqueId())) return Optional.of(new ApiArena(arena));
        }
        return Optional.empty();
    }

    @Override
    public Map<Player, ArenaView> getSetupPlayers() {
        Map<Player, ArenaView> result = new LinkedHashMap<>();
        for (IArena arena : ArenaRegistry.all()) {
            ApiArena view = new ApiArena(arena);
            for (Player player : view.getSetupPlayers()) result.put(player, view);
        }
        return result;
    }

    @Override
    public boolean registerShopItem(Plugin owner, ShopItem item, Map<String, ItemTexts> texts) {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("registerShopItem must be called on the server thread");
        if (item == null) throw new IllegalArgumentException("item is null");
        if (ShopEditService.itemExists(item.name())) return false;
        ShopResult result = ShopEditService.saveItem(item);
        if (!result.isSuccess()) throw new IllegalArgumentException(item.name() + ": " + result.code() + " " + result.detail());
        if (texts != null && !texts.isEmpty()) {
            ShopResult saved = ShopEditService.saveTexts(item.name(), texts);
            if (!saved.isSuccess()) {
                ShopEditService.deleteItem(item.name());
                throw new IllegalArgumentException(item.name() + ": " + saved.code() + " " + saved.detail());
            }
        }
        return true;
    }

    @Override
    public PlayerStatsView getStats(UUID player) {
        PlayerStats s = player == null || NewBedwars.plugin.getPlayerManager() == null
                ? null : NewBedwars.plugin.getPlayerManager().getStats(player);
        return new ApiPlayerStats(s == null ? PlayerStats.empty() : s);
    }

    @Override
    public CompletableFuture<Optional<PlayerStatsView>> loadStats(UUID player) {
        return stats.load(player);
    }

    @Override
    public void addStat(UUID player, String name, StatType stat, int amount) {
        if (player == null) throw new IllegalArgumentException("player is null");
        PlayerStats delta = ApiStats.delta(stat, amount);
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("addStat must be called on the server thread");
        PlayerManager pm = NewBedwars.plugin.getPlayerManager();
        DataManager data = NewBedwars.plugin.getDataManager();
        boolean sql = data != null && data.getPlayerDataSql() != null;
        String known = name == null || name.isBlank() ? pm.nameOf(player) : name;
        if (!sql || Bukkit.getPlayer(player) != null || pm.getAllStats().containsKey(player)) {
            pm.mergeStats(player, known, delta);
        }
        if (data != null) {
            data.recordGameResult(player, known, delta);
            data.savePlayerStats();
        }
    }

    private static IArena arenaOf(Player player) {
        for (IArena arena : ArenaRegistry.all()) {
            if (arena.isPlayerInArena(player) || arena.getSpectators().contains(player)) return arena;
        }
        return null;
    }

    private static IArena local(ArenaView view) {
        IArena arena = view == null ? null : ArenaRegistry.byName(view.getName());
        if (arena == null) throw new IllegalArgumentException("the arena does not exist on this server");
        return arena;
    }

    private static void requireMainThread(String method) {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException(method + " must be called on the server thread");
    }

    @Override
    public JoinResult join(Player player, ArenaView arena) {
        if (player == null) throw new IllegalArgumentException("player is null");
        requireMainThread("join");
        return ArenaJoinService.joinAsAddon(player, local(arena));
    }

    @Override
    public JoinResult spectate(Player player, ArenaView arena) {
        if (player == null) throw new IllegalArgumentException("player is null");
        requireMainThread("spectate");
        return ArenaJoinService.spectate(player, local(arena));
    }

    @Override
    public boolean leave(Player player) {
        if (player == null) return false;
        requireMainThread("leave");
        IArena arena = arenaOf(player);
        if (arena == null) return false;
        arena.leave(player, LeaveReason.COMMAND);
        return true;
    }

    @Override
    public boolean sendToLobby(Player player) {
        if (player == null) return false;
        requireMainThread("sendToLobby");
        if (leave(player)) return true;
        return LobbyService.sendToLobby(player,
                PlayerSendToLobbyEvent.Reason.ADDON);
    }

    @Override
    public Optional<PartyView> getParty(Player player) {
        PartyManager pm = NewBedwars.plugin.getPartyManager();
        if (player == null || pm == null) return Optional.empty();
        Party party = pm.getParty(player);
        return party == null ? Optional.empty() : Optional.of(new ApiParty(pm, party));
    }

    private static String languageOf(Player player) {
        PlayerManager pm = NewBedwars.plugin.getPlayerManager();
        PlayerProfile profile = player == null || pm == null ? null : pm.getPlayer(player.getUniqueId());
        return profile == null || profile.language() == null ? Languages.defaultCode() : profile.language();
    }

    @Override
    public String getLanguage(Player player) {
        return languageOf(player);
    }

    @Override
    public String getMessage(Player player, String key) {
        if (key == null) return "";
        String language = languageOf(player);
        String addon = messages.find(language, key);
        if (addon != null) {
            return TextOut.legacy(TextRenderer.render(
                    MessageChannel.parse(addon).body(),
                    RenderContext.of(player)));
        }
        return NewBedwars.plugin.getMessages().getMsg(language, key);
    }

    @Override
    public void registerMessages(Plugin owner, String language, Map<String, String> texts) {
        String lang = language == null ? null : Languages.resolve(language);
        if (lang == null) throw new IllegalArgumentException("unknown language " + language + " (use "
                + String.join(", ", Languages.codes()) + ")");
        messages.register(owner, lang, texts);
        registrations.add(owner, () -> messages.release(owner));
    }

    @Override
    public void unregisterAll(Plugin owner) {
        registrations.releaseAll(owner);
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        registrations.releaseAll(event.getPlugin());
    }
}
