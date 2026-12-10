package edu.chemistry.util;

import net.minecraft.world.item.DyeColor;

/** Colour helpers that newer Minecraft versions have built in. */
public final class Colors {
    /** a dye's texture colour as opaque ARGB (newer versions' DyeColor.getTextureDiffuseColor()) */
    public static int diffuse(DyeColor color) {
        float[] c = color.getTextureDiffuseColors();
        return 0xFF000000 | Math.round(c[0] * 255.0F) << 16 | Math.round(c[1] * 255.0F) << 8 | Math.round(c[2] * 255.0F);
    }

    private Colors() {
    }
}
