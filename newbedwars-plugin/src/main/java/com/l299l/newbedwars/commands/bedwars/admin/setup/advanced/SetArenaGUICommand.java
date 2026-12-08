package com.l299l.newbedwars.commands.bedwars.admin.setup.advanced;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.config.lang.Msg;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.commands.bedwars.BwCommand;
import com.l299l.newbedwars.config.data.json.arenas.ArenaDataJson;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SetArenaGUICommand extends BwCommand {

    @Override
    public String getName() {
        return "setGui";
    }

    @Override
    public String getSyntax() {
        return "/bw setGui <shop|upgrade> <guiId>";
    }




    @Override
    public void perform(Player player, String[] args, IArena arena) {
        if (args.length < 3) {
            usage(player);
            return;
        }
        String type = args[1].toLowerCase();
        String guiId = args[2];
        if (!type.equals("shop") && !type.equals("upgrade")) {
            msg.send(player, Msg.SET_GUI_TYPE_INVALID);
            return;
        }
        if (NewBedwars.plugin.getGuiManager().getGui(guiId) == null) {
            msg.send(player, Msg.SET_GUI_NOT_FOUND, RenderContext.of(player).withText("gui", guiId));
            return;
        }
        if (type.equals("shop")) {
            arena.setShopGuiId(guiId);
            msg.send(player, Msg.SET_GUI_SHOP_SET, RenderContext.of(player).withText("gui", guiId));
        } else {
            arena.setUpgradeGuiId(guiId);
            msg.send(player, Msg.SET_GUI_UPGRADE_SET, RenderContext.of(player).withText("gui", guiId));
        }
        new ArenaDataJson(arena).save();
    }

    @Override
    public List<String> getSubcommandArguments(Player player, String[] args) {
        if (args.length == 2) return List.of("shop", "upgrade");
        if (args.length == 3) return new ArrayList<>(NewBedwars.plugin.getGuiManager().getGuis().keySet());
        return List.of();
    }
}
