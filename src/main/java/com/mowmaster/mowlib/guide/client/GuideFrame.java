package com.mowmaster.mowlib.guide.client;

import com.mowmaster.mowlib.guide.GuideStep;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

// What a guide scene shows at one moment (GuidePlayback.at): everything the renderer and the screen draw.
//   blocks   each block, lifted (dropping in / lifting away) and sized (shrinking away), with what its block entity
//            holds (data: null for none), the colour its tinted parts are drawn (tint: null to tint it as in the world)
//            and when the scene last set it (since: ticks into the scene; its block entity plays on from then)
//   items    items resting or sliding, and their spin (degrees turned from facing the viewer)
//   texts    text boxes, each pointing at a point (or none), fading in and out (alpha)
//   boxes    highlight outlines
//   clicks   click indicators (progress 0-1 through their time)
//   panels   flat pictures over the middle of the view: a crafting grid, a picker menu, a row of inventory slots
//            (slots hold every item they show in turn; the screen picks one by the time)
//   yaw      how far rotate steps have turned the view so far (degrees)
//   time     ticks into the scene (fractions allowed)
public record GuideFrame(List<BlockDraw> blocks, List<ItemDraw> items, List<TextDraw> texts, List<BoxDraw> boxes,
                         List<ClickDraw> clicks, List<PanelDraw> panels, float yaw, float time)
{
    public record BlockDraw(BlockPos pos, BlockState state, float lift, float size, @Nullable CompoundTag data, @Nullable Integer tint, float since)
    {
        // The same block, moved (dropping in, lifting away)
        public BlockDraw moved(float lift, float size)
        {
            return new BlockDraw(pos, state, lift, size, data, tint, since);
        }
    }

    public record ItemDraw(ItemStack stack, Vec3 at, float spin, float scale) {}
    public record TextDraw(Component text, @Nullable Vec3 point, GuideStep.Side side, float alpha) {}
    public record BoxDraw(AABB box, int color, float alpha) {}
    public record ClickDraw(Vec3 point, boolean right, ItemStack held, boolean sneak, float progress) {}

    // A sealed interface: the panel kinds below are the only ones (so a switch over them needs no default)
    public sealed interface PanelDraw permits CraftingDraw, PickerDraw, SlotsDraw {}
    // grid: 9 slots, each the items it shows in turn (empty: an empty slot)
    public record CraftingDraw(List<List<ItemStack>> grid, List<ItemStack> result, boolean shapeless) implements PanelDraw {}
    // pick: the index of the item the pointer goes to (-1: none); progress 0-1 through the step's time
    public record PickerDraw(Component title, List<ItemStack> choices, int pick, float progress) implements PanelDraw {}
    // cursor: the item on the mouse (EMPTY: just the pointer); from / to: slot indexes (-1: none)
    public record SlotsDraw(List<List<ItemStack>> slots, ItemStack cursor, int from, int to, boolean right, float progress) implements PanelDraw {}
}
