package de.artemis.artemiscore.book.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;


/** Sent whenever a single advancement's completion state changes for a player, so book entries
 *  locked behind it unlock (or re-lock, after e.g. {@code /advancement revoke}) live. */
public record UnlockChangedPayload(ResourceLocation advancement, boolean unlocked) {
    public static final ResourceLocation ID = new ResourceLocation("artemiscore", "unlock_changed");

    void encode(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(advancement);
        buffer.writeBoolean(unlocked);
    }

    public static UnlockChangedPayload decode(FriendlyByteBuf buffer) {
        return new UnlockChangedPayload(buffer.readResourceLocation(), buffer.readBoolean());
    }
}
