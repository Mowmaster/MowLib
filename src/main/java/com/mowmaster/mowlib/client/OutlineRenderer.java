package com.mowmaster.mowlib.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.List;

// Draws block outlines: the shared second step of LinkOutlines and TimedOutlines (and any other outline feature).
// 26.x draws the level in two steps, and NeoForge has an event for each:
//   ExtractLevelRenderStateEvent - copy what will be drawn into the frame's LevelRenderState (which blocks and their
//                                  shapes, while the level can still be read). Each outline feature does this itself.
//   SubmitCustomGeometryEvent    - hand the geometry over to be drawn later in the frame: call submit(...) here.
public final class OutlineRenderer
{
    private OutlineRenderer() {}

    public static final float DEFAULT_LINE_WIDTH = 3.0f;

    // One outline once extracted: where, which shape (the block's own, at that position), which colour (0xAARRGGBB,
    // use a full alpha so it draws with the solid geometry) and how thick
    public record Outline(BlockPos pos, VoxelShape shape, int color, float lineWidth) {}

    public static void submit(SubmitCustomGeometryEvent event, List<Outline> outlines)
    {
        // The pose stack is relative to the camera, so each block is moved by (its position - the camera's)
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack poseStack = event.getPoseStack();
        for (Outline outline : outlines)
        {
            poseStack.pushPose();
            poseStack.translate(outline.pos().getX() - camera.x, outline.pos().getY() - camera.y, outline.pos().getZ() - camera.z);
            // submitShapeOutline: what vanilla uses for the block you're looking at, the shape's edges as lines.
            // Stonecutter: shape outlines became a render feature in 26.2; before that, ShapeRenderer drew the lines
            // straight into the game's line buffer (how NeoForge 26.1's own debug outlines do it)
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
