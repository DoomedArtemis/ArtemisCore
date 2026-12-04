package de.artemis.artemiscore.example;

import de.artemis.artemiscore.book.GuideBookItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public final class ExampleBookMod implements ModInitializer {
    public static final String MOD_ID = "artemiscore_example";

    @Override
    public void onInitialize() {
        var id = ResourceLocation.fromNamespaceAndPath(MOD_ID, "showcase");
        var bookId = FabricLoader.getInstance().isModLoaded("floraexpansion")
                ? id : ResourceLocation.fromNamespaceAndPath(MOD_ID, "fabric_showcase");
        var showcase = Registry.register(BuiltInRegistries.ITEM, id,
                new GuideBookItem(bookId, new Item.Properties().stacksTo(1)));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.artemiscore_example.showcase"))
                .icon(showcase::getDefaultInstance)
                .displayItems((parameters, output) -> output.accept(showcase))
                .build());
    }
}
