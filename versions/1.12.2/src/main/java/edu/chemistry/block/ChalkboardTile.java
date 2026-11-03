package edu.chemistry.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Every cell of a chalkboard keeps which cell it is (and a standing slate its turn); the bottom-left cell (part 0) also
 * keeps the text and the lock. (Minecraft 1.12's blocks only have 16 data values, too few for all of that.)
 */
public class ChalkboardTile extends TileEntity {
    public static final int MAX_LENGTH = 1000;
    private int part;
    private int rotation;
    private String text = "";
    private boolean locked;
    /** placed by a World Builder: only World Builders can break it */
    private boolean builderPlaced;

    public int getPart() {
        return this.part;
    }

    public int getRotation() {
        return this.rotation;
    }

    public void setLayout(int part, int rotation) {
        this.part = part;
        this.rotation = rotation;
        this.sync();
    }

    public String getText() {
        return this.text;
    }

    public boolean isLocked() {
        return this.locked;
    }

    public boolean isBuilderPlaced() {
        return this.builderPlaced;
    }

    public void setBuilderPlaced(boolean builderPlaced) {
        this.builderPlaced = builderPlaced;
        this.markDirty();
    }

    public ChalkboardBlock.Size size() {
        return this.getBlockType() instanceof ChalkboardBlock ? ((ChalkboardBlock) this.getBlockType()).size : ChalkboardBlock.Size.SLATE;
    }

    /** Server side: store new text and lock, then send them to everyone watching. */
    public void update(String text, boolean locked) {
        this.text = text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text;
        this.locked = locked;
        this.sync();
    }

    private void sync() {
        this.markDirty();
        if (this.world != null && !this.world.isRemote) {
            IBlockState state = this.world.getBlockState(this.pos);
            this.world.notifyBlockUpdate(this.pos, state, state, 3);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.part = tag.getInteger("part");
        this.rotation = tag.getInteger("rotation");
        this.text = tag.getString("text");
        this.locked = tag.getBoolean("locked");
        this.builderPlaced = !tag.hasKey("builder_placed") || tag.getBoolean("builder_placed");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("part", this.part);
        tag.setInteger("rotation", this.rotation);
        if (this.part == 0) {
            tag.setString("text", this.text);
            tag.setBoolean("locked", this.locked);
            tag.setBoolean("builder_placed", this.builderPlaced);
        }
        return tag;
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return this.writeToNBT(new NBTTagCompound());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        this.readFromNBT(packet.getNbtCompound());
    }

    /** the cells keep their tile entity when only the data value changes */
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    /** the whole chalkboard is drawn from its bottom-left cell */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(3.0);
    }
}
