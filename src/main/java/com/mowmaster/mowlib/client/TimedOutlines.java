package com.mowmaster.mowlib.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mowmaster.mowlib.MowLibReferences;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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
// Drawn in two steps, as 26.x draws the level:
//   ExtractLevelRenderStateEvent   copy which blocks, their shapes and colours into the frame's render state
//   SubmitCustomGeometryEvent      hand their edges to the SubmitNodeCollector as lines (submitShapeOutline: what
//                                  vanilla uses for the block you're looking at)
@EventBusSubscriber(modid = MowLibReferences.MODID, value = Dist.CLIENT)
public final class TimedOutlines
{
    public static final float DEFAULT_LINE_WIDTH = 3.0F;

    // One block to outline, in a colour (0xAARRGGBB; use a full alpha)
    public record Outline(BlockPos pos, int color) {}

    private record Group(ResourceKey<Level> dimension, long until, List<Outline> outlines, float lineWidth) {}
    private record Drawn(BlockPos pos, VoxelShape shape, int color, float lineWidth) {}

    private static final ContextKey<List<Drawn>> DRAWN = new ContextKey<>(MowLibReferences.id("timed_outlines"));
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
        List<Drawn> drawn = new ArrayList<>();
        for (Group group : GROUPS.values()) {
            if (group.dimension() != level.dimension()) continue;
            for (Outline outline : group.outlines()) {
                if (!level.isLoaded(outline.pos())) continue;
                VoxelShape shape = level.getBlockState(outline.pos()).getShape(level, outline.pos());
                if (shape.isEmpty()) continue;
                drawn.add(new Drawn(outline.pos(), shape, outline.color(), group.lineWidth()));
            }
        }
        if (!drawn.isEmpty()) event.getRenderState().setRenderData(DRAWN, drawn);
    }

    // ---- step 2: hand the lines to the renderer ----

    @SubscribeEvent
    public static void submit(SubmitCustomGeometryEvent event)
    {
        List<Drawn> drawn = event.getLevelRenderState().getRenderData(DRAWN);
        if (drawn == null || drawn.isEmpty()) return;
        // The pose stack is relative to the camera, so each block is moved by (its position - the camera's)
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack poseStack = event.getPoseStack();
        for (Drawn outline : drawn) {
            poseStack.pushPose();
            poseStack.translate(outline.pos().getX() - camera.x, outline.pos().getY() - camera.y, outline.pos().getZ() - camera.z);
            // Stonecutter: shape outlines became a render feature in 26.2; before that, ShapeRenderer drew the lines
            // straight into the game's line buffer (as LinkOutlines does on 26.1.2)
            //? if >=26.2 {
            event.getSubmitNodeCollector().submitShapeOutline(poseStack, outline.shape(), RenderTypes.lines(), outline.color(), outline.lineWidth(), false);
            //?} else {
            /*com.mojang.blaze3d.vertex.VertexConsumer lines = net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(RenderTypes.lines());
            net.minecraft.client.renderer.ShapeRenderer.renderShape(poseStack, lines, outline.shape(), 0, 0, 0, outline.color(), outline.lineWidth());
            *///?}
            poseStack.popPose();
        }
    }
}
