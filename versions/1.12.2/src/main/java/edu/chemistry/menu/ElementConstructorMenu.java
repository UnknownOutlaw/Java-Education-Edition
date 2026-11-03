package edu.chemistry.menu;

import edu.chemistry.data.ChemData;
import edu.chemistry.data.Chemistry;
import edu.chemistry.registry.EduBlocks;
import edu.chemistry.registry.EduItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Pick a number of protons, neutrons and electrons to build an element (or one of its isotopes).
 * Put an element in the output slot to see what it is made of.
 */
public class ElementConstructorMenu extends EduMenu {
    public static final int PROTONS = 0;
    public static final int NEUTRONS = 1;
    public static final int ELECTRONS = 2;
    // Bedrock layout (250x220): sliders on the left, Bohr model + microscope + output on the right, inventory bottom right
    public static final int OUTPUT_X = 212;
    public static final int OUTPUT_Y = 90;
    public static final int INV_X = 84;
    public static final int INV_Y = 139;

    private final InventoryBasic output = new InventoryBasic("output", false, 1);
    private final Slot outputSlot;
    private boolean updating;

    public ElementConstructorMenu(EntityPlayer player, World world, BlockPos pos) {
        super(player, world, pos, EduBlocks.ELEMENT_CONSTRUCTOR, 3);
        this.outputSlot = this.addSlotToContainer(new Slot(this.output, 0, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return Chemistry.atomicNumber(stack) > 0;
            }

            @Override
            public void onSlotChanged() {
                super.onSlotChanged();
                ElementConstructorMenu.this.onOutputChanged();
            }

            @Override
            public ItemStack onTake(EntityPlayer p, ItemStack stack) {
                ItemStack r = super.onTake(p, stack);
                if (!p.world.isRemote) {
                    p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.3F, 1.6F);
                }
                ElementConstructorMenu.this.refreshOutput();
                return r;
            }
        });
        this.addPlayerInventory(player.inventory, INV_X, INV_Y);
    }

    public int value(int which) {
        return this.get(which);
    }

    public static int max(int which) {
        switch (which) {
            case PROTONS:
                return Chemistry.MAX_PROTONS;
            case NEUTRONS:
                return Chemistry.MAX_NEUTRONS;
            default:
                return Chemistry.MAX_ELECTRONS;
        }
    }

    /** Button ids: which * 1000 + value */
    public static int buttonId(int which, int value) {
        return which * 1000 + value;
    }

    @Override
    public boolean clickButton(EntityPlayer player, int buttonId) {
        int which = buttonId / 1000;
        int value = buttonId % 1000;
        if (which < 0 || which > 2 || value < 0) return false;
        this.set(which, Math.min(value, max(which)));
        this.refreshOutput();
        return true;
    }

    /** -1 if the current particles don't make an element */
    public int currentElement() {
        return Chemistry.construct(this.get(PROTONS), this.get(NEUTRONS), this.get(ELECTRONS));
    }

    public boolean isIsotope() {
        int z = this.currentElement();
        return z > 0 && this.get(NEUTRONS) != Chemistry.mainNeutrons(z);
    }

    private void refreshOutput() {
        if (this.isClient()) return;
        this.updating = true;
        int z = this.currentElement();
        this.output.setInventorySlotContents(0, z > 0 ? new ItemStack(EduItems.ELEMENTS[z]) : ItemStack.EMPTY);
        this.updating = false;
        this.detectAndSendChanges();
    }

    /** A player dropped an element into the output: show its particles and hand the element back. */
    private void onOutputChanged() {
        if (this.updating || this.isClient()) return;
        ItemStack placed = this.output.getStackInSlot(0);
        int z = Chemistry.atomicNumber(placed);
        if (z <= 0) return;
        if (placed.getCount() == 1 && this.currentElement() == z) return;
        this.set(PROTONS, z);
        this.set(ELECTRONS, z);
        this.set(NEUTRONS, Chemistry.mainNeutrons(z));
        this.updating = true;
        this.output.setInventorySlotContents(0, ItemStack.EMPTY);
        this.updating = false;
        this.giveBack(placed);
        this.refreshOutput();
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        if (index == 0) {
            // shift-click builds a full stack
            ItemStack full = stack.copy();
            full.setCount(stack.getMaxStackSize());
            if (!this.mergeItemStack(full, 1, 37, true)) return ItemStack.EMPTY;
            this.refreshOutput();
            return ItemStack.EMPTY;
        }
        if (Chemistry.atomicNumber(stack) > 0 && !this.outputSlot.getHasStack()) {
            ItemStack one = stack.splitStack(1);
            this.outputSlot.putStack(one);
            slot.onSlotChanged();
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        // the constructed element is free and just disappears
        this.output.setInventorySlotContents(0, ItemStack.EMPTY);
    }

    public static String symbol(int z) {
        return z >= 0 && z < ChemData.SYMBOLS.length ? ChemData.SYMBOLS[z] : "?";
    }
}
