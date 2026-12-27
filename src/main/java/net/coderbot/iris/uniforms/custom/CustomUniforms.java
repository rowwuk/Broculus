package net.coderbot.iris.uniforms.custom;

import com.google.common.collect.ImmutableMap;
import it.unimi.dsi.fastutil.objects.*;
import kroppeb.stareval.element.ExpressionElement;
import kroppeb.stareval.expression.Expression;
import kroppeb.stareval.expression.VariableExpression;
import kroppeb.stareval.function.FunctionContext;
import kroppeb.stareval.function.FunctionReturn;
import kroppeb.stareval.function.Type;
import kroppeb.stareval.parser.Parser;
import kroppeb.stareval.resolver.ExpressionResolver;
import net.coderbot.iris.Iris;
import net.coderbot.iris.gl.uniform.LocationalUniformHolder;
import net.coderbot.iris.gl.uniform.UniformHolder;
import net.coderbot.iris.parsing.IrisFunctions;
import net.coderbot.iris.parsing.IrisOptions;
import net.coderbot.iris.parsing.VectorType;
import net.coderbot.iris.uniforms.custom.cached.CachedUniform;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;


public class CustomUniforms implements FunctionContext {
	private final Map<String, CachedUniform> variables = new Object2ObjectLinkedOpenHashMap<>();
	private final Map<String, Expression> variablesExpressions = new Object2ObjectLinkedOpenHashMap<>();
	private final CustomUniformFixedInputUniformsHolder inputHolder;
	private final List<CachedUniform> uniforms = new ArrayList<>();
	/** Every working uniform, with dependencies before their dependents. */
	private final List<CachedUniform> allUniforms;
	/** The subset of {@link #allUniforms} that is updated each frame. */
	private List<CachedUniform> uniformOrder;
	private boolean optimised = false;
	private final Map<Object, Object2IntMap<CachedUniform>> locationMap = new Object2ObjectOpenHashMap<>();
	private final Map<CachedUniform, List<CachedUniform>> dependsOn;
	private final Map<CachedUniform, List<CachedUniform>> requiredBy;

