package de.artemis.artemiscore.example;

import de.artemis.artemiscore.book.GuideBookItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ExampleBookMod.MOD_ID)
public final class ExampleBookMod {
    public static final String MOD_ID = "artemiscore_example";

    public ExampleBookMod(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(MOD_ID);
        // The vanilla guide needs nothing but Minecraft.
        var vanilla = items.registerItem("vanilla", properties -> new GuideBookItem(
                Identifier.fromNamespaceAndPath(MOD_ID, "vanilla"), properties.stacksTo(1)));
        // The Flora Expansion guide links to that mod's items and recipes, so it only exists when the mod is loaded.
        var showcase = ModList.get().isLoaded("floraexpansion")
                ? items.registerItem("showcase", properties -> new GuideBookItem(
                        Identifier.fromNamespaceAndPath(MOD_ID, "showcase"), properties.stacksTo(1)))
                : null;
        items.register(modBus);

        DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
        tabs.register("showcase", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.artemiscore_example.showcase"))
                .icon(() -> vanilla.get().getDefaultInstance())
                .displayItems((parameters, output) -> {
                    output.accept(vanilla.get());
                    if (showcase != null) {
                        output.accept(showcase.get());
                    }
                })
                .build());
        tabs.register(modBus);
    }
}
