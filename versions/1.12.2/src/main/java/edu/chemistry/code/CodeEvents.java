package edu.chemistry.code;

import com.google.gson.JsonObject;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Game events for MakeCode programs, in Education's format (only sent when a program is listening). */
public final class CodeEvents {
    /** the player's movement since the last travel event */
    static final class Tracker {
        Vec3d last;
        double travelled;
        int method = -1;
        int sinceEvent;
        double lastVy;
    }

    private static JsonObject block(IBlockState state) {
        BedrockNames.Ref ref = BedrockNames.bedrock(state);
        JsonObject b = new JsonObject();
        b.addProperty("id", ref.id);
        b.addProperty("aux", ref.aux);
        b.addProperty("namespace", "minecraft");
        JsonObject body = new JsonObject();
        body.add("block", b);
        return body;
    }

    private static JsonObject item(ItemStack stack) {
        BedrockNames.Ref ref = BedrockNames.bedrock(stack);
        JsonObject i = new JsonObject();
        i.addProperty("id", ref.id);
        i.addProperty("aux", ref.aux);
        i.addProperty("namespace", "minecraft");
        return i;
    }

    public static void chat(EntityPlayerMP player, String message) {
        if (!CodeConnection.wants(player, "PlayerMessage")) return;
        JsonObject body = new JsonObject();
        body.addProperty("type", "chat");
        body.addProperty("message", message);
        body.addProperty("sender", BedrockCommands.playerName(player));
        body.addProperty("receiver", "");
        CodeConnection.event(player, "PlayerMessage", body);
    }

    public static void blockBroken(EntityPlayerMP player, IBlockState state) {
        if (CodeConnection.wants(player, "BlockBroken")) CodeConnection.event(player, "BlockBroken", block(state));
    }

    public static void blockPlaced(EntityPlayerMP player, IBlockState state) {
        if (CodeConnection.wants(player, "BlockPlaced")) CodeConnection.event(player, "BlockPlaced", block(state));
    }

    public static void died(EntityPlayerMP player) {
        if (CodeConnection.wants(player, "PlayerDied")) CodeConnection.event(player, "PlayerDied", new JsonObject());
    }

    public static void mobKilled(EntityPlayerMP killer, EntityLivingBase victim) {
        if (victim instanceof EntityPlayer || !CodeConnection.wants(killer, "MobKilled")) return;
        JsonObject v = new JsonObject();
        v.addProperty("type", BedrockNames.bedrock(victim));
        v.addProperty("id", victim.getEntityId());
        JsonObject body = new JsonObject();
        body.add("victim", v);
        CodeConnection.event(killer, "MobKilled", body);
    }

    /** right-clicking with an item (not placing it) */
    public static void itemInteracted(EntityPlayerMP player, ItemStack stack) {
        if (stack.isEmpty() || !CodeConnection.wants(player, "ItemInteracted")) return;
        JsonObject body = new JsonObject();
        body.addProperty("method", 0);
        body.add("item", item(stack));
        CodeConnection.event(player, "ItemInteracted", body);
    }

    /** a bow fired (MakeCode's "on arrow shot") */
    public static void arrowShot(EntityPlayerMP player, ItemStack bow) {
        if (!CodeConnection.wants(player, "ItemUsed")) return;
        JsonObject body = new JsonObject();
        body.addProperty("useMethod", 5);
        body.add("item", item(bow));
        CodeConnection.event(player, "ItemUsed", body);
    }

    /** every tick while a program listens: how the player travels, teleports and bounces */
    static void tick(EntityPlayerMP player, Tracker t) {
        Vec3d pos = player.getPositionVector();
        double vy = player.motionY;
        if (t.last == null) {
            t.last = pos;
            t.lastVy = vy;
            return;
        }
        double moved = pos.distanceTo(t.last);
        t.last = pos;
        t.sinceEvent++;
        if (moved > 10.0) {
            CodeConnection.event(player, "PlayerTeleported", new JsonObject());
            travelled(player, 11);
            t.travelled = 0;
            t.lastVy = vy;
            return;
        }
        // bouncing off a slime block: falling, then going up again with slime underfoot
        if (t.lastVy < -0.1 && vy > 0.1 && player.world.getBlockState(new BlockPos(player).down()).getBlock() == Blocks.SLIME_BLOCK) {
            CodeConnection.event(player, "PlayerBounced", new JsonObject());
            travelled(player, 9);
        }
        t.lastVy = vy;
        int method = method(player);
        if (method != t.method) {
            t.method = method;
            t.travelled = 0;
        }
        t.travelled += moved;
        if (t.travelled >= 1.0 && t.sinceEvent >= 5) {
            t.travelled = 0;
            t.sinceEvent = 0;
            travelled(player, method);
        }
    }

    private static void travelled(EntityPlayerMP player, int method) {
        if (!CodeConnection.wants(player, "PlayerTravelled")) return;
        JsonObject body = new JsonObject();
        body.addProperty("travelMethod", method);
        body.addProperty("isUnderwater", player.isInsideOfMaterial(Material.WATER));
        CodeConnection.event(player, "PlayerTravelled", body);
    }

    /** Bedrock's travel methods: 0 walk, 1 swim, 2 fall, 3 climb, 4 swim in lava, 5 fly, 6 ride, 7 sneak, 8 sprint */
    private static int method(EntityPlayerMP player) {
        if (player.isRiding()) return 6;
        if (player.capabilities.isFlying || player.isElytraFlying()) return 5;
        if (player.isInLava()) return 4;
        if (player.isInWater()) return 1;
        if (player.isOnLadder() && !player.onGround) return 3;
        if (!player.onGround) return 2;
        if (player.isSneaking()) return 7;
        if (player.isSprinting()) return 8;
        return 0;
    }

    private CodeEvents() {
    }
}
