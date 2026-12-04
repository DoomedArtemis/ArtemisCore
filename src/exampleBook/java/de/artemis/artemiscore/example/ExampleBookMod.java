package de.artemis.artemiscore.example;

import de.artemis.artemiscore.book.GuideBookItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class ExampleBookMod implements ModInitializer {
    public static final String MOD_ID = "artemiscore_example";

    @Override
    public void onInitialize() {
        var id = Identifier.fromNamespaceAndPath(MOD_ID, "showcase");
        var bookId = FabricLoader.getInstance().isModLoaded("floraexpansion")
                ? id : Identifier.fromNamespaceAndPath(MOD_ID, "fabric_showcase");
        var showcase = Registry.register(BuiltInRegistries.ITEM, id,
                new GuideBookItem(bookId, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.artemiscore_example.showcase"))
                .icon(showcase::getDefaultInstance)
                .displayItems((parameters, output) -> output.accept(showcase))
                .build());
    }
}
