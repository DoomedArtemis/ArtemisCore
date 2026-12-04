package de.artemis.artemiscore.mixin;

import de.artemis.artemiscore.book.network.BookNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerAdvancements.class)
abstract class PlayerAdvancementsMixin {
    @Shadow
    private ServerPlayer player;

    @Inject(method = {"award", "revoke"}, at = @At("RETURN"))
    private void artemiscore$syncProgress(AdvancementHolder advancement, String criterion,
                                          CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValueZ()) {
            BookNetworking.syncAdvancement(player, advancement);
        }
    }
}
