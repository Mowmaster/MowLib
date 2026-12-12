package com.mowmaster.mowlib.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

// Which slot a client -> server payload means, so the server finds the same item the player was hovering.
// A slot's number in the open screen's menu (Slot#index) is only safe when the client and the server have the same
// menu. The creative inventory doesn't: its client-side menu is laid out differently from the server's (and its slots
// are wrappers that don't say which inventory slot they hold), so a menu number pointed the server at the wrong slot,
// or none. Items in the player's own inventory are therefore sent by their INVENTORY slot (0-8 the hotbar, then the
// rest, armour, offhand), which is the same on both sides in every screen; anything else (a chest's slots) by menu slot.
//   inventory  true: index is a slot of the player's Inventory; false: a slot of the open menu
// A record: an immutable holder whose constructor, getters, equals and toString Java writes for us.
public record SlotTarget(boolean inventory, int index)
{
    // Writes the flag then the index (a variable-length int), and reads them back in the same order
    public static final StreamCodec<ByteBuf, SlotTarget> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, SlotTarget::inventory,
            ByteBufCodecs.VAR_INT, SlotTarget::index,
            SlotTarget::new);

    // Client: the hovered slot as the server will understand it. Every screen's slots hand out the inventory's own
    // ItemStack objects for the player's items (the creative wrappers too), so the item is looked for by identity (==:
    // the very same object, not just an equal one) among the inventory's slots.
    public static SlotTarget of(Slot slot, Player player)
    {
        ItemStack stack = slot.getItem();
        Inventory inventory = player.getInventory();
        if (!stack.isEmpty())
        {
            for (int i = 0; i < inventory.getContainerSize(); i++)
            {
                if (inventory.getItem(i) == stack) return new SlotTarget(true, i);
            }
        }
        return new SlotTarget(false, slot.index);
    }

    // Server: the item in that slot (EMPTY if the number is out of range: the client can send anything)
    public ItemStack find(Player player)
    {
        if (inventory)
        {
            Inventory inv = player.getInventory();
            return index >= 0 && index < inv.getContainerSize() ? inv.getItem(index) : ItemStack.EMPTY;
        }
        AbstractContainerMenu menu = player.containerMenu;
        return index >= 0 && index < menu.slots.size() ? menu.slots.get(index).getItem() : ItemStack.EMPTY;
    }
}
