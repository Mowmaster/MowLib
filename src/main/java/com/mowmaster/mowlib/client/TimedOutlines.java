package com.mowmaster.mowlib.client;

import com.mowmaster.mowlib.MowLibReferences;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Client only: outline a set of blocks, each in its own colour, for a while (nothing is sent to the server). Any block,
// unlike LinkOutlines (which outlines ILinkable blocks and their links). Each outline follows the block's current shape;
// a block that's gone (air) or in an unloaded chunk isn't outlined.
//   show(group, level, outlines, ticks)   outline these blocks for this many ticks. The group (any id of yours) is
//                                         one set of outlines: showing it again replaces it; other groups stay.
//   clear(group)                          stops showing a group
// Drawn in 26.x's two steps (see OutlineRenderer): extract picks the blocks and shapes, submit hands them to
// OutlineRenderer, which draws every mod's outlines the same way.
@EventBusSubscriber(modid = MowLibReferences.MODID, value = Dist.CLIENT)
public final class TimedOutlines
{
    public static final float DEFAULT_LINE_WIDTH = OutlineRenderer.DEFAULT_LINE_WIDTH;

    // One block to outline, in a colour (0xAARRGGBB; use a full alpha)
    public record Outline(BlockPos pos, int color) {}

    private record Group(ResourceKey<Level> dimension, long until, List<Outline> outlines, float lineWidth) {}

    private static final ContextKey<List<OutlineRenderer.Outline>> DRAWN = new ContextKey<>(MowLibReferences.id("timed_outlines"));
    // LinkedHashMap: groups are drawn in the order they were first shown
    private static final Map<Identifier, Group> GROUPS = new LinkedHashMap<>();

    private TimedOutlines() {}

    // Outlines these blocks in their colours for this many ticks of the level's game time, replacing the group's
    // earlier outlines
    public static void show(Identifier group, Level level, List<Outline> outlines, int ticks)
    {
        show(group, level, outlines, ticks, DEFAULT_LINE_WIDTH);
    }

    public static void show(Identifier group, Level level, List<Outline> outlines, int ticks, float lineWidth)
    {
        List<Outline> copy = outlines.stream().map(outline -> new Outline(outline.pos().immutable(), outline.color())).toList();
        GROUPS.put(group, new Group(level.dimension(), level.getGameTime() + ticks, copy, lineWidth));
    }

    // The same blocks all in one colour
    public static void show(Identifier group, Level level, List<BlockPos> blocks, int color, int ticks)
    {
        show(group, level, blocks.stream().map(pos -> new Outline(pos, color)).toList(), ticks);
    }

    public static void clear(Identifier group)
    {
        GROUPS.remove(group);
    }

    // Whether a group is being shown now
    public static boolean showing(Identifier group, @Nullable Level level)
    {
        Group shown = GROUPS.get(group);
        return shown != null && level != null && shown.dimension() == level.dimension() && level.getGameTime() <= shown.until();
    }

    // ---- step 1: what to draw (the level can be read here) ----

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event)
    {
        if (GROUPS.isEmpty()) return;
        ClientLevel level = event.getLevel();
        // Groups that are over (their time is up) go; groups in another dimension wait
        GROUPS.values().removeIf(group -> level.getGameTime() > group.until() && group.dimension() == level.dimension());
        List<OutlineRenderer.Outline> drawn = new ArrayList<>();
        for (Group group : GROUPS.values()) {
            if (group.dimension() != level.dimension()) continue;
            for (Outline outline : group.outlines()) {
                if (!level.isLoaded(outline.pos())) continue;
                VoxelShape shape = level.getBlockState(outline.pos()).getShape(level, outline.pos());
                if (shape.isEmpty()) continue;
                drawn.add(new OutlineRenderer.Outline(outline.pos(), shape, outline.color(), group.lineWidth()));
            }
        }
        if (!drawn.isEmpty()) event.getRenderState().setRenderData(DRAWN, drawn);
    }

    // ---- step 2: hand the lines to the renderer (OutlineRenderer, shared with LinkOutlines) ----

    @SubscribeEvent
    public static void submit(SubmitCustomGeometryEvent event)
    {
        List<OutlineRenderer.Outline> drawn = event.getLevelRenderState().getRenderData(DRAWN);
        if (drawn == null || drawn.isEmpty()) return;
        OutlineRenderer.submit(event, drawn);
    }
}
