package edu.chemistry.block;

import edu.chemistry.EduPermissions;
import edu.chemistry.EduRules;
import edu.chemistry.item.EduHooks;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Education Edition's chalkboards: the slate (1x1), poster (2x1) and board (3x2). They go on top of a block (standing on
 * legs) or on the side of one (flat against it), hold more text than a sign, can be edited again by using them, and
 * World Builders can lock them so nobody else can edit or break them.
 *
 * <p>Every cell of a chalkboard is one of these blocks; its {@link ChalkboardTile} says which cell it is (left to right,
 * bottom to top, as seen from the front). Cell 0 is the bottom-left one and holds the text.
 */
public class ChalkboardBlock extends Block {
    public enum Size {
        SLATE("slate", 1, 1, 6, 85),
        POSTER("poster", 2, 1, 6, 182),
        BOARD("board", 3, 2, 15, 279);

        public final String name;
        public final int width;
        public final int height;
        /** lines of text, like Bedrock (6, 6 and 15) */
        public final int lines;
        /** how wide a line of text is, in font pixels (the editor box uses the same width) */
        public final int textWidth;

        Size(String name, int width, int height, int lines, int textWidth) {
            this.name = name;
            this.width = width;
            this.height = height;
            this.lines = lines;
            this.textWidth = textWidth;
        }

        public int cells() {
            return this.width * this.height;
        }
    }

