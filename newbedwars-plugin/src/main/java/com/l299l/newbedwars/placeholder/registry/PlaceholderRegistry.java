package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.text.RenderContext;
import com.l299l.newbedwars.text.TextParser;
import com.l299l.newbedwars.text.Tokens;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public final class PlaceholderRegistry {
    private static final PlaceholderRegistry INSTANCE = new PlaceholderRegistry();
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_.]{1,48}");
    private static final Logger LOG = Logger.getLogger("NewBedwars");

    private record Entry(PlaceholderScope scope, PlaceholderResolver resolver, Plugin owner, boolean builtIn) {
    }

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final Map<String, String> aliases = new ConcurrentHashMap<>();
    private final Set<String> reserved = ConcurrentHashMap.newKeySet();
    private final Set<String> failed = ConcurrentHashMap.newKeySet();

    public PlaceholderRegistry() {
    }

    public static PlaceholderRegistry get() {
        return INSTANCE;
    }

    public void register(String name, PlaceholderScope scope, PlaceholderResolver resolver) {
        String key = validate(name, scope, resolver);
        if (entries.putIfAbsent(key, new Entry(scope, resolver, null, true)) != null || aliases.containsKey(key)) {
            throw new IllegalArgumentException("placeholder " + name + " is already registered");
        }
    }

    public void register(Plugin owner, String name, PlaceholderScope scope, PlaceholderResolver resolver) {
        String key = validate(name, scope, resolver);
        if (isBuiltIn(name)) throw new IllegalArgumentException(name + " is a built-in NewBedwars placeholder");
        if (aliases.containsKey(key) || entries.putIfAbsent(key, new Entry(scope, resolver, owner, false)) != null) {
            throw new IllegalArgumentException("placeholder " + name + " is already registered");
        }
    }

    public void alias(String alias, String target) {
        String from = Tokens.canonical(alias);
        String to = Tokens.canonical(target);
        if (!entries.containsKey(to)) throw new IllegalArgumentException("unknown placeholder " + target);
        if (entries.containsKey(from) || aliases.putIfAbsent(from, to) != null) {
            throw new IllegalArgumentException("placeholder " + alias + " is already registered");
        }
    }

    public void reserve(String... names) {
        for (String name : names) reserved.add(Tokens.canonical(name));
    }

    public boolean unregister(String name) {
        String key = Tokens.canonical(name);
        Entry entry = entries.get(key);
        if (entry == null || entry.builtIn()) return false;
        boolean removed = entries.remove(key, entry);
        if (removed) failed.remove(key);
        return removed;
    }

    public boolean unregister(Plugin owner, String name) {
        String key = Tokens.canonical(name);
        Entry entry = entries.get(key);
        if (entry == null || entry.builtIn() || !Objects.equals(entry.owner(), owner)) return false;
        boolean removed = entries.remove(key, entry);
        if (removed) failed.remove(key);
        return removed;
    }

    public void unregisterAll(Plugin owner) {
        entries.entrySet().removeIf(e -> !e.getValue().builtIn() && Objects.equals(e.getValue().owner(), owner));
    }

    public boolean isBuiltIn(String name) {
        String key = Tokens.canonical(name);
        Entry entry = entries.get(key);
        if (entry != null) return entry.builtIn();
        String target = aliases.get(key);
        if (target != null) {
            Entry aliased = entries.get(target);
            return aliased == null || aliased.builtIn();
        }
        return reserved.contains(key);
    }

    public boolean isRegistered(String name) {
        String key = Tokens.canonical(name);
        return entries.containsKey(key) || aliases.containsKey(key);
    }

    public Set<String> names() {
        Set<String> names = new TreeSet<>(entries.keySet());
        names.addAll(aliases.keySet());
        return Collections.unmodifiableSet(names);
    }

    public Optional<Component> resolve(String name, RenderContext ctx) {
        return resolveValue(name, ctx).map(PlaceholderRegistry::toComponent);
    }

    public Optional<Object> resolveValue(String name, RenderContext ctx) {
        String key = Tokens.canonical(name);
        String target = aliases.get(key);
        if (target != null) key = target;
        Entry entry = entries.get(key);
        if (entry == null) return Optional.empty();
        if (!satisfied(entry.scope(), ctx)) return Optional.of(Component.empty());
        try {
            return Optional.of(normalize(entry.resolver().resolve(ctx)));
        } catch (RuntimeException | LinkageError e) {
            if (failed.add(key)) LOG.log(Level.WARNING, "Placeholder " + name + " threw an exception; it renders as empty", e);
            return Optional.of(Component.empty());
        }
    }

    private static boolean satisfied(PlaceholderScope scope, RenderContext ctx) {
        return switch (scope) {
            case SERVER -> true;
            case PLAYER -> ctx.subjectPlayer() != null;
            case ARENA -> ctx.arena() != null;
            case TEAM -> PlaceholderSupport.teamOf(ctx) != null;
        };
    }

    private static Object normalize(Object value) {
        if (value == null) return Component.empty();
        if (value instanceof Component || value instanceof TextColor) return value;
        if (value instanceof String s) return TextParser.parse(s);
        return Component.text(String.valueOf(value));
    }

    private static Component toComponent(Object value) {
        if (value instanceof Component c) return c;
        if (value instanceof TextColor color) return Component.empty().color(color);
        return Component.text(String.valueOf(value));
    }

    private String validate(String name, PlaceholderScope scope, PlaceholderResolver resolver) {
        if (name == null || !NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("invalid placeholder name (use 1-48 letters, digits, _ or .): " + name);
        }
        if (scope == null || resolver == null) throw new IllegalArgumentException("scope and resolver are required");
        return Tokens.canonical(name);
    }
}
