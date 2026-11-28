package com.mowmaster.mowlib.dungeon;

import net.minecraft.core.BlockPos;

// How a dungeon dimension is cut into slots: regions spacing blocks apart on a grid x grid square, each holding one run
// (built round its origin, at baseY). E.g. new DungeonGrid(2048, 64, 80): 4096 slots, each up to 2048 blocks across.
public record DungeonGrid(int spacing, int grid, int baseY)
{
    // The middle of a slot's region, at the dungeon's floor height
    public BlockPos origin(int slot)
    {
        return new BlockPos((slot % grid) * spacing, baseY, (slot / grid) * spacing);
    }

    // The slot whose region holds pos (-1: none)
    public int slotAt(BlockPos pos)
    {
        int gx = Math.floorDiv(pos.getX() + spacing / 2, spacing), gz = Math.floorDiv(pos.getZ() + spacing / 2, spacing);
        if (gx < 0 || gx >= grid || gz < 0 || gz >= grid) return -1;
        return gz * grid + gx;
    }
}
