package com.l299l.newbedwars.placeholder.registry;

import com.l299l.newbedwars.text.RenderContext;

@FunctionalInterface
public interface PlaceholderResolver {
    Object resolve(RenderContext ctx);
}
