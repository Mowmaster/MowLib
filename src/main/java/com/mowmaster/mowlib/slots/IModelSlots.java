package com.mowmaster.mowlib.slots;

import net.minecraft.world.entity.player.Player;

import java.util.List;

// A block entity with clickable slots on its model (ModelSlot): right-click an area to put an item in, left-click it to
// take one out (ModelSlotInteractions), and hoppers and pipes reach them by role (ModelSlotHandler). Slots are checked
// in order, so put small slots before big ones that overlap them.
public interface IModelSlots
{
    List<ModelSlot> slots();

    // A player put something into one of its slots by hand (server side, after it went in): e.g. to remember who uses
    // the block. Nothing by default.
    default void onInserted(Player player, ModelSlot slot, int moved) {}
}
