package de.artemis.artemiscore.book.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;

import java.util.Map;

/**
 * Sent once on login: the title of every advancement that has one, regardless of whether the
 * player has earned it. Vanilla's own advancement sync deliberately withholds an advancement's
 * display (title/description/icon) from the client until something in that tree has been
 * triggered - exactly the spoiler-avoidance that a "here's what unlocks this" book tooltip needs
 * to defeat, so we can't read titles off the vanilla client-side advancement tree the way other
 * client-side code might. Sending them ourselves, unconditionally, sidesteps that gate.
 */
public record AdvancementTitlesPayload(Map<ResourceLocation, Component> titles) {
    public static final ResourceLocation ID = new ResourceLocation("artemiscore", "advancement_titles");

    void encode(FriendlyByteBuf buffer) {
        buffer.writeMap(titles, FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeComponent);
    }

    public static AdvancementTitlesPayload decode(FriendlyByteBuf buffer) {
        return new AdvancementTitlesPayload(buffer.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readComponent));
    }
}
