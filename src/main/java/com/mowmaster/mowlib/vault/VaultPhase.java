package com.mowmaster.mowlib.vault;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

// What a key vault (KeyVaultBlockEntity) is doing, kept in its block state (PROPERTY, "vault_state": the client draws
// and lights it from that): dark, lit for a player who can open it, taking a key, giving out the loot
public enum VaultPhase implements StringRepresentable
{
    INACTIVE("inactive"), ACTIVE("active"), UNLOCKING("unlocking"), EJECTING("ejecting");

    public static final EnumProperty<VaultPhase> PROPERTY = EnumProperty.create("vault_state", VaultPhase.class);

    private final String name;

    VaultPhase(String name)
    {
        this.name = name;
    }

    // Lit up: anything but waiting in the dark
    public boolean lit()
    {
        return this != INACTIVE;
    }

    @Override
    public String getSerializedName()
    {
        return name;
    }
}
