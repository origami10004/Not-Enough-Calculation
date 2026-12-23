package com.origami10004.necalc.calc;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.LinkedList;
import java.util.HashMap;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;
import org.hipparchus.optim.PointValuePair;
import org.hipparchus.optim.linear.*;
import org.hipparchus.optim.nonlinear.scalar.GoalType;

import com.origami10004.necalc.data.ProductionStep;
import com.origami10004.necalc.data.RecipeEntry;
import com.origami10004.necalc.Necalc;
import com.origami10004.necalc.data.CalculatorState;
import com.origami10004.necalc.data.RecipeState;
import com.origami10004.necalc.data.MachineState;
import com.origami10004.necalc.data.ingredient.*;

public class Solver {
	private static final double EPSILON = 1e-9;

	private static List<Ingredients> targets;
	private static List<RecipeEntry> recipes;

	private static HashMap<Ingredients, Integer> itemToId;
	private static HashMap<Integer, Integer> recipeToId;
	private static ArrayList<Ingredients> idToItem;
	private static ArrayList<Integer> idToRecipe;
	private static Set<Ingredients> inputItems;

	private static HashMap<Ingredients, ArrayList<Integer>> itemToRecipe;

	public static class Result {
		public List<ProductionStep> steps;
		public LinkedHashMap<Ingredients, IngEntry> inputRates;
		public LinkedHashMap<Ingredients, IngEntry> outputRates;
	}

	public static class IngEntry {
		public double rate;
		public boolean hidden;
		public IngEntry(double rate) {
			this.rate = rate;
			this.hidden = false;
		}
	}

	private static void preprocess() {
		itemToId = new HashMap<>();
		recipeToId = new HashMap<>();
		idToItem = new ArrayList<>();
		idToRecipe = new ArrayList<>();
		inputItems = new LinkedHashSet<>();

		itemToRecipe = new HashMap<>();
 		for (int i = 0; i < recipes.size(); i++) {
			RecipeEntry recipe = recipes.get(i);
			Map<Ingredients, Double> netOutputs = new LinkedHashMap<>();
			for (Ingredients output : recipe.getOutputs()) {
				netOutputs.merge(output.copy(), output.getValue(), Double::sum);
			}
			for (Ingredients input : recipe.getInputs()) {
				netOutputs.merge(input.copy(), -input.getValue(), Double::sum);
			}
			for (Map.Entry<Ingredients, Double> output : netOutputs.entrySet()) {
				if (output.getValue() > 0.0) {
					itemToRecipe.computeIfAbsent(output.getKey(), k -> new ArrayList<>()).add(i);
				}
			}
		}

		for (Ingredients target : targets) {
			dfs(target);
		}
	}
	private static void dfs(Ingredients item) {
		if (itemToId.containsKey(item)) {
			return;
		}
		if (itemToRecipe.containsKey(item)) {
			itemToId.put(item, idToItem.size());
			idToItem.add(item);
			for (int recipeIndex : itemToRecipe.get(item)) {
				if (!recipeToId.containsKey(recipeIndex)) {
					RecipeEntry recipe = recipes.get(recipeIndex);
					for (Ingredients input : recipe.getInputs()) {
						dfs(input.copy());
					}
					recipeToId.put(recipeIndex, idToRecipe.size());
					idToRecipe.add(recipeIndex);
				}
			}
		} else {
			inputItems.add(item);
		}
	}
	public static Result solve() {
		return solve(CalculatorState.getTargets(), RecipeState.getRecipes(), MachineState.getMachineSpeeds());
	}

