package de.artemis.artemiscore.book.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Sent once on login: the title of every advancement that has one, regardless of whether the
 * player has earned it. Vanilla's own advancement sync deliberately withholds an advancement's
 * display (title/description/icon) from the client until something in that tree has been
 * triggered - exactly the spoiler-avoidance that a "here's what unlocks this" book tooltip needs
 * to defeat, so we can't read titles off the vanilla client-side advancement tree the way other
 * client-side code might. Sending them ourselves, unconditionally, sidesteps that gate.
 */
public record AdvancementTitlesPayload(Map<ResourceLocation, Component> titles) implements CustomPacketPayload {
    public static final Type<AdvancementTitlesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("artemiscore", "advancement_titles"));
    public static final StreamCodec<ByteBuf, AdvancementTitlesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC),
            AdvancementTitlesPayload::titles,
            AdvancementTitlesPayload::new);

    @Override
    public Type<AdvancementTitlesPayload> type() {
        return TYPE;
    }
}
