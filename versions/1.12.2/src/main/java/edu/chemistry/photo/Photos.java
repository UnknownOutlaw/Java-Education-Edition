package edu.chemistry.photo;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Photo items carry their picture with them (a JPEG in the item's NBT), so a photo can be given to other players, put
 * in chests and added to anyone's portfolio.
 */
public final class Photos {
    public static final String KEY_IMAGE = "edu_photo";
    public static final String KEY_CAPTION = "edu_caption";
    public static final String KEY_ID = "edu_photo_id";
    /** largest picture a photo item may carry */
    public static final int MAX_BYTES = 256 * 1024;

    public static void write(ItemStack stack, String id, byte[] image, String caption) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setString(KEY_ID, id);
        tag.setByteArray(KEY_IMAGE, image);
        tag.setString(KEY_CAPTION, caption);
        stack.setTagCompound(tag);
    }

    private static NBTTagCompound tag(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
    }

    /** the picture, or null */
    public static byte[] image(ItemStack stack) {
        NBTTagCompound tag = tag(stack);
        return tag.hasKey(KEY_IMAGE, 7) ? tag.getByteArray(KEY_IMAGE) : null;
    }

    public static String caption(ItemStack stack) {
        return tag(stack).getString(KEY_CAPTION);
    }

    public static String id(ItemStack stack) {
        return tag(stack).getString(KEY_ID);
    }

    /** whether these bytes look like a PNG */
    public static boolean isPng(byte[] b) {
        return b.length > 8 && b[0] == (byte) 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
    }

    /** whether these bytes look like a JPEG */
    public static boolean isJpeg(byte[] b) {
        return b.length > 4 && b[0] == (byte) 0xFF && b[1] == (byte) 0xD8 && b[2] == (byte) 0xFF;
    }

    private Photos() {
    }
}
