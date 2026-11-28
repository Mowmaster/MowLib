package com.mowmaster.mowlib.block;

import net.minecraft.resources.Identifier;

// A chest block (a ChestBlock subclass) that says which chest texture it's drawn with, so one block entity type and
// one renderer (client/BlockTexturedChestRenderer) serve every chest of a set (a chest for each wood, say).
// The texture is a chest atlas texture id: textures/entity/chest/<path>.png, as vanilla's are, with <path>_left and
// <path>_right for the two halves of a double chest. E.g. mymod:oakwood -> assets/mymod/textures/entity/chest/oakwood.png.
public interface ITexturedChest
{
    Identifier chestTexture();
}
