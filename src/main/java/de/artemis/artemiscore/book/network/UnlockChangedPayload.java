package de.artemis.artemiscore.book.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent whenever a single advancement's completion state changes for a player, so book entries
 *  locked behind it unlock (or re-lock, after e.g. {@code /advancement revoke}) live. */
public record UnlockChangedPayload(ResourceLocation advancement, boolean unlocked) implements CustomPacketPayload {
    public static final Type<UnlockChangedPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("artemiscore", "unlock_changed"));
    public static final StreamCodec<ByteBuf, UnlockChangedPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, UnlockChangedPayload::advancement,
            ByteBufCodecs.BOOL, UnlockChangedPayload::unlocked,
            UnlockChangedPayload::new);

    @Override
    public Type<UnlockChangedPayload> type() {
        return TYPE;
    }
}
