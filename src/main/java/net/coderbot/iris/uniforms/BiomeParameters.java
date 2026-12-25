package net.coderbot.iris.uniforms;

import net.coderbot.iris.gl.uniform.FloatSupplier;
import net.coderbot.iris.gl.uniform.UniformHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.biome.Biome;

import java.util.Locale;
import java.util.function.IntSupplier;
import java.util.function.ToIntFunction;

import static net.coderbot.iris.gl.uniform.UniformUpdateFrequency.PER_TICK;

public class BiomeParameters {
	public static void addBiomeUniforms(UniformHolder uniforms) {
		uniforms
			.uniform1i(PER_TICK, "biome_category", playerI(player ->
				player.level.getBiome(player.blockPosition()).getBiomeCategory().ordinal()))
			.uniform1i(PER_TICK, "biome_precipitation", playerI(player -> {
				Biome.Precipitation precipitation = player.level.getBiome(player.blockPosition()).getPrecipitation();
				switch (precipitation) {
					case NONE: return 0;
					case RAIN: return 1;
					case SNOW: return 2;
				}
				throw new IllegalStateException("Unknown precipitation type:" + precipitation);
			}))
			.uniform1f(PER_TICK, "rainfall", playerF(player ->
				player.level.getBiome(player.blockPosition()).getDownfall()))
			.uniform1f(PER_TICK, "temperature", playerF(player ->
				player.level.getBiome(player.blockPosition()).getBaseTemperature()));

		addBiomeConstants(uniforms);
	}

	private static void addBiomeConstants(UniformHolder uniforms) {
		uniforms
			.uniform1i(PER_TICK, "PPT_NONE", () -> 0)
			.uniform1i(PER_TICK, "PPT_RAIN", () -> 1)
			.uniform1i(PER_TICK, "PPT_SNOW", () -> 2);

		Biome.BiomeCategory[] categories = Biome.BiomeCategory.values();
		for (int i = 0; i < categories.length; i++) {
			final int value = i;
			uniforms.uniform1i(PER_TICK, "CAT_" + categories[i].getName().toUpperCase(Locale.ROOT), () -> value);
		}
	}

	static IntSupplier playerI(ToIntFunction<LocalPlayer> function) {
		return () -> {
			LocalPlayer player = Minecraft.getInstance().player;
			if (player == null || player.level == null) {
				return 0;
			} else {
				return function.applyAsInt(player);
			}
		};
	}

	static FloatSupplier playerF(ToFloatFunction<LocalPlayer> function) {
		return () -> {
			LocalPlayer player = Minecraft.getInstance().player;
			if (player == null || player.level == null) {
				return 0.0f;
			} else {
				return function.applyAsFloat(player);
			}
		};
	}

	@FunctionalInterface
	public interface ToFloatFunction<T> {
		/**
		 * Applies this function to the given argument.
		 *
		 * @param value the function argument
		 * @return the function result
		 */
		float applyAsFloat(T value);
	}
}
