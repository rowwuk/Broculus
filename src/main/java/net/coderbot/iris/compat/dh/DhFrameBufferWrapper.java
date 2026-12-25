package net.coderbot.iris.compat.dh;

import com.seibel.distanthorizons.api.interfaces.override.rendering.IDhApiFramebuffer;
import net.coderbot.iris.gl.framebuffer.GlFramebuffer;
import org.lwjgl.opengl.GL30C;

public final class DhFrameBufferWrapper implements IDhApiFramebuffer {
	private final GlFramebuffer terrainFramebuffer;
	private final GlFramebuffer translucentFramebuffer;
	private int attachedDepthTexture;

	public DhFrameBufferWrapper(GlFramebuffer terrainFramebuffer, GlFramebuffer translucentFramebuffer) {
		this.terrainFramebuffer = terrainFramebuffer;
		this.translucentFramebuffer = translucentFramebuffer;
	}

	private GlFramebuffer currentFramebuffer() {
		return DHCompat.isTransparentPass() ? this.translucentFramebuffer : this.terrainFramebuffer;
	}

	@Override
	public boolean overrideThisFrame() {
		return DHCompat.isActive();
	}

	@Override
	public void bind() {
		GlFramebuffer framebuffer = currentFramebuffer();
		int depthTexture = DHCompat.getDepthTexture();

		if (depthTexture != 0 && depthTexture != this.attachedDepthTexture) {
			attachDepthTexture(depthTexture);
		}

		framebuffer.bind();
	}

	@Override
	public void addDepthAttachment(int textureId, boolean combinedStencil) {
		attachDepthTexture(textureId, true);
		DHCompat.setDepthTexture(textureId);
	}

	void attachDepthTexture(int textureId) {
		attachDepthTexture(textureId, false);
	}

	private void attachDepthTexture(int textureId, boolean force) {
		if (textureId == 0 || (!force && textureId == this.attachedDepthTexture)) {
			return;
		}

		this.terrainFramebuffer.addExternalDepthAttachment(textureId);

		if (this.translucentFramebuffer != this.terrainFramebuffer) {
			this.translucentFramebuffer.addExternalDepthAttachment(textureId);
		}

		this.attachedDepthTexture = textureId;
	}

	@Override
	public int getId() {
		return currentFramebuffer().getId();
	}

	@Override
	public int getStatus() {
		bind();
		return GL30C.glCheckFramebufferStatus(GL30C.GL_FRAMEBUFFER);
	}

	@Override
	public void addColorAttachment(int attachmentIndex, int textureId) {
	}

	@Override
	public void destroy() {
	}
}
