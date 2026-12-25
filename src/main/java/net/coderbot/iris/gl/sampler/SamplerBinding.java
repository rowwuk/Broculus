package net.coderbot.iris.gl.sampler;

import java.util.function.IntSupplier;

import net.coderbot.iris.gl.IrisRenderSystem;
import net.coderbot.iris.gl.state.ValueUpdateNotifier;
import net.coderbot.iris.gl.texture.TextureType;

public class SamplerBinding {
	private final int textureUnit;
	private final IntSupplier texture;
	private final ValueUpdateNotifier notifier;
	private final TextureType textureType;

	public SamplerBinding(int textureUnit, IntSupplier texture, ValueUpdateNotifier notifier) {
		this(TextureType.TEXTURE_2D, textureUnit, texture, notifier);
	}

	public SamplerBinding(TextureType textureType, int textureUnit, IntSupplier texture, ValueUpdateNotifier notifier) {
		this.textureType = textureType;
		this.textureUnit = textureUnit;
		this.texture = texture;
		this.notifier = notifier;
	}

	public void update() {
		updateSampler();

		if (notifier != null) {
			notifier.setListener(this::updateSampler);
		}
	}

	private void updateSampler() {
		IrisRenderSystem.bindTextureToUnit(textureType.getGlType(), textureUnit, texture.getAsInt());
	}
}
