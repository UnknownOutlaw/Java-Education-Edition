package edu.chemistry.agent;

import edu.chemistry.EduMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.util.ITeleporter;

/**
 * Keeps track of whose Agent is whose. Each player has at most one Agent; the player remembers it (and where it was
 * last) in two tags, so it's found again after the player or the Agent has been away. While its player is online the
 * Agent keeps the chunks around it loaded (with a Forge chunk ticket), so it keeps working even far from its player.
 */
public final class Agents {
    /** player tag: "edu_agent:" + the Agent's UUID */
    private static final String AGENT_TAG = "edu_agent:";
    /** player tag: "edu_agent_at|" + dimension + "|" + chunk x + "|" + chunk z */
    private static final String WHERE_TAG = "edu_agent_at|";
    /** how long (ticks) a teleport waits for an Agent whose chunk is still loading */
    private static final int PENDING_TICKS = 100;

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Long> MISSING = new HashMap<>();
    /** each owner's chunk ticket, and the chunk it holds */
    private static final Map<UUID, ForgeChunkManager.Ticket> TICKETS = new HashMap<>();
    private static final Map<UUID, ChunkPos> HELD = new HashMap<>();

    private static final class Pending {
        final int dimension;
        final Vec3d pos;
        final EnumFacing facing;
        final long until;

        Pending(int dimension, Vec3d pos, EnumFacing facing, long until) {
            this.dimension = dimension;
            this.pos = pos;
            this.facing = facing;
            this.until = until;
        }
    }

    public static void init() {
        // tickets from the last time the world was open: let them go (the Agents take new ones when they need them)
        ForgeChunkManager.setForcedChunkLoadingCallback(EduMod.INSTANCE, (tickets, world) -> {
            for (ForgeChunkManager.Ticket t : tickets) ForgeChunkManager.releaseTicket(t);
        });
    }

    private static MinecraftServer server(World world) {
        return world.getMinecraftServer();
    }

