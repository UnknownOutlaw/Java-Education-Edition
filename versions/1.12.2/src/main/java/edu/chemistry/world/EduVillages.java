package edu.chemistry.world;

import edu.chemistry.EduMod;
import edu.chemistry.EduRules;
import edu.chemistry.registry.EduVillagers;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraft.world.gen.structure.template.TemplateManager;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

/**
 * Adds the Chemist's lab (assets/edu/structures/village/&lt;kind&gt;/chemist_lab.nbt) to villages, so new villages can build
 * one. The labs are Education Edition content, so villages only build them while the world has edu:education_features
 * on. Minecraft 1.12 has plains, desert, savanna and taiga villages (no snowy ones); each gets its own lab.
 */
public final class EduVillages {
    /** 1.12's village kinds, by its structure type number */
    private static final String[] KINDS = {"plains", "desert", "savanna", "taiga"};
    /** like vanilla's common small houses */
    public static final int WEIGHT = 15;

    private EduVillages() {
    }

    public static void init() {
        MapGenStructureIO.registerStructureComponent(ChemistLab.class, EduMod.MOD_ID + ":chemist_lab");
        VillagerRegistry.instance().registerVillageCreationHandler(new VillagerRegistry.IVillageCreationHandler() {
            @Override
            public StructureVillagePieces.PieceWeight getVillagePieceWeight(Random random, int size) {
                return new StructureVillagePieces.PieceWeight(ChemistLab.class, labsAllowed() ? WEIGHT : 0, labsAllowed() ? 1 : 0);
            }

            @Override
            public Class<?> getComponentClass() {
                return ChemistLab.class;
            }

            @Override
            public StructureVillagePieces.Village buildComponent(StructureVillagePieces.PieceWeight villagePiece, StructureVillagePieces.Start start,
                                                                  List<StructureComponent> pieces, Random random, int x, int y, int z,
                                                                  EnumFacing facing, int type) {
                return ChemistLab.create(start, pieces, random, x, y, z, facing, type);
            }
        });
    }

    /** whether villages may build labs right now: only while Education Edition is switched on in the world */
    public static boolean labsAllowed() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null) return false;
        WorldServer overworld = server.getWorld(0);
        return overworld != null && EduRules.on(overworld);
    }

    /** the lab for this kind of village; its entrance is on the template's north side (z = 0) */
    static Template template(World world, int kind) {
        TemplateManager manager = ((WorldServer) world).getStructureTemplateManager();
        String name = KINDS[Math.max(0, Math.min(KINDS.length - 1, kind))];
        return manager.get(world.getMinecraftServer(), EduMod.id("village/" + name + "/chemist_lab"));
    }

    /** the template's size, read without a world (for laying the village out) */
    private static final Map<String, int[]> SIZES = new java.util.HashMap<>();

    static int[] size(int kind) {
        String name = KINDS[Math.max(0, Math.min(KINDS.length - 1, kind))];
        return SIZES.computeIfAbsent(name, n -> {
            try (java.io.InputStream in = EduVillages.class.getResourceAsStream("/assets/edu/structures/village/" + n + "/chemist_lab.nbt")) {
                NBTTagCompound tag = net.minecraft.nbt.CompressedStreamTools.readCompressed(in);
                net.minecraft.nbt.NBTTagList s = tag.getTagList("size", 3);
                return new int[] {s.getIntAt(0), s.getIntAt(1), s.getIntAt(2)};
            } catch (Exception e) {
                return new int[] {9, 10, 9};
            }
        });
    }

    public static class ChemistLab extends StructureVillagePieces.Village {
        public ChemistLab() {
        }

        ChemistLab(StructureVillagePieces.Start start, int depth, EnumFacing facing) {
            super(start, depth);
            this.setCoordBaseMode(facing);
        }

        static ChemistLab create(StructureVillagePieces.Start start, List<StructureComponent> pieces, Random random, int x, int y, int z,
                                 EnumFacing facing, int type) {
            ChemistLab lab = new ChemistLab(start, type, facing);
            int[] size = size(lab.structureType);
            StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(x, y, z, 0, 0, 0, size[0], size[1], size[2], facing);
            if (!canVillageGoDeeper(box) || StructureComponent.findIntersecting(pieces, box) != null) return null;
            lab.boundingBox = box;
            return lab;
        }

        /** turns the template (entrance north) so its entrance faces the street */
        private Rotation rotation() {
            EnumFacing f = this.getCoordBaseMode();
            if (f == null) return Rotation.NONE;
            switch (f) {
                case NORTH:
                    return Rotation.CLOCKWISE_180;
                case WEST:
                    return Rotation.CLOCKWISE_90;
                case EAST:
                    return Rotation.COUNTERCLOCKWISE_90;
                default:
                    return Rotation.NONE;
            }
        }

        @Override
        public boolean addComponentParts(World world, Random random, StructureBoundingBox chunkBox) {
            if (this.averageGroundLvl < 0) {
                this.averageGroundLvl = this.getAverageGroundLevel(world, chunkBox);
                if (this.averageGroundLvl < 0) return true;
                // the template's bottom layer is the ground the lab stands on
                this.boundingBox.offset(0, this.averageGroundLvl - this.boundingBox.minY - 1, 0);
            }
            Template template = template(world, this.structureType);
            if (template == null) return true;
            Rotation rotation = this.rotation();
            PlacementSettings settings = new PlacementSettings().setRotation(rotation).setMirror(Mirror.NONE)
                .setBoundingBox(chunkBox).setIgnoreEntities(true);
            BlockPos size = template.getSize();
            // where the template's corner goes so that, turned, it fills the lab's box
            BlockPos far = Template.transformedBlockPos(settings, new BlockPos(size.getX() - 1, 0, size.getZ() - 1));
            int ox = this.boundingBox.minX - Math.min(0, far.getX());
            int oz = this.boundingBox.minZ - Math.min(0, far.getZ());
            BlockPos origin = new BlockPos(ox, this.boundingBox.minY, oz);
            template.addBlocksToWorld(world, origin, settings, 2);
            // clear the ground above, and fill under it, like the other village houses
            for (int lx = 0; lx < this.boundingBox.getXSize(); lx++) {
                for (int lz = 0; lz < this.boundingBox.getZSize(); lz++) {
                    this.replaceAirAndLiquidDownwards(world, this.getBiomeSpecificBlockState(net.minecraft.init.Blocks.COBBLESTONE.getDefaultState()),
                        lx, -1, lz, chunkBox);
                }
            }
            // the Chemist who works here
            this.spawnVillagers(world, chunkBox, this.boundingBox.getXSize() / 2, 1, this.boundingBox.getZSize() / 2, 1);
            return true;
        }

        @Override
        protected VillagerRegistry.VillagerProfession chooseForgeProfession(int count, VillagerRegistry.VillagerProfession prof) {
            return EduVillagers.CHEMIST != null ? EduVillagers.CHEMIST : prof;
        }
    }
}
