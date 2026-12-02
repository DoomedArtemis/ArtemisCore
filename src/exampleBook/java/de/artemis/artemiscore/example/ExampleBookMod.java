package de.artemis.artemiscore.example;

import de.artemis.artemiscore.book.GuideBookItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ExampleBookMod.MOD_ID)
public final class ExampleBookMod {
    public static final String MOD_ID = "artemiscore_example";

    public ExampleBookMod(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(MOD_ID);
        var showcase = items.register("showcase", () -> new GuideBookItem(
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "showcase"), new Item.Properties().stacksTo(1)));
        items.register(modBus);

        DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
        tabs.register("showcase", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.artemiscore_example.showcase"))
                .icon(() -> showcase.get().getDefaultInstance())
                .displayItems((parameters, output) -> output.accept(showcase.get()))
                .build());
        tabs.register(modBus);
    }
}
