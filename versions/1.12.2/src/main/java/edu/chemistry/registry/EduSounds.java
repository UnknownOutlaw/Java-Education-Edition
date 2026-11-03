package edu.chemistry.registry;

import edu.chemistry.EduMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

public final class EduSounds {
    static final List<SoundEvent> ALL = new ArrayList<>();
    public static final SoundEvent BALLOON_POP = create("entity.balloon.pop");
    public static final SoundEvent ELEMENT_CONSTRUCTOR_OPEN = create("block.element_constructor.open");
    public static final SoundEvent LAB_PRODUCT = create("block.lab_table.product");
    public static final SoundEvent LAB_FIZZ = create("block.lab_table.fizz");
    public static final SoundEvent SPARKLER_ACTIVE = create("item.sparkler.active");
    public static final SoundEvent GLOW_STICK_USE = create("item.glow_stick.use");
    public static final SoundEvent ICE_BOMB_HIT = create("entity.ice_bomb.hit");
    public static final SoundEvent CAMERA_TAKE_PICTURE = create("item.camera.take_picture");

    private static SoundEvent create(String name) {
        ResourceLocation id = EduMod.id(name);
        SoundEvent sound = new SoundEvent(id).setRegistryName(id);
        ALL.add(sound);
        return sound;
    }

    private EduSounds() {
    }
}
