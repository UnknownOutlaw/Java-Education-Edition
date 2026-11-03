package edu.chemistry.photo;

import edu.chemistry.EduRules;
import edu.chemistry.network.EduNetwork;
import edu.chemistry.registry.EduItems;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Portfolio to inventory messages from the client: saving a portfolio picture as a photo item sends its picture (the
 * mod's channel sends big messages in parts); adding a photo item to the portfolio asks the server to take that item.
 */
public final class PhotoNetwork {
    public static final String UPLOAD = "photo_up";
    public static final String TAKE = "photo_take";

    public static NBTTagCompound upload(String id, byte[] image, String caption) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("id", id);
        t.setString("caption", caption);
        t.setByteArray("image", image);
        return t;
    }

    public static NBTTagCompound take(int slot, String id) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("slot", slot);
        t.setString("id", id);
        return t;
    }

    public static void register() {
        EduNetwork.onServer(UPLOAD, PhotoNetwork::onUpload);
        EduNetwork.onServer(TAKE, PhotoNetwork::onTake);
    }

    private static void onUpload(EntityPlayerMP player, NBTTagCompound t) {
        if (!EduRules.enabled(player.world)) return;
        byte[] image = t.getByteArray("image");
        if (image.length > Photos.MAX_BYTES || !Photos.isPng(image) && !Photos.isJpeg(image)) return;
        String caption = t.getString("caption");
        if (caption.length() > 1000) caption = caption.substring(0, 1000);
        String id = t.getString("id").isEmpty() ? UUID.randomUUID().toString() : t.getString("id");
        ItemStack photo = new ItemStack(EduItems.PHOTO);
        Photos.write(photo, id, image, caption);
        if (!player.inventory.addItemStackToInventory(photo)) player.dropItem(photo, false);
        player.inventoryContainer.detectAndSendChanges();
    }

    private static void onTake(EntityPlayerMP player, NBTTagCompound t) {
        if (!EduRules.enabled(player.world)) return;
        int slot = t.getInteger("slot");
        if (slot < 0 || slot >= player.inventory.getSizeInventory()) return;
        ItemStack stack = player.inventory.getStackInSlot(slot);
        if (stack.getItem() != EduItems.PHOTO || !Photos.id(stack).equals(t.getString("id"))) return;
        stack.shrink(1);
        player.inventoryContainer.detectAndSendChanges();
    }

    private PhotoNetwork() {
    }
}
