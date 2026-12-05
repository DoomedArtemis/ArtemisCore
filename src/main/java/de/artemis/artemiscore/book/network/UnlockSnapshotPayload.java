package de.artemis.artemiscore.book.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import java.util.List;

/** Sent once right after login: every advancement id the player has already completed, so entries
 *  locked behind an {@code "advancement"} unlock immediately without waiting to be re-earned. */
public record UnlockSnapshotPayload(List<ResourceLocation> unlocked) {
    public static final ResourceLocation ID = new ResourceLocation("artemiscore", "unlock_snapshot");

    void encode(FriendlyByteBuf buffer) {
        buffer.writeCollection(unlocked, FriendlyByteBuf::writeResourceLocation);
    }

    public static UnlockSnapshotPayload decode(FriendlyByteBuf buffer) {
        return new UnlockSnapshotPayload(buffer.readList(FriendlyByteBuf::readResourceLocation));
    }
}
