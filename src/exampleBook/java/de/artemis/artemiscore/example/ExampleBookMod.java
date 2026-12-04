package de.artemis.artemiscore.example;

import de.artemis.artemiscore.book.GuideBookItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;

@Mod(ExampleBookMod.MOD_ID)
public final class ExampleBookMod {
    public static final String MOD_ID = "artemiscore_example";

    public ExampleBookMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, MOD_ID);
        var showcase = items.register("showcase", () -> new GuideBookItem(
                new ResourceLocation(MOD_ID, "showcase"), new Item.Properties().stacksTo(1)));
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
