package edu.chemistry.block;

import edu.chemistry.EduMod;
import edu.chemistry.EduRules;
import edu.chemistry.menu.EduGuiHandler;
import edu.chemistry.registry.EduSounds;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** The four Education chemistry stations. They work like a crafting table: items go back to the player on close. */
public class ChemistryTableBlock extends BlockHorizontal {
    public enum Kind {
        ELEMENT_CONSTRUCTOR(EduGuiHandler.ELEMENT_CONSTRUCTOR),
        COMPOUND_CREATOR(EduGuiHandler.COMPOUND_CREATOR),
        LAB_TABLE(EduGuiHandler.LAB_TABLE),
        MATERIAL_REDUCER(EduGuiHandler.MATERIAL_REDUCER);

        public final int gui;

        Kind(int gui) {
            this.gui = gui;
        }
    }

    private final Kind kind;

    public ChemistryTableBlock(Kind kind, MapColor color, boolean opaque) {
        super(Material.IRON, color);
        this.kind = kind;
        this.opaque = opaque;
        this.setHardness(2.5F);
        this.setResistance(EduBlock.resistance(2.5F));
        this.setSoundType(SoundType.METAL);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    private final boolean opaque;

    public Kind kind() {
        return this.kind;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(FACING)));
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return this.opaque;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return this.opaque;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            if (!EduRules.enabled(world)) {
                EduRules.tellDisabled((EntityPlayerMP) player);
                return true;
            }
            player.openGui(EduMod.INSTANCE, this.kind.gui, world, pos.getX(), pos.getY(), pos.getZ());
            if (this.kind == Kind.ELEMENT_CONSTRUCTOR) {
                world.playSound(null, pos, EduSounds.ELEMENT_CONSTRUCTOR_OPEN, SoundCategory.BLOCKS, 0.25F, 1.4F);
            }
        }
        return true;
    }
}