    /** holds the chunks around {@code chunk} loaded for this owner (one spot at a time) */
    private static void keepLoaded(UUID owner, WorldServer world, ChunkPos chunk) {
        ForgeChunkManager.Ticket ticket = TICKETS.get(owner);
        if (ticket != null && ticket.world != world) {
            ForgeChunkManager.releaseTicket(ticket);
            TICKETS.remove(owner);
            HELD.remove(owner);
            ticket = null;
        }
        if (chunk.equals(HELD.get(owner))) return;
        if (ticket == null) {
            ticket = ForgeChunkManager.requestTicket(EduMod.INSTANCE, world, ForgeChunkManager.Type.NORMAL);
            if (ticket == null) return;
            TICKETS.put(owner, ticket);
        }
        for (ChunkPos c : new ArrayList<>(ticket.getChunkList())) ForgeChunkManager.unforceChunk(ticket, c);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) ForgeChunkManager.forceChunk(ticket, new ChunkPos(chunk.x + dx, chunk.z + dz));
        }
        HELD.put(owner, chunk);
    }

    private static void letGo(UUID owner) {
        ForgeChunkManager.Ticket ticket = TICKETS.remove(owner);
        HELD.remove(owner);
        if (ticket != null) ForgeChunkManager.releaseTicket(ticket);
    }

    // ---------------------------------------------------------------- tags

    private static UUID agentId(EntityPlayerMP player) {
        for (String tag : player.getTags()) {
            if (!tag.startsWith(AGENT_TAG)) continue;
            try {
                return UUID.fromString(tag.substring(AGENT_TAG.length()));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return null;
    }

    private static void setAgentId(EntityPlayerMP player, UUID id) {
        List<String> old = new ArrayList<>();
        for (String t : player.getTags()) if (t.startsWith(AGENT_TAG)) old.add(t);
        for (String t : old) player.removeTag(t);
        if (id != null) player.addTag(AGENT_TAG + id);
    }

    private static String where(EntityPlayerMP player) {
        for (String tag : player.getTags()) if (tag.startsWith(WHERE_TAG)) return tag;
        return null;
    }

    private static void setWhere(EntityPlayerMP player, String tag) {
        String old = where(player);
        if (old != null && old.equals(tag)) return;
        if (old != null) player.removeTag(old);
        if (tag != null) player.addTag(tag);
    }

    private static String whereTag(World world, BlockPos pos) {
        return WHERE_TAG + world.provider.getDimension() + "|" + (pos.getX() >> 4) + "|" + (pos.getZ() >> 4);
    }

    /** loads the chunks where the player's Agent was last seen (so it shows up and can be found) */
    private static boolean loadLastSeen(EntityPlayerMP player) {
        String tag = where(player);
        if (tag == null) return false;
        String[] parts = tag.substring(WHERE_TAG.length()).split("\\|");
        if (parts.length != 3) return false;
        try {
            WorldServer world = player.server.getWorld(Integer.parseInt(parts[0]));
            if (world == null) return false;
            keepLoaded(player.getUniqueID(), world, new ChunkPos(Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- finding

    /** the player's Agent, if it's loaded */
    public static AgentEntity find(EntityPlayerMP player) {
        UUID id = agentId(player);
        if (id == null) return null;
        for (WorldServer world : player.server.worlds) {
            Entity entity = world.getEntityFromUuid(id);
            if (entity instanceof AgentEntity && !entity.isDead && ((AgentEntity) entity).isOwner(player)) return (AgentEntity) entity;
        }
        return null;
    }

    /** what looking for a player's Agent found: the Agent, or that it's still loading, or that there isn't one */
    public static final class Lookup {
        public final AgentEntity agent;
        public final boolean loading;

        Lookup(AgentEntity agent, boolean loading) {
            this.agent = agent;
            this.loading = loading;
        }
    }

    /**
     * Looks for the player's Agent. One that isn't loaded gets its chunks loaded; one that still hasn't turned up a few
     * seconds later is gone (removed while its player was away), and the player is free to get a new one.
     */
    public static Lookup lookup(EntityPlayerMP player) {
        UUID owner = player.getUniqueID();
        AgentEntity agent = find(player);
        if (agent != null) {
            MISSING.remove(owner);
            return new Lookup(agent, false);
        }
        if (agentId(player) == null) return new Lookup(null, false);
        long now = player.server.getTickCounter();
        Long since = MISSING.putIfAbsent(owner, now);
        if ((since != null && now - since > PENDING_TICKS) || !loadLastSeen(player)) {
            MISSING.remove(owner);
            PENDING.remove(owner);
            setAgentId(player, null);
            setWhere(player, null);
            return new Lookup(null, false);
        }
        return new Lookup(null, true);
    }

    /**
     * Brings the player's Agent to {@code pos} facing {@code facing}, making one if the player hasn't got one. When the
     * Agent is somewhere not loaded right now, its chunk is loaded and it comes over as soon as it's there.
     */
    public static boolean summon(EntityPlayerMP player, WorldServer world, Vec3d pos, EnumFacing facing) {
        Lookup found = lookup(player);
        long now = world.getMinecraftServer().getTickCounter();
        if (found.agent != null) {
            PENDING.remove(player.getUniqueID());
            return teleport(found.agent, world, pos, facing);
        }
        if (found.loading) {
            PENDING.put(player.getUniqueID(), new Pending(world.provider.getDimension(), pos, facing, now + PENDING_TICKS));
            return true;
        }
        // no Agent yet: make one
        AgentEntity agent = new AgentEntity(world);
        agent.setOwner(player);
        agent.setLocationAndAngles(pos.x, pos.y, pos.z, facing.getHorizontalAngle(), 0.0F);
        if (!world.spawnEntity(agent)) return false;
        PENDING.remove(player.getUniqueID());
        setAgentId(player, agent.getUniqueID());
        setWhere(player, whereTag(world, agent.getPosition()));
        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.NEUTRAL, 0.5F, 1.0F);
        return true;
    }

    private static boolean teleport(AgentEntity agent, WorldServer world, Vec3d pos, EnumFacing facing) {
        if (agent.world == world) {
            agent.setPositionAndUpdate(pos.x, pos.y, pos.z);
            agent.face(facing);
            moved(agent);
            return true;
        }
        float yaw = facing.getHorizontalAngle();
        agent.changingDimension = true;
        Entity moved = agent.changeDimension(world.provider.getDimension(), new ITeleporter() {
            @Override
            public void placeEntity(World w, Entity entity, float y) {
                entity.setLocationAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
                entity.motionX = 0.0;
                entity.motionY = 0.0;
                entity.motionZ = 0.0;
            }

            @Override
            public boolean isVanilla() {
                return false;
            }
        });
        agent.changingDimension = false;
        if (moved instanceof AgentEntity) moved(((AgentEntity) moved));
        return moved != null;
    }

    /** called every tick by each Agent: a teleport may be waiting for it (its chunk was loaded for one) */
    static void applyPending(AgentEntity agent, WorldServer world) {
        if (PENDING.isEmpty() || agent.owner() == null) return;
        Pending pending = PENDING.remove(agent.owner());
        if (pending == null || pending.until < world.getMinecraftServer().getTickCounter()) return;
        WorldServer to = world.getMinecraftServer().getWorld(pending.dimension);
        if (to != null) teleport(agent, to, pending.pos, pending.facing);
    }

    /**
     * Once a second: an Agent its player has replaced (or never had) goes away and leaves its things behind; otherwise
     * it keeps its chunks loaded while its player is online and tells the player where it is.
     */
    static void upkeep(AgentEntity agent, WorldServer world) {
        UUID owner = agent.owner();
        if (owner == null) return;
        MISSING.remove(owner);
        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayerByUUID(owner);
        if (player == null) {
            letGo(owner);
            return;
        }
        UUID id = agentId(player);
        if (id == null) {
            // the player lost track of it (its tags were cleared): it's theirs again
            setAgentId(player, agent.getUniqueID());
        } else if (!id.equals(agent.getUniqueID())) {
            InventoryHelper.dropInventoryItems(world, agent.getPosition(), agent.inventory());
            agent.replaced = true;
            agent.setDead();
            return;
        }
        keepLoaded(owner, world, new ChunkPos(agent.getPosition()));
        setWhere(player, whereTag(world, agent.getPosition()));
    }

    /** the Agent stepped somewhere new: keep the chunks there loaded too, so it can carry on far from its player */
    static void moved(AgentEntity agent) {
        if (agent.owner() == null || !(agent.world instanceof WorldServer)) return;
        WorldServer world = (WorldServer) agent.world;
        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayerByUUID(agent.owner());
        if (player == null) return;
        keepLoaded(agent.owner(), world, new ChunkPos(agent.getPosition()));
        setWhere(player, whereTag(world, agent.getPosition()));
    }

    /** the Agent is gone for good (killed or removed): its player no longer has one */
    static void forget(AgentEntity agent) {
        UUID owner = agent.owner();
        if (owner == null || !(agent.world instanceof WorldServer)) return;
        EntityPlayerMP player = server(agent.world).getPlayerList().getPlayerByUUID(owner);
        if (player == null) return;
        UUID id = agentId(player);
        if (id != null && id.equals(agent.getUniqueID())) {
            setAgentId(player, null);
            setWhere(player, null);
            PENDING.remove(owner);
            letGo(owner);
        }
    }

    /** a player joining loads the chunks where they left their Agent, so it's there to carry on */
    public static void onJoin(EntityPlayerMP player) {
        loadLastSeen(player);
    }

    /** a player leaving lets the Agent's chunks go */
    public static void onLeave(EntityPlayerMP player) {
        letGo(player.getUniqueID());
    }

    /** a new world starts with nothing waiting */
    public static void reset() {
        PENDING.clear();
        MISSING.clear();
        TICKETS.clear();
        HELD.clear();
    }

    private Agents() {
    }
}
