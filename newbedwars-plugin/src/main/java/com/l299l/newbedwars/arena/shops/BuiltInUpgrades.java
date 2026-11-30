package com.l299l.newbedwars.arena.shops;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.text.TextParser;
import net.kyori.adventure.title.Title;
import org.bukkit.enchantments.Enchantment;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.generators.Generator;
import com.l299l.newbedwars.arena.team.Team;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;

final class BuiltInUpgrades {
    private BuiltInUpgrades() {}

    static UpgradeHandler protection() {
        return new UpgradeHandler() {
            @Override
            public void apply(Player player, Team team, int level) {
                ItemStack[] armor = player.getInventory().getArmorContents();
                for (ItemStack piece : armor) {
                    if (piece != null && piece.getType() != Material.AIR) {
                        ItemMeta meta = piece.getItemMeta();
                        if (meta != null) {
                            if (level > 0) meta.addEnchant(Enchantment.PROTECTION, level, true);
                            piece.setItemMeta(meta);
                        }
                    }
                }
                player.getInventory().setArmorContents(armor);
            }
        };
    }

    static UpgradeHandler sharpness() {
        return new UpgradeHandler() {
            @Override
            public void apply(Player player, Team team, int level) {
                for (int i = 0; i < 36; i++) {
                    ItemStack item = player.getInventory().getItem(i);
                    if (item != null && item.getType().name().endsWith("_SWORD")) {
                        ItemMeta meta = item.getItemMeta();
                        if (meta != null) {
                            meta.addEnchant(Enchantment.SHARPNESS, level, true);
                            item.setItemMeta(meta);
                        }
                        player.getInventory().setItem(i, item);
                    }
                }
            }

            @Override
            public boolean reapplyOnRespawn() {
                return true;
            }
        };
    }

    static UpgradeHandler haste() {
        return new UpgradeHandler() {
            @Override
            public void apply(Player player, Team team, int level) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, Integer.MAX_VALUE, level - 1, true, false));
            }

            @Override
            public boolean reapplyOnRespawn() {
                return true;
            }
        };
    }

    static UpgradeHandler forge() {
        return new UpgradeHandler() {
            @Override
            public void onPurchase(TeamUpgrades upgrades, Team team, int newLevel) {
                Generator gen = team.getGenerator();

                if (gen != null) gen.upgrade(newLevel + 1);
            }
        };
    }

    static UpgradeHandler healPool() {
        return new UpgradeHandler() {
            @Override
            public void onPurchase(TeamUpgrades upgrades, Team team, int newLevel) {
                upgrades.startHealPool();
            }
        };
    }

    static UpgradeHandler alarmTrap() {
        return new UpgradeHandler() {
            @Override
            public boolean isTrap() {
                return true;
            }

            @Override
            public void trigger(Player enemy, Team team, IArena arena) {
                String enemyName = enemy.getName();
                for (Player ally : team.getPlayers()) {
                    ally.showTitle(Title.title(
                            TextParser.parse(NewBedwars.plugin.getMessages().getMsg(ally, Msg.ALARM_TRAP_TITLE)),
                            NewBedwars.plugin.getMessages().render(ally, Msg.ALARM_TRAP_SUBTITLE,
                                    RenderContext.about(ally, enemy).withText("player", enemyName)),
                            Title.Times.times(Duration.ofMillis(500),
                                    Duration.ofSeconds(3), Duration.ofSeconds(1))));
                }
                for (Player ally : team.getPlayers()) {
                    NewBedwars.plugin.getMessages().send(ally, Msg.ALARM_TRAP_TRIGGERED, RenderContext.of(ally).withText("team", team.getDisplayName()));
                }
            }
        };
    }

    static UpgradeHandler blindTrap() {
        return new UpgradeHandler() {
            @Override
            public boolean isTrap() {
                return true;
            }

            @Override
            public void trigger(Player enemy, Team team, IArena arena) {
                enemy.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 120, 0, true, false));
                enemy.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 120, 1, true, false));
            }
        };
    }

    static UpgradeHandler miningFatigueTrap() {
        return new UpgradeHandler() {
            @Override
            public boolean isTrap() {
                return true;
            }

            @Override
            public void trigger(Player enemy, Team team, IArena arena) {
                enemy.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, 200, 2, true, false));
            }
        };
    }
}
