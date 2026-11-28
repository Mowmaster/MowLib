package com.mowmaster.mowlib.spawner;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

// What a wave spawner (WaveSpawnerBlockEntity) is doing, kept in its block state (PROPERTY, "phase": the client draws
// and lights it from that): waiting for players, fighting a wave, resting
public enum WavePhase implements StringRepresentable
{
    WAITING("waiting"), ACTIVE("active"), COOLDOWN("cooldown");

    public static final EnumProperty<WavePhase> PROPERTY = EnumProperty.create("phase", WavePhase.class);

    private final String name;

    WavePhase(String name)
    {
        this.name = name;
    }

    @Override
    public String getSerializedName()
    {
        return name;
    }
}
