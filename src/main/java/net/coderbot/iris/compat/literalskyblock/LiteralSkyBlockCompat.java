package net.coderbot.iris.compat.literalskyblock;

import java.util.stream.Stream;

/**
 * Compatibility helpers for Literal Sky Block's legacy Iris integration.
 *
 * <p>Literal Sky Block was compiled against Iris 1.2.x and drives the level rendering lifecycle
 * from its {@code RenderLevelLastEvent} handler via reflection. By that point Broculus has
 * already completed the normal {@code beginLevelRendering()} / {@code finalizeLevelRendering()}
 * cycle for the frame, so letting those calls run again would composite the frame a second time
 * and leave the framebuffer and blend state out of sync before GUI rendering.</p>
 */
public final class LiteralSkyBlockCompat {
	private static final String IRIS_COMPAT_CLASS = "dev.latvian.mods.literalskyblock.integration.IrisCompat";
	private static final int MAX_STACK_DEPTH = 8;

	private static final StackWalker STACK_WALKER = StackWalker.getInstance();

	private LiteralSkyBlockCompat() {
	}

	/**
	 * Returns whether the current call originated from Literal Sky Block's legacy Iris hook.
	 */
	public static boolean isLegacyIrisCompatCall() {
		return STACK_WALKER.walk(frames -> hasLegacyCaller(frames));
	}

	private static boolean hasLegacyCaller(Stream<StackWalker.StackFrame> frames) {
		return frames.limit(MAX_STACK_DEPTH)
				.anyMatch(frame -> IRIS_COMPAT_CLASS.equals(frame.getClassName()));
	}
}