	/**
	 * Solves a calculation from supplied data without requiring Minecraft state.
	 * This overload is also useful for importing and testing user-provided data.
	 */
	public static Result solve(List<Ingredients> suppliedTargets, List<RecipeEntry> suppliedRecipes,
			Map<Ingredients, Integer> suppliedMachineSpeeds) {
		Result res = new Result();
		res.steps = new ArrayList<>();
		targets = suppliedTargets;
		recipes = suppliedRecipes;
		res.inputRates = new LinkedHashMap<>();
		res.outputRates = new LinkedHashMap<>();
		if (targets.isEmpty() || recipes.isEmpty()) {
			return res;
		}
		preprocess();

		int n = idToRecipe.size();
		int m = idToItem.size();

		double[][] matrix = new double[m][n + m];
		double[] rates = new double[m];
		double[] cost = new double[n + m];

		Arrays.fill(cost, 1.0);
		
		// Recipes table
		for (int i = 0; i < n; i++) {
			RecipeEntry recipe = recipes.get(idToRecipe.get(i));
			Ingredients machine = recipe.getMachine();
				int speed = suppliedMachineSpeeds.getOrDefault(machine, 1);
			double craftsPerMinute = ((double)(1200.0 * speed)) / recipe.getTime();

			for (Ingredients output : recipe.getOutputs()) {
				Integer itemId = itemToId.get(output);
				if (itemId != null) matrix[itemId][i] += ((double)output.getValue()) * craftsPerMinute;
			}
			for (Ingredients input : recipe.getInputs()) {
				Integer itemId = itemToId.get(input);
				if (itemId != null) matrix[itemId][i] -= ((double)input.getValue()) * craftsPerMinute;
			}
		}

		// Failsafe table
		double maxCoeff = 0.0;
		double minCoeff = Double.MAX_VALUE;
		for (int i = 0; i < m; i++) {
			for (int j = 0; j < n; j++) {
				maxCoeff = Math.max(maxCoeff, Math.abs(matrix[i][j]));
				if (matrix[i][j] != 0.0) minCoeff = Math.min(minCoeff, Math.abs(matrix[i][j]));
			}
		}
		if (Necalc.logger != null) {
			Necalc.logger.info("Max coefficient in matrix: " + maxCoeff);
			Necalc.logger.info("Min coefficient in matrix: " + minCoeff);
		}

		for (int i = 0; i < m; i++) {
			matrix[i][n + i] = 1.0;
		}
		// set cost, arbitary value surely i wont need to increase this
		for (int i = 0; i < m; i++) {
			cost[n + i] = 1000000.0;
		}

		// Rates input
		for (Ingredients target : targets) {
			Integer itemId = itemToId.get(target);
			if (itemId != null) rates[itemId] = target.getValue();
			else {
				// If this happens, none of recipes produce target item, treat it as input item, but also technically output itself
				res.inputRates.put(target, new IngEntry(target.getValue()));
				res.outputRates.put(target, new IngEntry(target.getValue()));
				inputItems.remove(target);
			}
		}

		// Normalize each constraint to keep large recipe graphs numerically stable.
		// This does not change the feasible region, but prevents rates and recipe
		// coefficients from having unnecessarily different magnitudes.
		for (int i = 0; i < m; i++) {
			double rowScale = 0.0;
			for (int j = 0; j < matrix[i].length; j++) {
				rowScale = Math.max(rowScale, Math.abs(matrix[i][j]));
			}
			if (rowScale == 0.0) continue;
			for (int j = 0; j < matrix[i].length; j++) {
				matrix[i][j] /= rowScale;
			}
			rates[i] /= rowScale;
		}

		// for (int i = 0; i < n; i++) {
		// 	RecipeEntry recipe = recipes.get(idToRecipe.get(i));
		// 	Necalc.logger.info("Recipe " + i + " inputs:");
		// 	for (Ingredients input : recipe.getInputs()) {
		// 		Integer id = itemToId.get(input);
		// 		Necalc.logger.info("  " + input + "(" + input.serialize() + ") -> itemId=" + id);
		// 	}
		// }
		
		LinearObjectiveFunction objectiveFunction = new LinearObjectiveFunction(cost, 0.0);
		List<LinearConstraint> constraints = new ArrayList<>();
		for (int i = 0; i < m; i++) {
			constraints.add(new LinearConstraint(matrix[i], Relationship.GEQ, rates[i]));
		}
		SimplexSolver solver = new SimplexSolver(EPSILON);
		try {
			PointValuePair solution = solver.optimize(
					objectiveFunction,
					new LinearConstraintSet(constraints),
					GoalType.MINIMIZE,
					new NonNegativeConstraint(true),
					PivotSelectionRule.BLAND);
			double[] solutionPoint = solution.getPoint();
			double optimalValue = solution.getValue();

			// for (int i = 0; i < m; i++) {
			// 	double netFlow = 0;
			// 	for (int j = 0; j < n; j++) {
			// 		netFlow += matrix[i][j] * solutionPoint[j];
			// 	}
			// 	Necalc.logger.info("Item " + idToItem.get(i) + "(" + idToItem.get(i).serialize() + 
			// 			") net flow: " + netFlow + " required: " + rates[i]);
			// }

			for (int i = n - 1; i >= 0; i--) {
				double machineCount = solutionPoint[i];
				if (machineCount < EPSILON) continue;

				RecipeEntry recipe = recipes.get(idToRecipe.get(i));
					int speed = suppliedMachineSpeeds.getOrDefault(recipe.getMachine(), 1);
				double craftsPerMinute = ((double)(1200.0 * speed)) / recipe.getTime();
				double recipePerMinute = machineCount * craftsPerMinute;

				res.steps.add(new ProductionStep(recipe, machineCount, recipePerMinute));

				for (Ingredients output : recipe.getOutputs()) {
					double outputRate = ((double) output.getValue()) * recipePerMinute;
					if (inputItems.contains(output)) {
						res.inputRates.put(output, new IngEntry(res.inputRates.getOrDefault(output, new IngEntry(0.0)).rate - outputRate));
						continue;
					}
					IngEntry current = res.outputRates.get(output);
					double netRate = (current == null ? 0.0 : current.rate) + outputRate;
					res.outputRates.putIfAbsent(output, new IngEntry(0.0));
					res.outputRates.get(output).rate = netRate;
				}

				for (Ingredients input : recipe.getInputs()) {
					double inputRate = ((double) input.getValue()) * recipePerMinute;
					if (inputItems.contains(input)) {
						res.inputRates.put(input, new IngEntry(res.inputRates.getOrDefault(input, new IngEntry(0.0)).rate + inputRate));
					} else {
						res.outputRates.putIfAbsent(input, new IngEntry(0.0));
						res.outputRates.get(input).rate -= inputRate;
					}
				}
			}

			for (int i = 0; i < m; i++) {
				double inputRate = solutionPoint[n + i];
				if (inputRate > EPSILON) {
					Ingredients inputItem = idToItem.get(i);
					res.inputRates.put(inputItem, new IngEntry(res.inputRates.getOrDefault(inputItem, new IngEntry(0.0)).rate + inputRate));
				}
			}

			res.outputRates.entrySet().removeIf(entry -> entry.getValue().rate <= EPSILON);
			res.inputRates.entrySet().removeIf(entry -> entry.getValue().rate <= EPSILON);

		} catch (Exception e) {
			if (Necalc.logger != null) {
				Necalc.logger.error("Error during optimization: " + e.getMessage());
			} else {
				e.printStackTrace();
			}
		}
		return res;
	}
}
