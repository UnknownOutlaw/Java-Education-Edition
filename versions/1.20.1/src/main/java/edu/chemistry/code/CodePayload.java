package edu.chemistry.code;

import edu.chemistry.EduMod;
import edu.chemistry.network.EduPayload;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Code Builder messages between a player's game and the world's server, both ways: MakeCode's packets (JSON) wrapped
 * with the editor tab they belong to.
 */
public record CodePayload(String json) implements EduPayload {
    public static final ResourceLocation ID = EduMod.id("code");
    private static final int MAX_LENGTH = 1 << 20;

    public static CodePayload read(FriendlyByteBuf buf) {
        return new CodePayload(buf.readUtf(MAX_LENGTH));
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.json, MAX_LENGTH);
    }
}
