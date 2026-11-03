package edu.chemistry.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

/** A plain block (the 119 elements and the Allow and Deny blocks), with the modern game's strength numbers. */
public class EduBlock extends Block {
    public EduBlock(Material material, MapColor color, SoundType sound) {
        super(material, color);
        this.setSoundType(sound);
    }

    /** today's explosion resistance as Minecraft 1.12 counts it (it keeps 3x the value and divides by 5) */
    public static float resistance(float modern) {
        return modern * 5.0F / 3.0F;
    }

    public EduBlock strength(float hardness, float modernResistance) {
        this.setHardness(hardness);
        this.setResistance(resistance(modernResistance));
        return this;
    }
}
