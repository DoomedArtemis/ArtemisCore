package de.artemis.artemiscore.book.client;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class BookBookmarks {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    private static final Type TYPE = new TypeToken<Map<String, List<Bookmark>>>() {}.getType();

    record Bookmark(String entryId, int page) {}

    private BookBookmarks() {}

    static List<Bookmark> load(ResourceLocation book) {
        try {
            List<Bookmark> bookmarks = read(file()).get(book.toString());
            if (bookmarks != null) {
                // Null entries are vacant slots. Keep them so later tabs retain their positions.
                List<Bookmark> slots = new ArrayList<>(bookmarks.size());
                Set<Bookmark> seen = new HashSet<>();
                for (Bookmark bookmark : bookmarks) {
                    boolean valid = bookmark != null && bookmark.page() >= 0 && bookmark.entryId() != null
                            && ResourceLocation.tryParse(bookmark.entryId()) != null && seen.add(bookmark);
                    slots.add(valid ? bookmark : null);
                }
                trimEmptyEnd(slots);
                return slots;
            }
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Could not read guidebook bookmarks", e);
        }
        return new ArrayList<>();
    }

    static int firstEmptySlot(List<Bookmark> slots, int capacity) {
        int occupiedRange = Math.min(slots.size(), capacity);
        int slot = slots.subList(0, occupiedRange).indexOf(null);
        return slot >= 0 ? slot : occupiedRange < capacity ? occupiedRange : -1;
    }

    static boolean addToFirstEmptySlot(List<Bookmark> slots, Bookmark bookmark, int capacity) {
        int slot = firstEmptySlot(slots, capacity);
        if (slot < 0) {
            return false;
        }
        if (slot == slots.size()) {
            slots.add(bookmark);
        } else {
            slots.set(slot, bookmark);
        }
        return true;
    }

    static boolean clearSlot(List<Bookmark> slots, Bookmark bookmark) {
        int slot = slots.indexOf(bookmark);
        if (slot < 0) {
            return false;
        }
        slots.set(slot, null);
        trimEmptyEnd(slots);
        return true;
    }

    private static void trimEmptyEnd(List<Bookmark> slots) {
        while (!slots.isEmpty() && slots.get(slots.size() - 1) == null) {
            slots.remove(slots.size() - 1);
        }
    }

    static boolean save(ResourceLocation book, List<Bookmark> bookmarks) {
        Path file = file();
        try {
            Map<String, List<Bookmark>> all = read(file);
            all.put(book.toString(), bookmarks);
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(), "bookmarks", ".tmp");
            try {
                Files.writeString(temp, GSON.toJson(all, TYPE));
                try {
                    Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
            return true;
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Could not save guidebook bookmarks", e);
            return false;
        }
    }

    private static Map<String, List<Bookmark>> read(Path file) throws IOException {
        if (Files.notExists(file)) {
            return new LinkedHashMap<>();
        }
        try (var reader = Files.newBufferedReader(file)) {
            Map<String, List<Bookmark>> all = GSON.fromJson(reader, TYPE);
            return all == null ? new LinkedHashMap<>() : all;
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("artemiscore").resolve("bookmarks.json");
    }
}
