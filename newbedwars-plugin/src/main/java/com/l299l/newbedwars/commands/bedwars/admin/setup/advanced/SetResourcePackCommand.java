package com.l299l.newbedwars.commands.bedwars.admin.setup.advanced;

import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import org.bukkit.entity.Player;

import java.util.List;

public class SetResourcePackCommand extends BwCommand {
    private static final int SHA1_HEX_LENGTH = 40;

    @Override
    public String getName() {
        return "setResourcePack";
    }

    @Override
    public String getSyntax() {
        return "/bw setResourcePack <url|clear> [sha1hash]";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (args.length < 2) {
            usage(player);
            return;
        }
        String urlArg = args[1];
        if (urlArg.equalsIgnoreCase("clear")) {
            arena.setResourcePackUrl(null);
            arena.setResourcePackHash(null);
            player.sendMessage(msg.getMsg(player, Msg.RESOURCE_PACK_CLEARED));
            return;
        }
        if (args.length >= 3) {
            String hash = args[2];
            if (!isValidSha1Hex(hash)) {
                player.sendMessage(msg.getMsg(player, Msg.RESOURCE_PACK_HASH_INVALID));
                return;
            }
            arena.setResourcePackUrl(urlArg);
            arena.setResourcePackHash(hash);
        } else {
            arena.setResourcePackUrl(urlArg);
            arena.setResourcePackHash(null);
        }
        player.sendMessage(msg.getMsg(player, Msg.RESOURCE_PACK_SET));
    }

    private boolean isValidSha1Hex(String hash) {
        if (hash == null || hash.length() != SHA1_HEX_LENGTH) return false;
        return hash.matches("[0-9a-fA-F]+");
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) return List.of("clear");
        return List.of();
    }
}
