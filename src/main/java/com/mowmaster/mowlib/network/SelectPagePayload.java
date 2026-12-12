package com.mowmaster.mowlib.network;

import com.mowmaster.mowlib.MowLibReferences;
import com.mowmaster.mowlib.paging.IPageable;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

// Client -> server: "the IPageable item in this slot of my open container is now at this page" (sent when the player
// scrolls over it or presses a page key over it). Vanilla bundles send ServerboundSelectBundleItemPacket the same
// way; that one only knows about bundles. (Moved from Bibliomania's SelectBookPagePayload.)
// A payload is a record holding the data, a Type (its id) and a StreamCodec (how to write and read it).
// The slot is a SlotTarget: the player's own items by inventory slot, anything else by menu slot (a menu slot number alone
// pointed at the wrong slot in the creative inventory, so the server kept the old page).
public record SelectPagePayload(SlotTarget slot, int page) implements CustomPacketPayload
{
    public static final Type<SelectPagePayload> TYPE = new Type<>(MowLibReferences.id("select_page"));

    // Writes the slot then the page (a variable-length int), and reads them back in the same order
    public static final StreamCodec<ByteBuf, SelectPagePayload> STREAM_CODEC = StreamCodec.composite(
            SlotTarget.STREAM_CODEC, SelectPagePayload::slot,
            ByteBufCodecs.VAR_INT, SelectPagePayload::page,
            SelectPagePayload::new);

    // Deprecated: a menu slot number only. Use SlotTarget.of(slot, player) (or the record's own constructor).
    @Deprecated
    public SelectPagePayload(int slot, int page)
    {
        this(new SlotTarget(false, slot), page);
    }

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }

    // Runs on the server's main thread. The client can send anything, so check the slot and item first.
    public static void handle(SelectPagePayload payload, IPayloadContext context)
    {
        ItemStack stack = payload.slot().find(context.player());
        if (stack.getItem() instanceof IPageable pageable && stack.getCount() == 1) pageable.setPage(stack, payload.page());
    }
}
