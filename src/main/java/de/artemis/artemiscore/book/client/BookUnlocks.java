package de.artemis.artemiscore.book.client;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Client-side cache of which advancements the local player has completed, and what each one is
 * called, kept in sync by the server via {@code book.network.BookNetworking} so
 * {@link GuideBookScreen} can lock/reveal category/entry rows gated behind an {@code "advancement"}
 * id and show a "what unlocks this" tooltip. Both come from our own packets rather than vanilla's
 * client-side {@code ClientAdvancements}: its progress map is private, and - more importantly -
 * vanilla deliberately withholds an advancement's title/description/icon from the client until
 * something in that advancement's tree has been triggered, which is exactly the spoiler the
 * tooltip is supposed to defeat.
 */
public final class BookUnlocks {
    private static final Set<ResourceLocation> UNLOCKED = new HashSet<>();
    private static final Map<ResourceLocation, Component> TITLES = new HashMap<>();

    private BookUnlocks() {
    }

    public static void reset(Collection<ResourceLocation> unlocked) {
        UNLOCKED.clear();
        UNLOCKED.addAll(unlocked);
    }

    public static void set(ResourceLocation advancement, boolean unlocked) {
        if (unlocked) {
            UNLOCKED.add(advancement);
        } else {
            UNLOCKED.remove(advancement);
        }
    }

    public static void setTitles(Map<ResourceLocation, Component> titles) {
        TITLES.clear();
        TITLES.putAll(titles);
    }

    public static boolean isUnlocked(Optional<ResourceLocation> advancement) {
        return advancement.isEmpty() || UNLOCKED.contains(advancement.get());
    }

    /** The advancement's own title, for a "how do I unlock this" tooltip. Falls back to the raw
     *  id if the title hasn't arrived yet (e.g. a few ticks right after login) or the advancement
     *  truly has no display. */
    public static Component titleFor(ResourceLocation advancement) {
        Component title = TITLES.get(advancement);
        return title != null ? title : Component.literal(advancement.toString());
    }

    /** "Unlocks after: <advancement title>", for the tooltip on a locked (non-secret) row. */
    public static Component lockHintText(ResourceLocation advancement) {
        return Component.translatableWithFallback("book.artemiscore.locked_hint", "Unlocks after: %s", titleFor(advancement));
    }
}
