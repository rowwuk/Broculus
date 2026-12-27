package net.coderbot.iris.compat.dh;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.primitives.Ints;
import com.mojang.blaze3d.platform.GlStateManager;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiRenderPass;
import com.seibel.distanthorizons.api.interfaces.override.rendering.IDhApiShaderProgram;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.math.DhApiVec3f;
import net.coderbot.iris.gl.IrisRenderSystem;
import net.coderbot.iris.gl.blending.AlphaTestOverride;
import net.coderbot.iris.gl.blending.BlendMode;
import net.coderbot.iris.gl.blending.BlendModeOverride;
import net.coderbot.iris.gl.blending.BufferBlendOverride;
import net.coderbot.iris.gl.program.ProgramImages;
import net.coderbot.iris.gl.program.ProgramSamplers;
import net.coderbot.iris.gl.program.ProgramUniforms;
import net.coderbot.iris.gl.shader.GlShader;
import net.coderbot.iris.gl.shader.ProgramCreator;
import net.coderbot.iris.gl.shader.ShaderType;
import net.coderbot.iris.pipeline.DeferredWorldRenderingPipeline;
import net.coderbot.iris.pipeline.PatchedShaderPrinter;
import net.coderbot.iris.pipeline.SodiumTerrainPipeline;
import net.coderbot.iris.pipeline.transform.PatchShaderType;
import net.coderbot.iris.pipeline.transform.TransformPatcher;
import net.coderbot.iris.shaderpack.ProgramSource;
import net.coderbot.iris.vendored.joml.Matrix4f;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryStack;

public final class IrisLodRenderProgram implements IDhApiShaderProgram {
	private static final BlendModeOverride DEFAULT_TRANSLUCENT_BLEND =
		new BlendModeOverride(new BlendMode(770, 771, 1, 771));

	private final ProgramState solid;
	private final ProgramState translucent;
	private final int vao;
	private final Matrix4f projectionInverseScratch = new Matrix4f();
	private final Matrix4f modelViewInverseScratch = new Matrix4f();
	private final Matrix4f normalMatrixScratch = new Matrix4f();
	private ProgramState active;

	private IrisLodRenderProgram(ProgramState solid, ProgramState translucent) {
		this.solid = solid;
		this.translucent = translucent;
		this.active = solid;
		this.vao = GL30C.glGenVertexArrays();
	}

	public static IrisLodRenderProgram create(ProgramSource terrain, Optional<ProgramSource> water,
											  DeferredWorldRenderingPipeline pipeline) {
		ProgramState solid = ProgramState.create(terrain, pipeline.getSodiumTerrainPipeline());
		ProgramState translucent = water.isPresent()
			? ProgramState.create(water.get(), pipeline.getSodiumTerrainPipeline())
			: solid;
		return new IrisLodRenderProgram(solid, translucent);
	}

	@Override
	public boolean overrideThisFrame() {
		return DHCompat.isActive();
	}

	@Override
	public int getId() {
		return this.active.id;
	}

	@Override
	public void free() {
		this.solid.destroy();

		if (this.translucent != this.solid) {
			this.translucent.destroy();
		}

		GL30C.glDeleteVertexArrays(this.vao);
	}

	@Override
	public void bind() {
		this.active.bind();
		GL30C.glBindVertexArray(this.vao);
	}

	@Override
	public void unbind() {
		GL30C.glBindVertexArray(0);
		ProgramUniforms.clearActiveUniforms();
		ProgramSamplers.clearActiveSamplers();
		GlStateManager._glUseProgram(0);
		BlendModeOverride.restore();
		AlphaTestOverride.restore();
	}

