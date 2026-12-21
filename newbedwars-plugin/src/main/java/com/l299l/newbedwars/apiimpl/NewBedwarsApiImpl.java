package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.party.PartyService;
import com.l299l.newbedwars.api.party.PartyProvider;
import com.l299l.newbedwars.api.group.GroupResult;
import com.l299l.newbedwars.parties.PartyLookup;
import org.bukkit.Material;
import java.util.Locale;
import com.l299l.newbedwars.api.bossbar.BossBarService;
import com.l299l.newbedwars.api.chat.ChatService;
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
import com.l299l.newbedwars.apiimpl.adapter.ApiRegistrations.Kind;
import com.l299l.newbedwars.apiimpl.adapter.AddonGuard;
import com.l299l.newbedwars.utils.MainThread;
import com.l299l.newbedwars.utils.SafeRead;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.CustomLogic;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.api.command.AddonCommand;
import com.l299l.newbedwars.api.edit.ArenaEditor;
import com.l299l.newbedwars.api.registry.ArmorTierDefinition;
import com.l299l.newbedwars.api.command.CommandContext;
import com.l299l.newbedwars.api.registry.PhaseActionContext;
import com.l299l.newbedwars.api.registry.PhaseActionHandler;
import com.l299l.newbedwars.arena.phases.Phase;
import com.l299l.newbedwars.arena.phases.PhaseActionRun;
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
import org.bukkit.inventory.ItemStack;

import com.l299l.newbedwars.api.view.ArenaGroupView;
import com.l299l.newbedwars.apiimpl.view.ApiArenaGroup;
import com.l299l.newbedwars.arena.group.ArenaGroup;
import com.l299l.newbedwars.arena.group.ArenaGroupManager;

