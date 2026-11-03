package edu.chemistry.menu;

import edu.chemistry.network.EduNetwork;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * What the four chemistry tables' menus share: numbers kept in step with the client (like the newer game's data slots),
 * buttons with any id (1.12's own button packet only carries a byte, so they go over the mod's channel), the player's
 * inventory, and closing when the player walks away from the table.
 */
public abstract class EduMenu extends Container {
    public static final String BUTTON = "menu_button";

    protected final EntityPlayer player;
    protected final World world;
    /** null when opened without a table (never, in practice) */
    protected final BlockPos pos;
    private final Block block;
    private final int[] data;
    private final int[] sent;

    protected EduMenu(EntityPlayer player, World world, BlockPos pos, Block block, int dataSlots) {
        this.player = player;
        this.world = world;
        this.pos = pos;
        this.block = block;
        this.data = new int[dataSlots];
        this.sent = new int[dataSlots];
        java.util.Arrays.fill(this.sent, Integer.MIN_VALUE);
    }

    public static void registerNetwork() {
        EduNetwork.onServer(BUTTON, (player, tag) -> {
            Container c = player.openContainer;
            if (c instanceof EduMenu && c.windowId == tag.getInteger("window")) {
                ((EduMenu) c).clickButton(player, tag.getInteger("id"));
                c.detectAndSendChanges();
            }
        });
    }

    /** client: press one of this menu's buttons (the client runs it too, so the screen updates straight away) */
    public void pressButton(int id) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("window", this.windowId);
        tag.setInteger("id", id);
        EduNetwork.toServer(BUTTON, tag);
    }

    public boolean clickButton(EntityPlayer player, int id) {
        return false;
    }

    protected int get(int slot) {
        return this.data[slot];
    }

    protected void set(int slot, int value) {
        this.data[slot] = value;
    }

    protected boolean isClient() {
        return this.world.isRemote;
    }

    @Override
    public void addListener(IContainerListener listener) {
        super.addListener(listener);
        for (int i = 0; i < this.data.length; i++) listener.sendWindowProperty(this, i, this.data[i]);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (int i = 0; i < this.data.length; i++) {
            if (this.sent[i] != this.data[i]) {
                for (IContainerListener l : this.listeners) l.sendWindowProperty(this, i, this.data[i]);
                this.sent[i] = this.data[i];
            }
        }
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id >= 0 && id < this.data.length) this.data[id] = value;
    }

    /** the player's inventory (three rows) and hotbar, like vanilla menus lay them out */
    protected void addPlayerInventory(InventoryPlayer inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlotToContainer(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlotToContainer(new Slot(inventory, col, x + col * 18, y + 58));
    }

    protected void giveBack(ItemStack stack) {
        if (!stack.isEmpty()) ItemHandlerHelper.giveItemToPlayer(this.player, stack);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        if (this.pos == null) return true;
        return this.world.getBlockState(this.pos).getBlock() == this.block
            && player.getDistanceSq(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }
}