	private CustomUniforms(CustomUniformFixedInputUniformsHolder inputHolder, Map<String, Builder.Variable> variables) {
		this.inputHolder = inputHolder;
		ExpressionResolver resolver = new ExpressionResolver(
				IrisFunctions.functions,
				(name) -> {
					Type type = this.inputHolder.getType(name);
					if (type != null)
						return type;
					Builder.Variable variable = variables.get(name);
					if (variable != null)
						return variable.type;
					return null;
				},
				true);

		for (Builder.Variable variable : variables.values()) {
			try {
				Expression expression = resolver.resolveExpression(variable.type, variable.expression);
				CachedUniform cachedUniform = CachedUniform
						.forExpression(variable.name, variable.type, expression, this);
				this.addVariable(expression, cachedUniform);
				if (variable.uniform) {
					this.uniforms.add(cachedUniform);
				}
				//Iris.logger.info("Was able to resolve uniform " + variable.name + " = " + variable.expression);
			} catch (Exception e) {
				String message = e.getMessage();
				String logMessage = "Failed to resolve uniform " + variable.name + ", reason: " + message
						+ " ( = " + variable.expression + ")";
				if (message != null && (message.startsWith("Variable shadows build in uniform:")
						|| message.startsWith("Unknown variable:"))) {
					Iris.logger.warn(logMessage);
				} else {
					Iris.logger.warn(logMessage, e);
				}
			}
		}

		{
			// toposort

			this.dependsOn = new Object2ObjectOpenHashMap<>();
			this.requiredBy = new Object2ObjectOpenHashMap<>();
			Object2IntMap<CachedUniform> dependsOnCount = new Object2IntOpenHashMap<>();

			for (CachedUniform input : this.inputHolder.getAll()) {
				requiredBy.put(input, new ObjectArrayList<>());
			}

			for (CachedUniform input : this.variables.values()) {
				requiredBy.put(input, new ObjectArrayList<>());
			}

			FunctionReturn functionReturn = new FunctionReturn();
			Set<VariableExpression> requires = new ObjectOpenHashSet<>();
			Set<CachedUniform> brokenUniforms = new ObjectOpenHashSet<>();

			for (Map.Entry<String, Expression> entry : this.variablesExpressions.entrySet()) {
				requires.clear();

				entry.getValue().listVariables(requires);
				if (requires.isEmpty()) {
					continue;
				}

				CachedUniform uniform = this.variables.get(entry.getKey());

				List<CachedUniform> dependencies = new ArrayList<>();
				for (VariableExpression v : requires) {
					Expression evaluated = v.partialEval(this, functionReturn);
					if (evaluated instanceof CachedUniform) {
						dependencies.add((CachedUniform) evaluated);
					} else {
						// we are depending on a broken uniform
						brokenUniforms.add(uniform);
					}
				}

				if (dependencies.isEmpty()) {
					// can be empty if we rely on broken uniforms
					continue;
				}

				dependsOn.put(uniform, dependencies);
				dependsOnCount.put(uniform, dependencies.size());

				for (CachedUniform dependency : dependencies) {
					requiredBy.get(dependency).add(uniform);
				}
			}

			// actual toposort:
			List<CachedUniform> ordered = new ObjectArrayList<>();
			List<CachedUniform> free = new ObjectArrayList<>();

			// init
			for (CachedUniform entry : requiredBy.keySet()) {
				if (!dependsOnCount.containsKey(entry)) {
					free.add(entry);
				}
			}

			while (!free.isEmpty()) {
				CachedUniform pop = free.remove(free.size() - 1);
				if (!brokenUniforms.contains(pop)) {
					// only add those that aren't broken
					ordered.add(pop);
				} else {
					// mark all those that rely on use as broken too
					brokenUniforms.addAll(requiredBy.get(pop));
				}
				for (CachedUniform dependent : requiredBy.get(pop)) {
					int count = dependsOnCount.mergeInt(dependent, -1, Integer::sum);
					assert count >= 0;
					if (count == 0) {
						free.add(dependent);
						dependsOnCount.removeInt(dependent);
					}
				}
			}

			if (!brokenUniforms.isEmpty()) {
				Iris.logger.warn(
						"The following uniforms won't work, either because they are broken, or reference a broken uniform: \n" +
								brokenUniforms.stream().map(CachedUniform::getName).collect(Collectors.joining(", ")));
			}

			if (!dependsOnCount.isEmpty()) {
				throw new IllegalStateException("Circular reference detected between: " +
						dependsOnCount.object2IntEntrySet()
								.stream()
								.map(entry -> entry.getKey().getName() + " (" + entry.getIntValue() + ")")
								.collect(Collectors.joining(", "))
				);
			}

			this.allUniforms = ordered;
			this.uniformOrder = ordered;
		}
	}

	private void addVariable(Expression expression, CachedUniform uniform) throws Exception {
		String name = uniform.getName();
		if (this.variables.containsKey(name))
			throw new Exception("Duplicated variable: " + name);
		if (this.inputHolder.containsKey(name))
			throw new Exception("Variable shadows build in uniform: " + name);

		this.variables.put(name, uniform);
		this.variablesExpressions.put(name, expression);
	}

	public void assignTo(LocationalUniformHolder targetHolder) {
		Object2IntMap<CachedUniform> locations = new Object2IntOpenHashMap<>();
		for (CachedUniform uniform : this.allUniforms) {
			try {
				OptionalInt location = targetHolder.location(uniform.getName(), Type.convert(uniform.getType()));
				if (location.isPresent()) {
					locations.put(uniform, location.getAsInt());
				}
			} catch (Exception e){
				throw new RuntimeException(uniform.getName(), e);
			}
		}
		this.locationMap.put(targetHolder, locations);
	}

	public void mapholderToPass(LocationalUniformHolder holder, Object pass) {
		Object2IntMap<CachedUniform> locations = locationMap.remove(holder);

		if (locations == null) {
			return;
		}

		locationMap.put(pass, locations);

		// Sodium terrain programs are created lazily, long after the pipeline called optimise(). Make sure that uniforms
		// which are only used by such a program are updated too.
		if (optimised && !uniformOrder.containsAll(locations.keySet())) {
			optimise();
		}
	}


	public void update() {
		for (CachedUniform value : this.uniformOrder) {
			value.update();
		}
	}

	public void push(Object pass) {
		Object2IntMap<CachedUniform> uniforms = this.locationMap.get(pass);
		if (uniforms != null) {
			uniforms.forEach(CachedUniform::pushIfChanged);
		}
	}