import com.l299l.newbedwars.api.view.LeaderboardEntry;
import com.l299l.newbedwars.api.view.PlayerStatsView;
import com.l299l.newbedwars.api.view.ExtraData;
import com.l299l.newbedwars.api.maintenance.MaintenanceResult;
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
    private final ApiScoreboards scoreboards = new ApiScoreboards(registrations);
    private final ApiBossBars bossBars = new ApiBossBars(registrations);
    private final ApiText text = new ApiText(registrations, messages);
    private final ApiNametags nametags = new ApiNametags(registrations);
    private final ApiBelowNames belowNames = new ApiBelowNames(registrations);
    private final ApiChat chat = new ApiChat();
    private final ApiParties parties = new ApiParties();
    private final ApiPlayerData playerData = new ApiPlayerData();
    private final ApiStatsAdmin statsAdmin = new ApiStatsAdmin();

    @Override
    public String getVersion() {
        return NewBedwars.plugin.getPluginMeta().getVersion();
    }

    @Override
    public Collection<ArenaView> getArenas() {
        Collection<ArenaView> result = new ArrayList<>();
        for (IArena arena : SafeRead.copy(ArenaRegistry.all())) result.add(new ApiArena(arena));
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
        for (IArena arena : SafeRead.copy(ArenaRegistry.all())) {
            if (arena.isPlayerInArena(player) || SafeRead.retry(() -> arena.getSpectators().contains(player), false)) {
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
        return SafeRead.copy(network.getRemoteArenas().all());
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
        MainThread.require("requestNetworkJoin");
        NetworkManager network = lobby();
        return network != null && player != null && network.requestJoinByName(player, target);
    }

    @Override
    public boolean requestNetworkRejoin(Player player) {
        MainThread.require("requestNetworkRejoin");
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
    public ChatService getChat() {
        return chat;
    }

    @Override
    public PartyService getParties() {
        return parties;
    }

    @Override
    public void registerPartyProvider(Plugin owner, PartyProvider provider) {
        MainThread.require("registerPartyProvider");
        if (owner == null || provider == null) throw new IllegalArgumentException("owner and provider are needed");
        registrations.release(owner, Kind.PARTY_PROVIDER, "");
        registrations.add(owner, Kind.PARTY_PROVIDER, "", PartyLookup.register(owner, provider));
    }

    @Override
    public boolean unregisterPartyProvider(Plugin owner) {
        MainThread.require("unregisterPartyProvider");
        return registrations.release(owner, Kind.PARTY_PROVIDER, "");
    }

    @Override
    public GroupResult createGroup(String name, Material item) {
        MainThread.require("createGroup");
        return ApiGroups.create(name, item);
    }

    @Override
    public GroupResult deleteGroup(String name) {
        MainThread.require("deleteGroup");
        return ApiGroups.delete(name);
    }

    @Override
    public GroupResult addArenaToGroup(String group, String arena) {
        MainThread.require("addArenaToGroup");
        return ApiGroups.addArena(group, arena);
    }

    @Override
    public GroupResult removeArenaFromGroup(String group, String arena) {
        MainThread.require("removeArenaFromGroup");
        return ApiGroups.removeArena(group, arena);
    }

    @Override
    public boolean setLanguage(Player player, String code) {
        MainThread.require("setLanguage");
        PlayerManager players = NewBedwars.plugin.getPlayerManager();
        if (player == null || players == null || !Languages.exists(code)) return false;
        players.updatePlayerLanguage(player.getName(), code.toLowerCase(Locale.ROOT));
        players.save();
        return true;
    }

    @Override
    public List<String> getLanguages() {
        return Languages.codes();
    }

    @Override
    public Optional<NetworkArenaView> getNetworkArena(String server, String name) {
        if (server == null || name == null) return Optional.empty();
        return getNetworkArenas().stream()
                .filter(a -> a.getServer().equalsIgnoreCase(server) && a.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    @Override
    public boolean openShop(Player player) {
        return ApiShops.openShop(player);
    }

    @Override
    public boolean openUpgrades(Player player) {
        return ApiShops.openUpgrades(player);
    }

    @Override
    public Optional<String> getShopItemName(ItemStack item) {
        return ApiShops.itemName(item);
    }

    @Override
    public Optional<ItemStack> createShopItem(String name, Player viewer) {
        return ApiShops.create(name, viewer);
    }

    @Override
    public boolean giveShopItem(Player player, String name, int amount) {
        return ApiShops.give(player, name, amount);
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
            for (ArenaGroup g : SafeRead.copy(groups.getGroups())) result.add(new ApiArenaGroup(g));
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
        MainThread.require("edit");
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
        MainThread.require("registerPhaseAction");
        BiConsumer<IArena, String> action = (arena, argument) ->
                AddonGuard.run(owner, "phase action " + ApiRegistrations.normalize(name), () -> handler.execute(phaseContext(arena, argument)));
        PhaseActionRegistry.register(name, action);
        registrations.add(owner, Kind.PHASE_ACTION, name, () -> PhaseActionRegistry.unregister(name, action));
    }

    private static PhaseActionContext phaseContext(IArena arena, String argument) {
        Phase phase = PhaseActionRun.phase();
        List<String> args = argument.isEmpty() ? List.of() : List.of(argument.split(":", -1));
        return new PhaseActionContext(new ApiArena(arena), argument, args, phase == null ? null : ApiPhases.info(phase),
                PhaseActionRun.forced());
    }

    @Override
    public boolean unregisterPhaseAction(Plugin owner, String name) {
        MainThread.require("unregisterPhaseAction");
        return registrations.release(owner, Kind.PHASE_ACTION, name);
    }

    @Override
    public void registerCommand(Plugin owner, AddonCommand command, CommandContext context, CommandContext... more) {
        MainThread.require("registerCommand");
        ApiSubCommand subCommand = new ApiSubCommand(owner, command);
        MainCommand main = NewBedwars.plugin.getMainCommand();
        MainCommand.Context[] contexts = new MainCommand.Context[1 + (more == null ? 0 : more.length)];
        contexts[0] = toInternal(context);
        for (int i = 1; i < contexts.length; i++) contexts[i] = toInternal(more[i - 1]);
        main.register(subCommand, contexts);
        registrations.add(owner, Kind.COMMAND, subCommand.getName(), () -> main.unregister(subCommand));
    }

    @Override
    public boolean unregisterCommand(Plugin owner, String name) {
        MainThread.require("unregisterCommand");
        return registrations.release(owner, Kind.COMMAND, name);
    }

    static MainCommand.Context toInternal(CommandContext context) {
        if (context == null) throw new IllegalArgumentException("null command context");
        return MainCommand.Context.valueOf(context.name());
    }

    @Override
    public void registerShopLogic(Plugin owner, String key, ShopLogic logic) {
        MainThread.require("registerShopLogic");
        Supplier<CustomLogic> supplier = () -> new ApiShopLogic(owner, key, logic);
        CustomLogicRegistry.register(key, supplier);
        registrations.add(owner, Kind.SHOP_LOGIC, key, () -> CustomLogicRegistry.unregister(key, supplier));
    }

    @Override
    public boolean unregisterShopLogic(Plugin owner, String key) {
        MainThread.require("unregisterShopLogic");
        return registrations.release(owner, Kind.SHOP_LOGIC, key);
    }

    @Override
    public void registerArmorTier(Plugin owner, ArmorTierDefinition tier) {
        MainThread.require("registerArmorTier");
        ArmorTier registered = ArmorTier.register(tier.name(), tier.rank(), tier.boots(), tier.leggings(),
                tier.chestplate(), tier.helmet());
        registrations.add(owner, Kind.ARMOR_TIER, tier.name(), () -> ArmorTier.unregister(registered));
    }

    @Override
    public boolean unregisterArmorTier(Plugin owner, String name) {
        MainThread.require("unregisterArmorTier");
        return registrations.release(owner, Kind.ARMOR_TIER, name);
    }

    @Override
    public void registerUpgrade(Plugin owner, UpgradeDefinition upgrade) {
        MainThread.require("registerUpgrade");
        if (upgrade.getEffect() == null && upgrade.getTrap() == null) {
            throw new IllegalArgumentException("an upgrade needs an effect or a trap");
        }
        Upgrade registered = Upgrade.register(upgrade.getName(), upgrade.getMaxLevel(), new ApiUpgradeHandler(owner, upgrade), upgrade.getPrices());
        registrations.add(owner, Kind.UPGRADE, upgrade.getName(), () -> Upgrade.unregister(registered));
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
    public boolean unregisterUpgrade(Plugin owner, String name) {
        MainThread.require("unregisterUpgrade");
        return registrations.release(owner, Kind.UPGRADE, name);
    }

    @Override
    public Optional<ArenaView> getSetupArena(Player player) {
        for (IArena arena : SafeRead.copy(ArenaRegistry.all())) {
            if (arena.getPlayersOnSetup().contains(player.getUniqueId())) return Optional.of(new ApiArena(arena));
        }
        return Optional.empty();
    }

    @Override
    public Map<Player, ArenaView> getSetupPlayers() {
        Map<Player, ArenaView> result = new LinkedHashMap<>();
        for (IArena arena : SafeRead.copy(ArenaRegistry.all())) {
            ApiArena view = new ApiArena(arena);
            for (Player player : view.getSetupPlayers()) result.put(player, view);
        }
        return result;
    }

    @Override
    public boolean registerShopItem(Plugin owner, ShopItem item, Map<String, ItemTexts> texts) {
        MainThread.require("registerShopItem");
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
        MainThread.require("addStat");
        if (player == null) throw new IllegalArgumentException("player is null");
        PlayerStats delta = ApiStats.delta(stat, amount);
        PlayerManager pm = NewBedwars.plugin.getPlayerManager();
        DataManager data = NewBedwars.plugin.getDataManager();
        boolean sql = data != null && data.getPlayerDataSql() != null;
        String known = name == null || name.isBlank() ? pm.nameOf(player) : name;
        if (!sql || Bukkit.getPlayer(player) != null || pm.getAllStats().containsKey(player)) {
            if (sql) pm.mergeStats(player, known, delta);
            else pm.addStat(player, known, delta);
        }
        if (data != null) {
            data.recordGameResult(player, known, delta);
            data.savePlayerStats();
        }
    }

    @Override
    public ExtraData getPlayerData(Plugin owner, Player player) {
        return playerData.of(owner, player);
    }

    @Override
    public CompletableFuture<ExtraData> loadPlayerData(Plugin owner, UUID player) {
        return playerData.load(owner, player);
    }

    @Override
    public CompletableFuture<MaintenanceResult> setStat(UUID player, String stat, long value, String actor) {
        return statsAdmin.set(player, stat, value, actor);
    }

    @Override
    public CompletableFuture<MaintenanceResult> resetStats(UUID player, String actor) {
        return statsAdmin.reset(player, actor);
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

    @Override
    public JoinResult join(Player player, ArenaView arena) {
        MainThread.require("join");
        if (player == null) throw new IllegalArgumentException("player is null");
        return ArenaJoinService.joinAsAddon(player, local(arena));
    }

    @Override
    public JoinResult spectate(Player player, ArenaView arena) {
        MainThread.require("spectate");
        if (player == null) throw new IllegalArgumentException("player is null");
        return ArenaJoinService.spectate(player, local(arena));
    }

    @Override
    public boolean leave(Player player) {
        MainThread.require("leave");
        if (player == null) return false;
        IArena arena = arenaOf(player);
        if (arena == null) return false;
        arena.leave(player, LeaveReason.COMMAND);
        return true;
    }

    @Override
    public boolean sendToLobby(Player player) {
        MainThread.require("sendToLobby");
        if (player == null) return false;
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
        MainThread.require("registerMessages");
        String lang = language == null ? null : Languages.resolve(language);
        if (lang == null) throw new IllegalArgumentException("unknown language " + language + " (use "
                + String.join(", ", Languages.codes()) + ")");
        messages.register(owner, lang, texts);
        if (!registrations.has(owner, Kind.MESSAGES, lang)) {
            registrations.add(owner, Kind.MESSAGES, lang, () -> messages.release(owner, lang));
        }
    }

    @Override
    public boolean unregisterMessages(Plugin owner, String language) {
        MainThread.require("unregisterMessages");
        String lang = language == null ? null : Languages.resolve(language);
        return lang != null && registrations.release(owner, Kind.MESSAGES, lang);
    }

    @Override
    public void unregisterAll(Plugin owner) {
        MainThread.require("unregisterAll");
        release(owner);
    }

    private void release(Plugin owner) {
        registrations.releaseAll(owner);
        for (IArena arena : ArenaRegistry.all()) arena.releaseStatsOptOut(owner);
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        release(event.getPlugin());
    }
}
