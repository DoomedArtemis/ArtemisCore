package de.artemis.artemiscore.book.page;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

public record EmptyPage(boolean drawFiller) implements BookPage {
    public static EmptyPage parse(JsonObject json) {
        return new EmptyPage(GsonHelper.getAsBoolean(json, "draw_filler", true));
    }
}
