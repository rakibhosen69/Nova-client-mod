package dev.nova.client.mixin;

import dev.nova.client.Mods;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossBarHud.class)
public abstract class BossBarMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void nova$boss(CallbackInfo ci) {
        if (Mods.on("No Boss Bar")) ci.cancel();
    }
}
