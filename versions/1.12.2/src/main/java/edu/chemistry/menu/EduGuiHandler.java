package edu.chemistry.menu;

import edu.chemistry.EduMod;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** Opens the chemistry tables' menus on the server and their screens on the client. */
public class EduGuiHandler implements IGuiHandler {
    public static final int ELEMENT_CONSTRUCTOR = 0;
    public static final int COMPOUND_CREATOR = 1;
    public static final int LAB_TABLE = 2;
    public static final int MATERIAL_REDUCER = 3;

    public static EduMenu menu(int id, EntityPlayer player, World world, BlockPos pos) {
        switch (id) {
            case ELEMENT_CONSTRUCTOR:
                return new ElementConstructorMenu(player, world, pos);
            case COMPOUND_CREATOR:
                return new CompoundCreatorMenu(player, world, pos);
            case LAB_TABLE:
                return new LabTableMenu(player, world, pos);
            case MATERIAL_REDUCER:
                return new MaterialReducerMenu(player, world, pos);
            default:
                return null;
        }
    }

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return menu(id, player, world, new BlockPos(x, y, z));
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        EduMenu menu = menu(id, player, world, new BlockPos(x, y, z));
        return menu == null ? null : EduMod.PROXY.screen(id, menu);
    }
}
