package de.artemis.artemiscore.book.page;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.artemis.artemiscore.book.BookText;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Displays example offers with their base costs and results. */
public record TradePage(Optional<Component> title, List<Offer> offers, Optional<Component> text) implements BookPage {
    public static final int MAX_OFFERS = 5;

    public record Offer(ItemStack cost, Optional<ItemStack> secondCost, ItemStack result) {}

    public static TradePage parse(JsonObject json) {
        JsonArray definitions = GsonHelper.getAsJsonArray(json, "offers");
        if (definitions.isEmpty() || definitions.size() > MAX_OFFERS) {
            throw new IllegalArgumentException("A trade page requires one to " + MAX_OFFERS + " offers");
        }
        List<Offer> offers = new ArrayList<>();
        for (var definition : definitions) {
            JsonObject offer = definition.getAsJsonObject();
            Optional<ItemStack> secondCost = offer.has("second_cost")
                    ? Optional.of(parseStack(GsonHelper.getAsJsonObject(offer, "second_cost")))
                    : Optional.empty();
            offers.add(new Offer(parseStack(GsonHelper.getAsJsonObject(offer, "cost")), secondCost,
                    parseStack(GsonHelper.getAsJsonObject(offer, "result"))));
        }
        return new TradePage(BookText.resolveOptional(json, "title"), List.copyOf(offers),
                BookText.resolveOptional(json, "text"));
    }

    private static ItemStack parseStack(JsonObject json) {
        ResourceLocation id = ResourceLocation.parse(GsonHelper.getAsString(json, "id"));
        var item = BuiltInRegistries.ITEM.getOptional(id)
                .orElseThrow(() -> new IllegalArgumentException("Unknown trade item: " + id));
        int count = GsonHelper.getAsInt(json, "count", 1);
        ItemStack stack = new ItemStack(item, count);
        if (stack.isEmpty() || count > stack.getMaxStackSize()) {
            throw new IllegalArgumentException("Invalid count for trade item " + id + ": " + count);
        }
        return stack;
    }
}