	@Override
	public void fillUniformData(DhApiRenderParam param) {
		this.active = param.renderPass == EDhApiRenderPass.TRANSPARENT ? this.translucent : this.solid;

		Matrix4f projection = DHCompat.createProjectionMatrix(param);
		Matrix4f modelView = DHCompat.getModelViewMatrix(param);
		this.projectionInverseScratch.set(projection).invert();
		this.modelViewInverseScratch.set(modelView).invert();
		this.normalMatrixScratch.set(this.modelViewInverseScratch).transpose();
		DHCompat.updateRenderParameters(projection, this.projectionInverseScratch);

		this.active.bind();
		GL30C.glBindVertexArray(this.vao);
		this.active.updateResources();

		setMatrix(this.active.projection, projection);
		setMatrix(this.active.projectionInverse, this.projectionInverseScratch);
		setMatrix(this.active.modelView, modelView);
		setMatrix(this.active.modelViewInverse, this.modelViewInverseScratch);
		setMatrix(this.active.normalMatrix, this.normalMatrixScratch);
		setMatrix(this.active.dhProjection, projection);
		setMatrix(this.active.dhProjectionInverse, this.projectionInverseScratch);
		setFloat(this.active.worldYOffset, param.worldYOffset);
		setFloat(this.active.microOffset, 0.01f);
	}

	@Override
	public void setModelOffsetPos(DhApiVec3f pos) {
		if (this.active.modelOffset != -1) {
			GL20C.glUniform3f(this.active.modelOffset, pos.x, pos.y, pos.z);
		}
	}

