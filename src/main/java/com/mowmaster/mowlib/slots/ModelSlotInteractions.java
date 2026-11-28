package com.mowmaster.mowlib.slots;

import com.mowmaster.mowlib.MowLibReferences;
import com.mowmaster.mowlib.block.HorizontalFacing;
import com.mowmaster.mowlib.storage.StorageInteractions;
import com.mowmaster.mowlib.util.CBPixelBox;
import com.mowmaster.mowlib.util.LeftClickCooldown;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jspecify.annotations.Nullable;

// Putting things into a block's model slots and taking them out, by where you click (its block entity's IModelSlots):
//   right-click a slot with an item it takes    puts it in (as many as the slot takes)
//   left-click a slot with something in it      takes 1 out (sneak: as many as a stack)
// Left-clicking anywhere else mines the block as normal. Same rules as MowLib's storage blocks (StorageInteractions,
// LeftClickCooldown), so every block with model slots handles the same way.
// A slot's area is drawn for the model facing north; a block with a horizontal FACING turns it (slotAt).
@EventBusSubscriber(modid = MowLibReferences.MODID)
public final class ModelSlotInteractions
{
    private ModelSlotInteractions() {}

    // The slot at this point of the block (a hit point in pixels, 0-16 on each axis), or null
    public static @Nullable ModelSlot slotAt(Level level, BlockPos pos, Vec3 pixel)
    {
        BlockState state = level.getBlockState(pos);
        if (!(level.getBlockEntity(pos) instanceof IModelSlots holder)) return null;
        // The slots' areas are drawn for the model facing north: turn them the way the block faces
        Direction facing = state.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH);
        int turns = HorizontalFacing.quarterTurns(facing);
        for (ModelSlot slot : holder.slots()) {
            if (slot.area().rotateY(turns).contains(pixel)) return slot;
        }
        return null;
    }

    // Whether a click (hit) landed in this area of the block (model pixels, facing north; turned to the block's facing)
    public static boolean inArea(Level level, BlockPos pos, BlockHitResult hit, CBPixelBox area)
    {
        Direction facing = level.getBlockState(pos).getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH);
        return area.rotateY(HorizontalFacing.quarterTurns(facing)).contains(CBPixelBox.pixelInside(hit));
    }

    // Call from the block's useItemOn. SUCCESS if the item went into the slot clicked; otherwise TRY_WITH_EMPTY_HAND
    // (so the item does its own thing, e.g. a block is placed against it).
    public static InteractionResult rightClick(ItemStack stack, Level level, BlockPos pos, Player player, BlockHitResult hit)
    {
        if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        ModelSlot slot = slotAt(level, pos, CBPixelBox.pixelInside(hit));
        if (slot == null || !slot.accepts().test(stack)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            int moved = slot.inserter().insert(stack, player);
            if (moved > 0 && level.getBlockEntity(pos) instanceof IModelSlots holder) holder.onInserted(player, slot, moved);
            if (moved > 0) {
                stack.consume(moved, player); // creative players keep their stack
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
        }
        return InteractionResult.SUCCESS;
    }

    // Left-click: the event doesn't say where on the block was hit, so look along the player's view to find out.
    // Cancelling the event (when a slot with something in it was clicked) stops the block being mined (and, in
    // creative, broken); it's cancelled on both sides so the client doesn't start breaking it either.
    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event)
    {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        Player player = event.getEntity();
        Level level = player.level();
        BlockPos pos = event.getPos();
        if (!(level.getBlockEntity(pos) instanceof IModelSlots)) return;
        // pick: what the player's crosshair hits within their reach (false: not fluids)
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(pos)) return;
        ModelSlot slot = slotAt(level, pos, CBPixelBox.pixelInside(blockHit));
        if (slot == null || slot.contents().get().isEmpty()) return;

        event.setCanceled(true);
        if (level.isClientSide() || !LeftClickCooldown.ready(player, level)) return;
        ItemStack taken = slot.extractor().extract(player.isShiftKeyDown() ? 64 : 1);
        if (!taken.isEmpty()) {
            StorageInteractions.giveToPlayer(player, taken);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
    }
}
