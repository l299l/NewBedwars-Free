package com.l299l.newbedwars.events.gameplay;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.ArenaRegistry;
import com.l299l.newbedwars.utils.TeamColor;
import com.l299l.newbedwars.apiimpl.ApiEvents;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.BuildRules;
import com.l299l.newbedwars.arena.GameStatus;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.shops.customitems.CustomItem;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.LogicType;
import com.l299l.newbedwars.arena.shops.customitems.customitemlogic.logics.SilverfishLogic;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.*;
import com.l299l.newbedwars.arena.player.GamePlayer;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.config.properties.Properties;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import com.l299l.newbedwars.arena.setup.DecoUtils;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.DragonFireball;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Silverfish;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

import static com.l299l.newbedwars.events.gameplay.GameplayUtil.*;

public class BlockListener implements Listener {
    private final NewBedwars plugin;

    public BlockListener(NewBedwars plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void playerPlaceBlockEvent(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        IArena arena = ArenaRegistry.byWorld(p.getWorld());
        if (arena == null) return;
        if (ConnectionListener.isOutsider(arena, p)) {
            e.setCancelled(true);
            return;
        }
        if (!arena.isPlayerInArena(p) || arena.status() != GameStatus.playing) return;
        if (BuildRules.isProtected(arena, e.getBlock().getLocation())) {
            e.setCancelled(true);
            return;
        }
        Block placed = e.getBlock();
        arena.addPlacedBlock(placed.getLocation());

        CustomItem heldCustom = findCustomItem(p.getInventory().getItemInMainHand());
        if (heldCustom != null && heldCustom.getEvent().getType() == LogicType.BLAST_PROTECTION) {
            arena.addBlastProtBlock(placed.getLocation());
        }

        if (placed.getType() == Material.TNT) {
            placed.setType(Material.AIR, false);
            arena.removeBlastProtBlock(placed.getLocation());
            TNTPrimed tnt = placed.getWorld().spawn(placed.getLocation().add(0.5, 0, 0.5), TNTPrimed.class);
            tnt.setFuseTicks(60);
            tnt.setSource(p);
        }
    }

    @EventHandler
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {
        Player p = e.getPlayer();
        IArena arena = ArenaRegistry.byWorld(p.getWorld());
        if (arena == null) return;
        if (ConnectionListener.isOutsider(arena, p)) {
            e.setCancelled(true);
            return;
        }
        if (arena.status() != GameStatus.playing) return;
        if (!arena.isPlayerInArena(p) || arena.getSpectators().contains(p)) return;
        Block target = e.getBlock().getRelative(e.getBlockFace());
        if (BuildRules.isProtected(arena, target.getLocation())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void playerBreakBlockEvent(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (ArenaRegistry.byWorld(p.getWorld()) != null) {
            IArena arena = ArenaRegistry.byWorld(p.getWorld());
            if (ConnectionListener.isOutsider(arena, p)) {
                e.setCancelled(true);
                return;
            }
            if (arena.isPlayerInArena(p) && (arena.status() == GameStatus.playing)) {
                if (TeamColor.kindOf(e.getBlock().getType()) == TeamColor.Kind.BED) {
                    Team team = arena.getTeamByBed(e.getBlock().getLocation());
                    if (team != null) {
                        Team playerTeam = arena.getTeam(p);
                        if (playerTeam != null && playerTeam.equals(team)) {
                            e.setCancelled(true);
                            return;
                        }
                        if (!team.isBedDestroyed()) {
                                e.setCancelled(true);
                                if (!ApiEvents.bedBreak(arena, team, p)) return;
                                Block block = e.getBlock();
                                block.setType(Material.AIR, false);
                                for (BlockFace face : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST,
                                        BlockFace.SOUTH, BlockFace.WEST}) {
                                    Block relative = block.getRelative(face);
                                    if (TeamColor.kindOf(relative.getType()) == TeamColor.Kind.BED) {
                                        relative.setType(Material.AIR, false);
                                        break;
                                    }
                                }
                                team.getTeamBed().destroy();
                                GamePlayer breakerGp = arena.getPlayer(p.getUniqueId());
                                if (breakerGp != null) {
                                    breakerGp.addBedBroken();
                                }
                                arena.broadcast(Msg.BED_DESTROYED, viewer -> RenderContext.about(viewer, p).with("team", team.coloredName()).with("destroyer", arena.coloredName(p)));
                                for (Player member : team.getPlayers()) {
                                    RenderContext titleCtx = RenderContext.of(member);
                                    member.showTitle(Title.title(
                                            plugin.getMessages().render(member, Msg.BED_DESTROYED_TITLE, titleCtx),
                                            plugin.getMessages().render(member, Msg.BED_DESTROYED_SUBTITLE, titleCtx),
                                            Title.Times.times(Duration.ofMillis(500),
                                                    Duration.ofSeconds(2), Duration.ofMillis(500))));
                                }
                        } else {
                            e.setCancelled(true);
                        }
                    } else {
                        e.setCancelled(true);
                    }
                } else if (!arena.isPlacedBlock(e.getBlock().getLocation())) {
                    e.setCancelled(true);
                } else {
                    arena.removeBlastProtBlock(e.getBlock().getLocation());
                    TeamColor.Kind brokenKind = TeamColor.kindOf(e.getBlock().getType());
                    CustomItem blockItem = brokenKind == null ? null : plugin.getCustomItemManager().getTeamBlockItem(brokenKind);
                    if (blockItem != null) {
                        e.setDropItems(false);
                        ItemStack single = blockItem.getItem(p);
                        single.setAmount(1);
                        Map<Integer, ItemStack> leftover = p.getInventory().addItem(single);
                        for (ItemStack drop : leftover.values()) {
                            p.getWorld().dropItem(p.getLocation(), drop);
                        }
                    } else if (brokenKind == TeamColor.Kind.WOOL) {
                        e.setDropItems(false);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onEntityChangeBlock(EntityChangeBlockEvent e) {
        if (e.getEntity() instanceof EnderDragon
                && Properties.DragonIndestructibleBlocks
                .contains(e.getBlock().getType())) {
            e.setCancelled(true);
        }

        if (e.getEntity() instanceof Silverfish
                && SilverfishLogic.activeSilverfish.contains(e.getEntity().getUniqueId())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onExplosion(EntityExplodeEvent e) {
        if (e.getEntity() instanceof DragonFireball) {
            e.blockList().removeIf(block ->
                    Properties.DragonIndestructibleBlocks
                            .contains(block.getType()));
            return;
        }
        if (e.getEntity() instanceof EnderDragon) {
            e.blockList().removeIf(block ->
                    Properties.DragonIndestructibleBlocks
                            .contains(block.getType())
                            || TeamColor.kindOf(block.getType()) == TeamColor.Kind.BED);
            return;
        }
        IArena arena = ArenaRegistry.byWorld(e.getEntity().getWorld());
        if (arena == null || arena.status() != GameStatus.playing) return;
        e.blockList().removeIf(block -> {
            Location loc = block.getLocation();
            if (!arena.isPlacedBlock(loc)) return true;
            if (arena.isBlastProtBlock(loc)) return true;
            return arena.isBlastProtBlock(loc.clone().add(0, 1, 0));
        });

        Player itemOwner = explosionItemOwner(e.getEntity(), arena);
        e.blockList().removeIf(block -> {
            TeamColor.Kind kind = TeamColor.kindOf(block.getType());
            if (kind == null || kind == TeamColor.Kind.BED) return false;
            arena.removeBlastProtBlock(block.getLocation());
            ItemStack drop = explosionDrop(block.getType(), kind, itemOwner);
            block.setType(Material.AIR, false);
            if (drop != null) {
                block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), drop);
            }
            return true;
        });
    }

    private Player explosionItemOwner(Entity exploded, IArena arena) {
        Object source = null;
        if (exploded instanceof TNTPrimed tnt) source = tnt.getSource();
        else if (exploded instanceof Projectile projectile) source = projectile.getShooter();
        if (source instanceof Player p && arena.isPlayerInArena(p)) return p;
        return arena.getPlayers().stream().map(Bukkit::getPlayer).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private ItemStack explosionDrop(Material type, TeamColor.Kind kind, Player itemOwner) {
        CustomItem shopItem = plugin.getCustomItemManager().getTeamBlockItem(kind);
        if (shopItem == null || itemOwner == null) return null;
        return shopItem.getItem(itemOwner, 1).withType(type);
    }

    @EventHandler
    public void onArenaEntitiesLoad(EntitiesLoadEvent e) {
        if (ArenaRegistry.byWorld(e.getWorld()) == null) return;
        for (Entity entity : e.getEntities()) {
            if (entity.isPersistent() && DecoUtils.isSetupMarker(entity)) entity.remove();
        }
    }
}
