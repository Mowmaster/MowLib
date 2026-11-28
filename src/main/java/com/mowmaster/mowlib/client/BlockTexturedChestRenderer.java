package com.mowmaster.mowlib.client;

import com.mowmaster.mowlib.block.ITexturedChest;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jspecify.annotations.Nullable;

// Draws a chest as vanilla does, with the texture its block names (block/ITexturedChest): <texture>, and <texture>_left
// / <texture>_right for the two halves of a double chest, from the chest atlas. A block that doesn't name one is drawn
// as vanilla would draw it. Register it for your chest block entity type:
//   event.registerBlockEntityRenderer(MyBlockEntities.CHEST.get(), BlockTexturedChestRenderer::new);
public class BlockTexturedChestRenderer<T extends ChestBlockEntity> extends ChestRenderer<T>
{
    public BlockTexturedChestRenderer(BlockEntityRendererProvider.Context context)
    {
        super(context);
    }

    @Override
    protected @Nullable SpriteId getCustomSprite(T blockEntity, ChestRenderState renderState)
    {
        if (!(blockEntity.getBlockState().getBlock() instanceof ITexturedChest chest)) return null;
        Identifier texture = chest.chestTexture();
        String suffix = renderState.type == ChestType.LEFT ? "_left" : renderState.type == ChestType.RIGHT ? "_right" : "";
        return Sheets.CHEST_MAPPER.apply(texture.withPath(texture.getPath() + suffix));
    }
}
