package net.coderbot.iris.gl.blending;

import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL14C;

import com.mojang.blaze3d.platform.GlStateManager;

import net.coderbot.iris.gl.IrisRenderSystem;
import net.coderbot.iris.mixin.GlStateManagerAccessor;
import net.coderbot.iris.mixin.statelisteners.BooleanStateAccessor;

public class BlendModeStorage {
	private static boolean originalBlendEnable;
	private static BlendMode originalBlend;
	private static boolean blendLocked;
	// Whether glEnablei / glDisablei / glBlendFuncSeparatei may have left individual draw buffers with a blend state that
	// differs from the global one tracked by GlStateManager.
	private static boolean bufferBlendDirty;

	public static boolean isBlendLocked() {
		return blendLocked;
	}

	public static void overrideBlend(BlendMode override) {
		if (!blendLocked) {
			// Only save the previous state if the blend mode wasn't already locked
			GlStateManager.BlendState blendState = GlStateManagerAccessor.getBLEND();

			originalBlendEnable = ((BooleanStateAccessor) blendState.mode).isEnabled();
			originalBlend = new BlendMode(blendState.srcRgb, blendState.dstRgb, blendState.srcAlpha, blendState.dstAlpha);
		}

		blendLocked = false;

		if (override == null) {
			GlStateManager._disableBlend();
		} else {
			GlStateManager._enableBlend();
			GlStateManager._blendFuncSeparate(override.getSrcRgb(), override.getDstRgb(), override.getSrcAlpha(), override.getDstAlpha());
		}

		resetBufferBlend();

		blendLocked = true;
	}

	public static void overrideBufferBlend(int index, BlendMode override) {
		if (!blendLocked) {
			// Only save the previous state if the blend mode wasn't already locked
			GlStateManager.BlendState blendState = GlStateManagerAccessor.getBLEND();

			originalBlendEnable = ((BooleanStateAccessor) blendState.mode).isEnabled();
			originalBlend = new BlendMode(blendState.srcRgb, blendState.dstRgb, blendState.srcAlpha, blendState.dstAlpha);
		}

		bufferBlendDirty = true;

		if (override == null) {
			IrisRenderSystem.disableBufferBlend(index);
		} else {
			IrisRenderSystem.enableBufferBlend(index);
			IrisRenderSystem.blendFuncSeparatei(index, override.getSrcRgb(), override.getDstRgb(), override.getSrcAlpha(), override.getDstAlpha());
		}

		blendLocked = true;
	}

	public static void deferBlendModeToggle(boolean enabled) {
		originalBlendEnable = enabled;
	}

	public static void deferBlendFunc(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
		originalBlend = new BlendMode(srcRgb, dstRgb, srcAlpha, dstAlpha);
	}

	public static void restoreBlend() {
		if (!blendLocked) {
			return;
		}

		blendLocked = false;

		if (originalBlendEnable) {
			GlStateManager._enableBlend();
		} else {
			GlStateManager._disableBlend();
		}

		GlStateManager._blendFuncSeparate(originalBlend.getSrcRgb(), originalBlend.getDstRgb(),
				originalBlend.getSrcAlpha(), originalBlend.getDstAlpha());

		resetBufferBlend();
	}

	/**
	 * Makes every draw buffer use the global blend state again after per-buffer overrides.
	 *
	 * <p>GlStateManager only knows about the global state, and skips the GL call if its cached value already matches. If
	 * blending is globally off but was enabled for a single draw buffer, then _disableBlend() does nothing, and that draw
	 * buffer keeps blending in every following pass, including composite passes. The non-indexed GL functions set the
	 * state of all draw buffers, so issue them directly with the values that GlStateManager believes to be current.</p>
	 */
	private static void resetBufferBlend() {
		if (!bufferBlendDirty) {
			return;
		}

		bufferBlendDirty = false;

		GlStateManager.BlendState blendState = GlStateManagerAccessor.getBLEND();

		if (((BooleanStateAccessor) blendState.mode).isEnabled()) {
			GL11C.glEnable(GL11C.GL_BLEND);
		} else {
			GL11C.glDisable(GL11C.GL_BLEND);
		}

		GL14C.glBlendFuncSeparate(blendState.srcRgb, blendState.dstRgb, blendState.srcAlpha, blendState.dstAlpha);
	}
}
