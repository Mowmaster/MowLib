package com.mowmaster.mowlib.client;

import com.mowmaster.mowlib.link.ILinkable;
import com.mowmaster.mowlib.MowLibReferences;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Outlines round linked blocks, switched on from a mod's screen (a link list with toggles; client only, nothing is
// saved or sent to the server). Each outline has its own colour (colorFor: by row). An outline goes away by itself
// once the outlined block isn't an ILinkable any more (broken), the linkable at the other end is gone, or the link
// between them was removed (checked each frame, while those blocks are loaded).
//
// Drawn in 26.x's two steps (see OutlineRenderer): extract picks the blocks and shapes, submit hands them to
// OutlineRenderer, which draws every mod's outlines the same way.
@EventBusSubscriber(modid = MowLibReferences.MODID, value = Dist.CLIENT)
public final class LinkOutlines
{
    private LinkOutlines() {}

    // Outline colours (0xAARRGGBB, fully opaque so they draw with the solid geometry), picked by link index
    private static final int[] COLORS = {0xFFFF5555, 0xFF55FF55, 0xFF5599FF, 0xFFFFDD33, 0xFFFF55FF, 0xFF55FFFF, 0xFFFF9933, 0xFFFFFFFF};
    private static final float LINE_WIDTH = OutlineRenderer.DEFAULT_LINE_WIDTH;
    // A ContextKey names one piece of custom data on the render state (like a typed map key)
    private static final ContextKey<List<OutlineRenderer.Outline>> OUTLINES = new ContextKey<>(MowLibReferences.id("link_outlines"));

    // Shown outlines: outlined position -> which linkable links to it and the colour, per dimension (a link is
    // always within one dimension)
    private static final Map<ResourceKey<Level>, Map<BlockPos, Shown>> SHOWN = new LinkedHashMap<>();

    private record Shown(BlockPos source, int color) {}

    public static int colorFor(int linkIndex)
    {
        return COLORS[Math.floorMod(linkIndex, COLORS.length)];
    }

    public static boolean isShown(ResourceKey<Level> dimension, BlockPos pos)
    {
        Map<BlockPos, Shown> shown = SHOWN.get(dimension);
        return shown != null && shown.containsKey(pos);
    }

    // Turns one outline on or off; returns whether it's on now. source: the linkable at the other end of the link.
    public static boolean toggle(ResourceKey<Level> dimension, BlockPos source, BlockPos pos, int color)
    {
        Map<BlockPos, Shown> shown = SHOWN.computeIfAbsent(dimension, key -> new LinkedHashMap<>());
        if (shown.remove(pos) != null) return false;
        shown.put(pos.immutable(), new Shown(source.immutable(), color));
        return true;
    }

    public static void hide(ResourceKey<Level> dimension, BlockPos pos)
    {
        Map<BlockPos, Shown> shown = SHOWN.get(dimension);
        if (shown != null) shown.remove(pos);
    }

    // Still worth showing? Only blocks that are loaded can be checked; unloaded ones keep their outline for now.
    private static boolean stillLinked(ClientLevel level, BlockPos pos, Shown shown)
    {
        if (level.isLoaded(pos) && !(level.getBlockEntity(pos) instanceof ILinkable)) return false;
        if (!level.isLoaded(shown.source())) return true;
        if (!(level.getBlockEntity(shown.source()) instanceof ILinkable source)) return false;
        // Linked either way round (a menu may list the blocks sending to it too)
        return source.getLinkList().contains(pos)
                || level.getBlockEntity(pos) instanceof ILinkable other && other.getLinkList().contains(shown.source());
    }

    // ---- Step 1: what to draw (the level can be read here) ----

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event)
    {
        ClientLevel level = event.getLevel();
        Map<BlockPos, Shown> shown = SHOWN.get(level.dimension());
        if (shown == null || shown.isEmpty()) return;
        // Broken linkables and removed links lose their outline (removeIf: removes every entry the test is true for)
        shown.entrySet().removeIf(entry -> !stillLinked(level, entry.getKey(), entry.getValue()));
        List<OutlineRenderer.Outline> outlines = new ArrayList<>();
        shown.forEach((pos, entry) -> {
            if (!level.isLoaded(pos)) return;
            VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
            outlines.add(new OutlineRenderer.Outline(pos, shape.isEmpty() ? Shapes.block() : shape, entry.color(), LINE_WIDTH));
        });
        event.getRenderState().setRenderData(OUTLINES, outlines);
    }

    // ---- Step 2: hand the lines to the renderer (OutlineRenderer, shared with TimedOutlines) ----

    @SubscribeEvent
    public static void submit(SubmitCustomGeometryEvent event)
    {
        List<OutlineRenderer.Outline> outlines = event.getLevelRenderState().getRenderData(OUTLINES);
        if (outlines == null || outlines.isEmpty()) return;
        OutlineRenderer.submit(event, outlines);
    }
}
