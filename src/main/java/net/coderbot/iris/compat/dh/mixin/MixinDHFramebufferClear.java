package net.coderbot.iris.compat.dh.mixin;

import net.coderbot.iris.compat.dh.DHCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = {"com.seibel.distanthorizons.common.render.openGl.GlDhMetaRenderer_forge"}, remap = false)
public class MixinDHFramebufferClear {
	@ModifyArg(method = {"setGLState", "clearDhDepthAndColorTextures"},
		at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/lwjgl/ILWJGLService;glClear(I)V"), index = 0, require = 0)
	private int oculus$preserveShaderPackColorTargets(int mask) {
		return DHCompat.isActive() ? mask & 0xFFFFBFFF : mask;
	}
}
