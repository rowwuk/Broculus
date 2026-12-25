package net.coderbot.iris.gl.framebuffer;

public final class ViewportData {
	private static final ViewportData DEFAULT = new ViewportData(1.0f, 0.0f, 0.0f);

	private final float scale;
	private final float viewportX;
	private final float viewportY;

	public ViewportData(float scale, float viewportX, float viewportY) {
		this.scale = scale;
		this.viewportX = viewportX;
		this.viewportY = viewportY;
	}

	public static ViewportData defaultValue() {
		return DEFAULT;
	}

	public float scale() {
		return scale;
	}

	public float viewportX() {
		return viewportX;
	}

	public float viewportY() {
		return viewportY;
	}
}
