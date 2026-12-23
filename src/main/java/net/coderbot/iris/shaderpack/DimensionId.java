package net.coderbot.iris.shaderpack;

import net.coderbot.iris.shaderpack.materialmap.NamespacedId;

import java.util.Objects;

/**
 * Identifies the dimension that a rendering pipeline is being prepared for.
 *
 * <p>This was historically an enum containing only {@link #OVERWORLD}, {@link #NETHER}, and
 * {@link #END}. Older mods (such as Literal Sky Block) were compiled against that API and
 * expect {@code Iris#getCurrentDimension()} and {@code PipelineManager#preparePipeline} to
 * use this type, so this class acts as a binary-compatible wrapper around a
 * {@link NamespacedId}. Arbitrary (modded) dimensions are supported as well, and the vanilla
 * dimensions canonicalize to the three constants below.</p>
 */
public final class DimensionId {
	public static final DimensionId OVERWORLD = new DimensionId(new NamespacedId("minecraft", "overworld"));
	public static final DimensionId NETHER = new DimensionId(new NamespacedId("minecraft", "the_nether"));
	public static final DimensionId END = new DimensionId(new NamespacedId("minecraft", "the_end"));

	private final NamespacedId id;

	private DimensionId(NamespacedId id) {
		this.id = Objects.requireNonNull(id);
	}

	public static DimensionId fromNamespacedId(NamespacedId id) {
		Objects.requireNonNull(id);

		if (OVERWORLD.id.equals(id)) {
			return OVERWORLD;
		} else if (NETHER.id.equals(id)) {
			return NETHER;
		} else if (END.id.equals(id)) {
			return END;
		}

		return new DimensionId(id);
	}

	public static DimensionId fromNamespacedId(String namespace, String path) {
		return fromNamespacedId(new NamespacedId(namespace, path));
	}

	public NamespacedId asNamespacedId() {
		return id;
	}

	public String getNamespace() {
		return id.getNamespace();
	}

	public String getName() {
		return id.getName();
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}

		if (!(o instanceof DimensionId)) {
			return false;
		}

		return id.equals(((DimensionId) o).id);
	}

	@Override
	public int hashCode() {
		return id.hashCode();
	}

	@Override
	public String toString() {
		return id.getNamespace() + ":" + id.getName();
	}
}
