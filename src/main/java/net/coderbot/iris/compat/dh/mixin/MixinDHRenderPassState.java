package net.coderbot.iris.compat.dh.mixin;

import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import net.coderbot.iris.compat.dh.DHCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = {"com.seibel.distanthorizons.common.render.openGl.GlDhMetaRenderer_forge"}, remap = false)
public class MixinDHRenderPassState {
	@Inject(method = {"runRenderPassSetup"}, at = {@At(value = "HEAD")})
	private void oculus$selectDhFramebuffer(DhApiRenderParam params, CallbackInfo ci) {
		DHCompat.setRenderPass(params.renderPass);
	}
}
