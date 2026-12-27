package net.coderbot.iris.gl.blending;

public class AlphaTestOverride {
	public static final AlphaTestOverride OFF = new AlphaTestOverride(null);

	/**
	 * For shaders that discard fragments themselves based on alphaTestRef. The fixed-function test has to be off then,
	 * since it would test the alpha of the first output, and that can hold any kind of packed data.
	 */
	public static final AlphaTestOverride HANDLED_BY_SHADER = new AlphaTestOverride(null, true);

	private final AlphaTest alphaTest;
	private final boolean handledByShader;

	public AlphaTestOverride(AlphaTest alphaTest) {
		this(alphaTest, false);
	}

	private AlphaTestOverride(AlphaTest alphaTest, boolean handledByShader) {
		this.alphaTest = alphaTest;
		this.handledByShader = handledByShader;
	}

	public void apply() {
		AlphaTestStorage.overrideAlphaTest(this.alphaTest, this.handledByShader);
	}

	public static void restore() {
		AlphaTestStorage.restoreAlphaTest();
	}
}
