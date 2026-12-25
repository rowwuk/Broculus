package net.coderbot.iris.compat.dh.mixin;

import net.coderbot.iris.compat.dh.DHCompat;
import net.coderbot.iris.shadows.ShadowRenderingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = {"com.seibel.distanthorizons.core.api.internal.ClientApi"}, remap = false)
public class MixinDHShadowPassGuard {
	@Inject(method = {"renderLods", "renderDeferredLodsForShaders"}, at = {@At(value = "HEAD")}, cancellable = true)
	private void oculus$skipDhWithoutShadowProgram(CallbackInfo ci) {
		if (ShadowRenderingState.areShadowsCurrentlyBeingRendered()) {
			ci.cancel();
		}
	}

	@Inject(method = {"renderFadeOpaque", "renderFadeTransparent"}, at = {@At(value = "HEAD")}, cancellable = true)
	private void oculus$skipVanillaFadeRenderer(CallbackInfo ci) {
		if (DHCompat.isActive() || ShadowRenderingState.areShadowsCurrentlyBeingRendered()) {
			ci.cancel();
		}
	}
}
