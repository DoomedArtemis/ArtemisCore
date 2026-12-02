package de.artemis.artemiscore.book.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Sent once right after login: every advancement id the player has already completed, so entries
 *  locked behind an {@code "advancement"} unlock immediately without waiting to be re-earned. */
public record UnlockSnapshotPayload(List<ResourceLocation> unlocked) implements CustomPacketPayload {
    public static final Type<UnlockSnapshotPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("artemiscore", "unlock_snapshot"));
    public static final StreamCodec<ByteBuf, UnlockSnapshotPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), UnlockSnapshotPayload::unlocked,
            UnlockSnapshotPayload::new);

    @Override
    public Type<UnlockSnapshotPayload> type() {
        return TYPE;
    }
}
