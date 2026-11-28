package com.mowmaster.mowlib.structure;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

// The stand-in swaps StandInProcessor can use, by id: each a factory making the swap for one variant (an element, a
// theme, a biome...; any string the mod chooses), made once per variant and kept. Register from the mod constructor (or
// before any template using it is placed):
//   StandIns.register(Identifier.fromNamespaceAndPath(MODID, "ruins"), variant -> new RuinSwap(Theme.byName(variant)));
// and place templates with StandIns.processor(that id, variant). A template placed with an id nobody registered is
// placed as built (one error logged).
public final class StandIns
{
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<Identifier, Function<String, StandInSwap>> FACTORIES = new ConcurrentHashMap<>();
    private static final Map<Identifier, Map<String, StandInSwap>> MADE = new ConcurrentHashMap<>();
    private static final Map<Identifier, Boolean> WARNED = new ConcurrentHashMap<>();

    private StandIns() {}

    public static void register(Identifier id, Function<String, StandInSwap> factory)
    {
        FACTORIES.put(id, factory);
        MADE.remove(id);
    }

    // The swap for this id and variant; null if no swap has the id
    public static @Nullable StandInSwap get(Identifier id, String variant)
    {
        Function<String, StandInSwap> factory = FACTORIES.get(id);
        if (factory == null) {
            if (WARNED.putIfAbsent(id, true) == null) LOGGER.error("No stand-in swap registered as {}: templates using it are placed as built", id);
            return null;
        }
        return MADE.computeIfAbsent(id, key -> new ConcurrentHashMap<>()).computeIfAbsent(variant, factory);
    }

    public static StandInProcessor processor(Identifier id, String variant)
    {
        return new StandInProcessor(id, variant);
    }
}
