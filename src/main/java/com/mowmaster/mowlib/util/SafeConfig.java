package com.mowmaster.mowlib.util;

import net.neoforged.neoforge.common.ModConfigSpec;

// Reading a config value where its config may not have loaded yet (world generation set up early, a client screen on
// the title screen, the first ticks): ModConfigSpec values throw until their config loads, so these give the value's
// default until then.
public final class SafeConfig
{
    private SafeConfig() {}

    public static <T> T get(ModConfigSpec.ConfigValue<T> value)
    {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return value.getDefault();
        }
    }

    public static boolean get(ModConfigSpec.BooleanValue value)
    {
        try {
            return value.getAsBoolean();
        } catch (IllegalStateException notLoaded) {
            return value.getDefault();
        }
    }

    public static int get(ModConfigSpec.IntValue value)
    {
        try {
            return value.getAsInt();
        } catch (IllegalStateException notLoaded) {
            return value.getDefault();
        }
    }

    public static double get(ModConfigSpec.DoubleValue value)
    {
        try {
            return value.getAsDouble();
        } catch (IllegalStateException notLoaded) {
            return value.getDefault();
        }
    }
}
