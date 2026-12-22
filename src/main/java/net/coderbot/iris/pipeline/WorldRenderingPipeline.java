package net.coderbot.iris.pipeline;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.coderbot.iris.compat.dh.DHCompat;
import net.coderbot.iris.features.FeatureFlags;
import net.coderbot.iris.gbuffer_overrides.matching.SpecialCondition;
import net.coderbot.iris.gbuffer_overrides.state.RenderTargetStateListener;
import net.coderbot.iris.gl.framebuffer.GlFramebuffer;
import net.coderbot.iris.gl.image.ImageHolder;
import net.coderbot.iris.gl.sampler.SamplerHolder;
import net.coderbot.iris.gl.texture.TextureType;
import net.coderbot.iris.gbuffer_overrides.matching.InputAvailability;
import net.coderbot.iris.helpers.Tri;
import net.coderbot.iris.mixin.LevelRendererAccessor;
import net.coderbot.iris.shaderpack.CloudSetting;
import net.coderbot.iris.shaderpack.ParticleRenderingSettings;
import net.coderbot.iris.shaderpack.ProgramSource;
import net.coderbot.iris.shaderpack.texture.TextureStage;
import net.coderbot.iris.uniforms.FrameUpdateNotifier;
import net.coderbot.iris.uniforms.custom.CustomUniforms;
import net.minecraft.client.Camera;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;

public interface WorldRenderingPipeline {
    void onShadowBufferChange();

    void beginLevelRendering();
	void renderShadows(LevelRendererAccessor worldRenderer, Camera camera);
	void addDebugText(List<String> messages);
	OptionalInt getForcedShadowRenderDistanceChunksForDisplay();

    Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> getTextureMap();

    WorldRenderingPhase getPhase();

	void beginSodiumTerrainRendering();
	void endSodiumTerrainRendering();
	void setOverridePhase(WorldRenderingPhase phase);
	void setPhase(WorldRenderingPhase phase);
	void setSpecialCondition(SpecialCondition special);
	RenderTargetStateListener getRenderTargetStateListener();

	int getCurrentNormalTexture();
	int getCurrentSpecularTexture();

	void onSetShaderTexture(int id);

	void beginHand();

	void beginTranslucents();
	void finalizeLevelRendering();
	void destroy();

	SodiumTerrainPipeline getSodiumTerrainPipeline();
	FrameUpdateNotifier getFrameUpdateNotifier();

	boolean shouldDisableVanillaEntityShadows();
	boolean shouldDisableDirectionalShading();
	boolean shouldDisableFrustumCulling();
	CloudSetting getCloudSetting();
	boolean shouldRenderUnderwaterOverlay();
	boolean shouldRenderVignette();
	boolean shouldRenderSun();
	boolean shouldRenderMoon();
	boolean shouldWriteRainAndSnowToDepthBuffer();
	ParticleRenderingSettings getParticleRenderingSettings();
	boolean allowConcurrentCompute();
	boolean hasFeature(FeatureFlags flags);

	float getSunPathRotation();

	// Distant Horizons compatibility. Kept on the 1.19.2 WorldRenderingPipeline
	// interface so all pipeline implementations can be queried uniformly.
	default DHCompat getDHCompat() {
		return null;
	}

	default Optional<ProgramSource> getDHTerrainShader() {
		return Optional.empty();
	}

	default Optional<ProgramSource> getDHGenericShader() {
		return Optional.empty();
	}

	default Optional<ProgramSource> getDHWaterShader() {
		return Optional.empty();
	}

	default Optional<ProgramSource> getDHShadowShader() {
		return Optional.empty();
	}

	default CloudSetting getDHCloudSetting() {
		return CloudSetting.DEFAULT;
	}

	default CustomUniforms getCustomUniforms() {
		return null;
	}

	default boolean hasShadowRenderTargets() {
		return false;
	}

	default GlFramebuffer createDHFramebuffer(ProgramSource sources, boolean trans) {
		return null;
	}

	default GlFramebuffer createDHFramebufferShadow(ProgramSource sources) {
		return null;
	}

	default ImmutableSet<Integer> getFlippedBeforeShadow() {
		return ImmutableSet.of();
	}

	default ImmutableSet<Integer> getFlippedAfterPrepare() {
		return ImmutableSet.of();
	}

	default ImmutableSet<Integer> getFlippedAfterTranslucent() {
		return ImmutableSet.of();
	}

	default void addGbufferOrShadowSamplers(SamplerHolder samplers, ImageHolder images,
			Supplier<ImmutableSet<Integer>> flipped, boolean isShadowPass, InputAvailability availability) {
		throw new UnsupportedOperationException("Distant Horizons rendering is not supported by this pipeline");
	}
}