    public static final PropertyDirection FACING = PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);
    /** true = on the side of a block, false = standing on top of one */
    public static final PropertyBool WALL = PropertyBool.create("wall");

    public final Size size;

    public ChalkboardBlock(Size size) {
        super(Material.ROCK, MapColor.BLACK);
        this.size = size;
        this.setHardness(1.15F);
        this.setResistance(EduBlock.resistance(1.0F));
        this.setSoundType(SoundType.STONE);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(WALL, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, new IProperty[] {FACING, WALL});
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3)).withProperty(WALL, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(WALL) ? 4 : 0);
    }

    public static boolean isWorldBuilder(EntityPlayer player) {
        return EduPermissions.isWorldBuilder(player);
    }

    // ------------------------------------------------------------------ layout

    /** the direction to the viewer's right when looking at the front */
    public static EnumFacing right(IBlockState state) {
        return state.getValue(FACING).rotateYCCW();
    }

    public static int part(IBlockAccess world, BlockPos pos) {
        TileEntity te = world.getTileEntity(pos);
        return te instanceof ChalkboardTile ? ((ChalkboardTile) te).getPart() : 0;
    }

    /** where cell {@code part} of the chalkboard whose bottom-left cell is {@code origin} goes */
    public static BlockPos cellPos(BlockPos origin, EnumFacing right, Size size, int part) {
        return origin.offset(right, part % size.width).up(part / size.width);
    }

    public BlockPos originOf(IBlockAccess world, BlockPos pos, IBlockState state) {
        int part = part(world, pos);
        return pos.offset(right(state), -(part % this.size.width)).down(part / this.size.width);
    }

    /** the tile entity holding this chalkboard's text, or null */
    public static ChalkboardTile entity(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof ChalkboardBlock)) return null;
        TileEntity te = world.getTileEntity(((ChalkboardBlock) state.getBlock()).originOf(world, pos, state));
        return te instanceof ChalkboardTile ? (ChalkboardTile) te : null;
    }

    // ------------------------------------------------------------------ placing

    /** the cell that goes where you put the chalkboard: the bottom-middle one of the board, the bottom-left of the others */
    public int placedPart() {
        return this.size == Size.BOARD ? 1 : 0;
    }

    /** whether a chalkboard of this size fits when put at {@code pos}: it grows up, and to the right (or both ways, the board) */
    public boolean fits(World world, BlockPos pos, IBlockState state) {
        BlockPos origin = pos.offset(right(state), -this.placedPart());
        for (int part = 0; part < this.size.cells(); part++) {
            if (part == this.placedPart()) continue;
            BlockPos p = cellPos(origin, right(state), this.size, part);
            if (p.getY() >= world.getHeight() || !world.getBlockState(p).getBlock().isReplaceable(world, p)) return false;
        }
        return true;
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return side != EnumFacing.DOWN && super.canPlaceBlockOnSide(world, pos, side);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing face, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        if (face == EnumFacing.UP || face == EnumFacing.DOWN) {
            return this.getDefaultState().withProperty(WALL, false).withProperty(FACING, placer.getHorizontalFacing().getOpposite());
        }
        return this.getDefaultState().withProperty(WALL, true).withProperty(FACING, face);
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        // standing slates turn to face you in 16 steps, like signs
        int rotation = MathHelper.floor((placer.rotationYaw + 180.0F) * 16.0F / 360.0F + 0.5) & 15;
        TileEntity placed = world.getTileEntity(pos);
        if (placed instanceof ChalkboardTile) ((ChalkboardTile) placed).setLayout(this.placedPart(), rotation);
        BlockPos start = pos.offset(right(state), -this.placedPart());
        // each cell is told which one it is before any of them checks its neighbours
        for (int part = 0; part < this.size.cells(); part++) {
            if (part == this.placedPart()) continue;
            BlockPos p = cellPos(start, right(state), this.size, part);
            world.setBlockState(p, state, 2);
            TileEntity te = world.getTileEntity(p);
            if (te instanceof ChalkboardTile) ((ChalkboardTile) te).setLayout(part, rotation);
        }
        for (int part = 0; part < this.size.cells(); part++) {
            if (part != this.placedPart()) world.notifyNeighborsRespectDebug(cellPos(start, right(state), this.size, part), this, false);
        }
        TileEntity origin = world.getTileEntity(start);
        // one a World Builder puts up stays put: only World Builders can break it
        if (placer instanceof EntityPlayer && origin instanceof ChalkboardTile) {
            ((ChalkboardTile) origin).setBuilderPlaced(isWorldBuilder((EntityPlayer) placer));
        }
        // Bedrock opens the editor as soon as you place one
        if (world.isRemote && placer instanceof EntityPlayer && EduHooks.isLocalPlayer.test(placer)) EduHooks.openChalkboard.accept(start);
    }

    /** if a cell of the same chalkboard is gone, the whole chalkboard goes */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote) return;
        BlockPos origin = this.originOf(world, pos, state);
        EnumFacing right = right(state);
        for (int part = 0; part < this.size.cells(); part++) {
            if (!cellPos(origin, right, this.size, part).equals(fromPos)) continue;
            IBlockState neighbor = world.getBlockState(fromPos);
            boolean intact = neighbor.getBlock() == this && part(world, fromPos) == part && neighbor.getValue(FACING) == state.getValue(FACING)
                && neighbor.getValue(WALL) == state.getValue(WALL);
            if (!intact) world.setBlockToAir(pos);
            return;
        }
    }

    // ------------------------------------------------------------------ using

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ChalkboardTile be = entity(world, pos);
        if (be == null) return false;
        if (world.isRemote && hand == EnumHand.MAIN_HAND) {
            if (!EduRules.clientEnabled) return true;
            if (be.isLocked() && !isWorldBuilder(player)) {
                TextComponentTranslation text = new TextComponentTranslation("message.edu.chalkboard_locked");
                text.getStyle().setColor(TextFormatting.RED);
                player.sendStatusMessage(text, true);
            } else {
                EduHooks.openChalkboard.accept(be.getPos());
            }
        }
        return true;
    }

    /** Locked chalkboards, and ones a World Builder placed, can only be broken by World Builders. */
    public static boolean protectedFrom(IBlockAccess world, BlockPos pos, EntityPlayer player) {
        ChalkboardTile be = entity(world, pos);
        return be != null && (be.isLocked() || be.isBuilderPlaced()) && !isWorldBuilder(player);
    }

    @Override
    public float getPlayerRelativeBlockHardness(IBlockState state, EntityPlayer player, World world, BlockPos pos) {
        if (protectedFrom(world, pos, player)) return 0.0F;
        return super.getPlayerRelativeBlockHardness(state, player, world, pos);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ChalkboardTile();
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    // ------------------------------------------------------------------ looks

    /** drawn by its tile entity renderer */
    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    private static AxisAlignedBB box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new AxisAlignedBB(x0 / 16.0, y0 / 16.0, z0 / 16.0, x1 / 16.0, y1 / 16.0, z1 / 16.0);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (state.getValue(WALL)) {
            // a wall chalkboard stops 4px above the bottom of its lowest row
            double low = part(world, pos) / this.size.width == 0 ? 4 : 0;
            switch (state.getValue(FACING)) {
                case NORTH:
                    return box(0, low, 15, 16, 16, 16);
                case SOUTH:
                    return box(0, low, 0, 16, 16, 1);
                case WEST:
                    return box(15, low, 0, 16, 16, 16);
                default:
                    return box(0, low, 0, 1, 16, 16);
            }
        }
        if (this.size == Size.SLATE) return box(3, 0, 3, 13, 16, 13);
        return state.getValue(FACING).getAxis() == EnumFacing.Axis.Z ? box(0, 0, 7, 16, 16, 9) : box(7, 0, 0, 9, 16, 16);
    }

    /** you can walk through chalkboards */
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(FACING)));
    }
}