	/**
	 * This function will do the following:
	 * <ul>
	 *     <li>
	 *         Skip updating unused uniforms
	 *     </li>
	 *     <li>
	 *         TODO: Create separate push lists for each renderpass
	 *     </li>
	 *     <li>
	 *         TODO: Sort the others in the correct execution line <p/>
	 *               note: that if a `EVERY_FRAME` depends on a `EVERY_TICK`, it has to correctly now that it's
	 *               dependency hasn't updated <br/>
	 *                  suggestion: set a boolean in the `EVERY_TICK` execution line saying this is a tick
	 *                  and have it set to false in the `EVERY_FRAME`. Depending on the value, `frameDependencies` or
	 *                  `allDependencies` lists are used
	 *     </li>
	 * </ul>
	 */
	public void optimise() {
		Set<CachedUniform> used = new ObjectOpenHashSet<>();

		for (Object2IntMap<CachedUniform> map : this.locationMap.values()) {
			used.addAll(map.keySet());
		}

		// Dependencies always come before their dependents in allUniforms, so walking it backwards finds everything that
		// is needed, directly or indirectly, by at least one pass.
		for (int i = this.allUniforms.size() - 1; i >= 0; i--) {
			CachedUniform uniform = this.allUniforms.get(i);

			if (used.contains(uniform)) {
				used.addAll(this.dependsOn.getOrDefault(uniform, Collections.emptyList()));
			}
		}

		Set<CachedUniform> previouslyActive = new ObjectOpenHashSet<>(this.uniformOrder);
		List<CachedUniform> active = new ObjectArrayList<>();

		for (CachedUniform uniform : this.allUniforms) {
			if (used.contains(uniform)) {
				active.add(uniform);

				if (!previouslyActive.contains(uniform)) {
					// This was skipped by the last update() call, so it doesn't have a usable value yet.
					uniform.update();
				}
			}
		}

		this.uniformOrder = active;
		this.optimised = true;
	}

	@Override
	public boolean hasVariable(String name) {
		return this.inputHolder.containsKey(name) || this.variables.containsKey(name);
	}

	@Override
	public Expression getVariable(String name) {
		// TODO: Make the simplify just return these ones
		final CachedUniform inputUniform = this.inputHolder.getUniform(name);
		if (inputUniform != null)
			return inputUniform;
		final CachedUniform customUniform = this.variables.get(name);
		if (customUniform != null)
			return customUniform;
		throw new RuntimeException("Unknown variable: " + name);
	}

	public static class Builder {
		Map<String, Variable> variables = new Object2ObjectLinkedOpenHashMap<>();

		public void addVariable(String type, String name, String expression, boolean isUniform) {
			if (variables.containsKey(name)) {
				Iris.logger.warn("Ignoring duplicated custom uniform name: " + name);
				return;
			}

			Type parsedType = types.get(type);
			if (parsedType == null) {
				Iris.logger.warn("Ignoring invalid uniform type: " + type + " of " + name);
				return;
			}

			try {
				ExpressionElement ast = Parser.parse(expression, IrisOptions.options);
				variables.put(name, new Variable(parsedType, name, ast, isUniform));
			} catch (Exception e) {
				Iris.logger.warn("Failed to parse custom variable/uniform " + name + " with expression " + expression, e);
			}
		}

		public CustomUniforms build(
				CustomUniformFixedInputUniformsHolder inputHolder
		) {
			Iris.logger.info("Starting custom uniform resolving");
			return new CustomUniforms(inputHolder, this.variables);
		}


		@SafeVarargs
		public final CustomUniforms build(
				Consumer<UniformHolder>... uniforms
		) {
			CustomUniformFixedInputUniformsHolder.Builder inputs = new CustomUniformFixedInputUniformsHolder.Builder();
			for (Consumer<UniformHolder> uniform : uniforms) {
				uniform.accept(inputs);
			}
			return this.build(inputs.build());
		}

		private static class Variable {
			final public Type type;
			final public String name;
			final public ExpressionElement expression;
			final public boolean uniform;

			public Variable(Type type, String name, ExpressionElement expression, boolean uniform) {
				this.type = type;
				this.name = name;
				this.expression = expression;
				this.uniform = uniform;
			}
		}

		final private static Map<String, Type> types = new ImmutableMap.Builder<String, Type>()
				.put("bool", Type.Boolean)
				.put("float", Type.Float)
				.put("int", Type.Int)
				.put("vec2", VectorType.VEC2)
				.put("vec3", VectorType.VEC3)
				.put("vec4", VectorType.VEC4)
				.build();


	}
}