	@Override
	public void bindVertexBuffer(int vbo) {
		GL30C.glBindVertexArray(this.vao);
		GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, vbo);
		GL20C.glEnableVertexAttribArray(0);
		GL20C.glEnableVertexAttribArray(1);
		GL20C.glEnableVertexAttribArray(2);
		GL30C.glVertexAttribIPointer(0, 4, GL30C.GL_UNSIGNED_SHORT, 16, 0L);
		GL20C.glVertexAttribPointer(1, 4, GL20C.GL_UNSIGNED_BYTE, true, 16, 8L);
		GL30C.glVertexAttribIPointer(2, 4, GL20C.GL_UNSIGNED_BYTE, 16, 12L);
	}

	private static void setFloat(int location, float value) {
		if (location != -1) {
			GL20C.glUniform1f(location, value);
		}
	}

	private static void setMatrix(int location, Matrix4f matrix) {
		if (location == -1) {
			return;
		}

		try (MemoryStack stack = MemoryStack.stackPush()) {
			FloatBuffer buffer = stack.mallocFloat(16);
			matrix.get(buffer);
			IrisRenderSystem.uniformMatrix4fv(location, false, buffer);
		}
	}

	private static final class ProgramState {
		private final int id;
		private final SodiumTerrainPipeline pipeline;
		private final ProgramUniforms uniforms;
		private final ProgramSamplers samplers;
		private final ProgramImages images;
		private final BlendModeOverride blend;
		private final List<BufferBlendOverride> bufferBlends;
		private final int modelOffset;
		private final int worldYOffset;
		private final int microOffset;
		private final int modelView;
		private final int modelViewInverse;
		private final int projection;
		private final int projectionInverse;
		private final int normalMatrix;
		private final int dhProjection;
		private final int dhProjectionInverse;

		private ProgramState(int id, SodiumTerrainPipeline pipeline, ProgramUniforms uniforms, ProgramSamplers samplers, ProgramImages images,
							 ProgramSource source) {
			this.id = id;
			this.pipeline = pipeline;
			this.uniforms = uniforms;
			this.samplers = samplers;
			this.images = images;
			this.blend = source.getDirectives().getBlendModeOverride().orElse(null);
			this.bufferBlends = new ArrayList<>();

			source.getDirectives().getBufferBlendOverrides().forEach(info -> {
				int index = Ints.indexOf(source.getDirectives().getDrawBuffers(), info.getIndex());

				if (index >= 0) {
					this.bufferBlends.add(new BufferBlendOverride(index, info.getBlendMode()));
				}
			});

			this.modelOffset = uniform("modelOffset");
			this.worldYOffset = uniform("worldYOffset");
			this.microOffset = uniform("mircoOffset");
			this.modelView = uniform("iris_ModelViewMatrix");
			this.modelViewInverse = uniform("iris_ModelViewMatrixInverse");
			this.projection = uniform("iris_ProjectionMatrix");
			this.projectionInverse = uniform("iris_ProjectionMatrixInverse");
			this.normalMatrix = uniform("iris_NormalMatrix");
			this.dhProjection = uniform("dhProjection");
			this.dhProjectionInverse = uniform("dhProjectionInverse");
		}

		private static ProgramState create(ProgramSource source, SodiumTerrainPipeline pipeline) {
			Map<PatchShaderType, String> transformed = TransformPatcher.patchDH(
				source.getVertexSource().orElseThrow(IllegalStateException::new),
				source.getGeometrySource().orElse(null),
				source.getFragmentSource().orElseThrow(IllegalStateException::new),
				source.getParent().getPackDirectives().getTextureMap());
			String vertex = transformed.get(PatchShaderType.VERTEX);
			String geometry = transformed.get(PatchShaderType.GEOMETRY);
			String fragment = transformed.get(PatchShaderType.FRAGMENT);
			PatchedShaderPrinter.debugPatchedShaders(source.getName() + "_dh", vertex, geometry, fragment);

			vertex = vertex.replaceAll("\\bflat\\s+varying\\b", "flat out");
			if (!vertex.contains("GL_EXT_gpu_shader4") && (vertex.contains("texelFetch2D") || vertex.contains("%"))) {
				vertex = vertex.replaceFirst("(#version[^\r\n]*)", "$1\n#extension GL_EXT_gpu_shader4 : enable");
			}

			fragment = fragment.replaceAll("\\bflat\\s+varying\\b", "flat in");
			if (!fragment.contains("GL_EXT_gpu_shader4") && (fragment.contains("texelFetch2D") || fragment.contains("%"))) {
				fragment = fragment.replaceFirst("(#version[^\r\n]*)", "$1\n#extension GL_EXT_gpu_shader4 : enable");
			}

			GlShader vertexShader = new GlShader(ShaderType.VERTEX, source.getName() + "_dh.vsh", vertex);
			GlShader fragmentShader = new GlShader(ShaderType.FRAGMENT, source.getName() + "_dh.fsh", fragment);
			GlShader geometryShader = geometry == null
				? null : new GlShader(ShaderType.GEOMETRY, source.getName() + "_dh.gsh", geometry);

			int id = geometryShader == null
				? ProgramCreator.create(source.getName() + "_dh", vertexShader, fragmentShader)
				: ProgramCreator.create(source.getName() + "_dh", vertexShader, geometryShader, fragmentShader);

			vertexShader.destroy();
			fragmentShader.destroy();

			if (geometryShader != null) {
				geometryShader.destroy();
			}

			return new ProgramState(id, pipeline, pipeline.initUniforms(id), pipeline.initTerrainSamplers(id),
				pipeline.initTerrainImages(id), source);
		}

		private int uniform(String name) {
			return GL20C.glGetUniformLocation(this.id, name);
		}

		private void bind() {
			GlStateManager._glUseProgram(this.id);

			// LODs don't have cutout textures, and the first output can hold packed data instead of a color.
			AlphaTestOverride.OFF.apply();

			if (DHCompat.isTransparentPass()) {
				(this.blend != null ? this.blend : DEFAULT_TRANSLUCENT_BLEND).apply();

				for (BufferBlendOverride bufferBlend : this.bufferBlends) {
					bufferBlend.apply();
				}
			} else {
				BlendModeOverride.OFF.apply();
			}
		}

		private void updateResources() {
			this.uniforms.update();
			this.pipeline.pushCustomUniforms(this.uniforms);
			this.samplers.update();
			this.images.update();
		}

		private void destroy() {
			GlStateManager.glDeleteProgram(this.id);
		}
	}
}
