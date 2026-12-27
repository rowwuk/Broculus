package net.coderbot.iris.gl.blending;

import com.mojang.blaze3d.platform.GlStateManager;

import net.coderbot.iris.gl.state.StateUpdateNotifiers;
import net.coderbot.iris.mixin.GlStateManagerAccessor;
import net.coderbot.iris.mixin.statelisteners.BooleanStateAccessor;

public class AlphaTestStorage {
	private static boolean originalAlphaTestEnable;
	private static AlphaTest originalAlphaTest;
	private static boolean alphaTestLocked;
	// The override that is currently in place, or null if alpha testing is turned off or left to the shader.
	private static AlphaTest activeOverride;
	private static boolean handledByShader;
	private static Runnable changeListener;

	static {
		StateUpdateNotifiers.alphaTestNotifier = listener -> changeListener = listener;
	}

	public static boolean isAlphaTestLocked() {
		return alphaTestLocked;
	}

	/**
	 * @param shaderHandlesTest true if the fixed-function test is only turned off because the shader does the same test
	 *                          itself, using the value of {@link #getReference()}.
	 */
	public static void overrideAlphaTest(AlphaTest override, boolean shaderHandlesTest) {
		if (!alphaTestLocked) {
			// Only save the previous state if the alpha test wasn't already locked
			GlStateManager.AlphaState alphaState = GlStateManagerAccessor.getALPHA_TEST();

			originalAlphaTestEnable = ((BooleanStateAccessor) alphaState.mode).isEnabled();
			originalAlphaTest = new AlphaTest(AlphaTestFunction.fromGlId(alphaState.func).get(), alphaState.reference);
		}

		alphaTestLocked = false;

		if (override == null) {
			GlStateManager._disableAlphaTest();
		} else {
			GlStateManager._enableAlphaTest();
			GlStateManager._alphaFunc(override.getFunction().getGlId(), override.getReference());
		}

		activeOverride = override;
		handledByShader = shaderHandlesTest;
		alphaTestLocked = true;
	}

	/**
	 * The alpha value below which fragments should be discarded, or 0 if there's no alpha test.
	 */
	public static float getReference() {
		if (!alphaTestLocked) {
			GlStateManager.AlphaState alphaState = GlStateManagerAccessor.getALPHA_TEST();

			return ((BooleanStateAccessor) alphaState.mode).isEnabled() ? alphaState.reference : 0.0F;
		}

		if (handledByShader) {
			// This is what the game asked for since the override was applied
			return originalAlphaTestEnable ? originalAlphaTest.getReference() : 0.0F;
		}

		return activeOverride == null ? 0.0F : activeOverride.getReference();
	}

	public static void onStateChanged() {
		if (changeListener != null) {
			changeListener.run();
		}
	}

	public static void deferAlphaTestToggle(boolean enabled) {
		originalAlphaTestEnable = enabled;
		onStateChanged();
	}

	public static void deferAlphaFunc(int function, float reference) {
		originalAlphaTest = new AlphaTest(AlphaTestFunction.fromGlId(function).get(), reference);
		onStateChanged();
	}

	public static void restoreAlphaTest() {
		if (!alphaTestLocked) {
			return;
		}

		alphaTestLocked = false;

		if (originalAlphaTestEnable) {
			GlStateManager._enableAlphaTest();
		} else {
			GlStateManager._disableAlphaTest();
		}

		GlStateManager._alphaFunc(originalAlphaTest.getFunction().getGlId(), originalAlphaTest.getReference());
	}
}
