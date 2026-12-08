package com.l299l.newbedwars.config.properties;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class PropertiesSnapshot {
    private final Map<Field, Object> values = new HashMap<>();

    private PropertiesSnapshot() {
    }

    static PropertiesSnapshot take() {
        PropertiesSnapshot snapshot = new PropertiesSnapshot();
        for (Field field : Properties.class.getDeclaredFields()) {
            int mod = field.getModifiers();
            if (!Modifier.isStatic(mod) || Modifier.isFinal(mod)) continue;
            try {
                field.setAccessible(true);
                Object value = field.get(null);
                snapshot.values.put(field, value);
                Object copy = copy(value);
                if (copy != value && field.getType().isInstance(copy)) field.set(null, copy);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return snapshot;
    }

    private static Object copy(Object value) {
        if (value instanceof LinkedHashMap) return new LinkedHashMap<>((Map<?, ?>) value);
        if (value instanceof HashMap) return new HashMap<>((Map<?, ?>) value);
        if (value instanceof ArrayList) return new ArrayList<>((List<?>) value);
        if (value instanceof HashSet) return new HashSet<>((Set<?>) value);
        return value;
    }

    void restore() {
        for (Map.Entry<Field, Object> e : values.entrySet()) {
            try {
                e.getKey().set(null, e.getValue());
            } catch (IllegalAccessException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }
}
