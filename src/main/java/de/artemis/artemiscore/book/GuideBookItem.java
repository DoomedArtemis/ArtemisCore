package de.artemis.artemiscore.book;

import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * An item that opens a {@link Book} when used. Each Artemis mod registers its own instance,
 * pointed at its own book id - this core module never registers one itself.
 * <p>
 * {@code use()} only ever touches client-only rendering classes behind an {@code isClientSide()}
 * check, so this item class itself stays safe to load on a dedicated server.
 */
public class GuideBookItem extends Item {
    private final Identifier bookId;

    public GuideBookItem(Identifier bookId, Item.Properties properties) {
        super(properties);
        this.bookId = bookId;
        BookRegistry.request(bookId);
    }

    public Identifier bookId() {
        return bookId;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            de.artemis.artemiscore.book.client.BookClient.openBook(bookId);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
}
