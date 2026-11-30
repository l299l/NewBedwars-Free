package com.l299l.newbedwars.arena.shops;

import com.l299l.newbedwars.config.lang.MessageKey;
import com.l299l.newbedwars.NewBedwars;
import com.l299l.newbedwars.arena.team.Team;
import com.l299l.newbedwars.placeholder.PapiText;
import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextRenderer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.LivingEntity;

public final class NpcNames {
    private NpcNames() {
    }

    static void apply(LivingEntity npc, MessageKey key, Team team) {
        npc.customName(render(template(key), team));
    }

    static void refresh(LivingEntity npc, MessageKey key, Team team) {
        if (!PapiText.isEnabled()) return;
        String template = template(key);
        if (template.indexOf('%') < 0) return;
        Component name = render(template, team);
        if (!name.equals(npc.customName())) npc.customName(name);
    }

    public static Component teamName(MessageKey key, Team team) {
        return render(template(key), team);
    }

    static String template(MessageKey key) {
        return NewBedwars.plugin.getMessages().rawText(null, null, key.name());
    }

    static Component render(String template, Team team) {
        RenderContext ctx = RenderContext.server().team(team).with("team", team.coloredName());
        if (team.getArena() != null) ctx = ctx.arena(team.getArena());
        return TextRenderer.render(template, ctx);
    }
}
