/*
 * MIT License
 *
 * Copyright (c) 2020 Azercoco & Technici4n
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package aztech.modern_industrialization.machines.components;

import static aztech.modern_industrialization.util.Simulation.ACT;
import static aztech.modern_industrialization.util.Simulation.SIMULATE;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIAdvancementTriggers;
import aztech.modern_industrialization.api.machine.component.CrafterAccess;
import aztech.modern_industrialization.api.machine.component.InventoryAccess;
import aztech.modern_industrialization.compat.almostunified.AlmostUnifiedFacade;
import aztech.modern_industrialization.inventory.AbstractConfigurableStack;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.MachineComponent;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.machines.recipe.MachineRecipeType;
import aztech.modern_industrialization.machines.recipe.condition.MachineProcessCondition;
import aztech.modern_industrialization.stats.PlayerStatistics;
import aztech.modern_industrialization.stats.PlayerStatisticsData;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.fluid.FluidVariant;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.item.ItemVariant;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.storage.TransferVariant;
import aztech.modern_industrialization.util.Simulation;
import com.google.common.base.Function;
import com.google.common.base.Preconditions;
import com.google.common.base.Predicate;
import com.google.common.base.Supplier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import org.jspecify.annotations.Nullable;

public class CrafterComponent implements MachineComponent.ServerOnly, CrafterAccess {
    private final MachineProcessCondition.Context conditionContext;

    public CrafterComponent(MachineBlockEntity blockEntity, Inventory inventory, Behavior behavior) {
        this.inventory = inventory;
        this.behavior = behavior;
        this.conditionContext = () -> blockEntity;
    }

    public interface Inventory extends InventoryAccess {
        List<ConfigurableItemStack> getItemInputs();

        List<ConfigurableItemStack> getItemOutputs();

        List<ConfigurableFluidStack> getFluidInputs();

        List<ConfigurableFluidStack> getFluidOutputs();

        int hash();
    }

    public interface Behavior {
        default boolean isEnabled() {
            return true;
        }

        long consumeEu(long max, Simulation simulation);

        default boolean banRecipe(MachineRecipe recipe) {
            return recipe.eu > getMaxRecipeEu();
        }

        MachineRecipeType recipeType();

        long getBaseRecipeEu();

        long getMaxRecipeEu();

        default boolean isOverdriving() {
            return false;
        }

        default void onCraft() {}

        // can't use getWorld() or the remapping will fail
        ServerLevel getCrafterWorld();

        default int getMaxFluidOutputs() {
            return Integer.MAX_VALUE;
        }

        @Nullable
        UUID getOwnerUuid();

        default PlayerStatistics getStatsOrDummy() {
            var uuid = getOwnerUuid();
            if (uuid == null) {
                return PlayerStatistics.DUMMY;
            } else {
                return PlayerStatisticsData.get(getCrafterWorld().getServer()).get(uuid);
            }
        }

        /**
         * If {@code true}, {@link #takeFluidInputs} will only allow each fluid stack to be used
         * for up to one fluid input. This is used for the fusion reactor.
         */
        default boolean oneFluidInputPerStack() {
            return false;
        }
    }

    private final Inventory inventory;
    private final Behavior behavior;

    @Nullable
    private RecipeHolder<MachineRecipe> activeRecipe = null;
    @Nullable
    private ResourceLocation delayedActiveRecipe;

    private boolean matchesMultipleRecipes;
    private boolean finishedRecipe;

    private long usedEnergy;
    private long recipeEnergy;
    private long recipeMaxEu;

    private int efficiencyTicks;
    private int maxEfficiencyTicks;

    private long previousBaseEu = -1;
    private long previousMaxEu = -1;

    private int lastInvHash = 0;
    private int lastForcedTick = 0;

    @Override
    public float getProgress() {
        if (finishedRecipe) {
            return 1f;
        }
        return (float) usedEnergy / recipeEnergy;
    }

    @Override
    public int getEfficiencyTicks() {
        return efficiencyTicks;
    }

    @Override
    public int getMaxEfficiencyTicks() {
        return maxEfficiencyTicks;
    }

    @Override
    public boolean hasActiveRecipe() {
        return activeRecipe != null;
    }

    @Override
    public boolean matchesMultipleRecipes() {
        return matchesMultipleRecipes;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public Behavior getBehavior() {
        return behavior;
    }

    public void decreaseEfficiencyTicks() {
        resetFinishedState();
        efficiencyTicks = Math.max(efficiencyTicks - 1, 0);
        clearActiveRecipeIfPossible();
    }

    public void increaseEfficiencyTicks(int increment) {
        efficiencyTicks = Math.min(efficiencyTicks + increment, maxEfficiencyTicks);
    }

    @Override
    public long getCurrentRecipeEu() {
        Preconditions.checkArgument(hasActiveRecipe());
        return recipeMaxEu;
    }

    @Override
    public long getBaseRecipeEu() {
        Preconditions.checkArgument(hasActiveRecipe());
        return activeRecipe.value().eu;
    }

    /**
     * Perform a crafter tick, and return whether the crafter is active after the
     * tick.
     */
    public boolean tickRecipe() {
        if (behavior.getCrafterWorld().isClientSide()) {
            throw new IllegalStateException("May not call client side.");
        }
        resetFinishedState();
        boolean isActive;
        boolean isEnabled = behavior.isEnabled();

        loadDelayedActiveRecipe();

        // START RECIPE IF NECESSARY
        // usedEnergy == 0 means that no recipe is currently started
        boolean recipeStarted = false;
        if (usedEnergy == 0 && isEnabled) {
            if (behavior.consumeEu(1, SIMULATE) == 1) {
                boolean matchesMultipleRecipesBefore = matchesMultipleRecipes;
                recipeStarted = updateActiveRecipe();
                if (matchesMultipleRecipes && !matchesMultipleRecipesBefore) {
                    behavior.getStatsOrDummy().triggerAdvancement(behavior.getCrafterWorld(), MIAdvancementTriggers.OVERLAPPING_RECIPES);
                }
            }
        }

        if (activeRecipe != null) {
            lastForcedTick = 0;
        }

        // PROCESS RECIPE TICK
        long eu = 0;
        if (activeRecipe != null) {
            if ((usedEnergy > 0 || recipeStarted) && isEnabled) {
                recipeMaxEu = getRecipeMaxEu(activeRecipe.value().eu, recipeEnergy, efficiencyTicks);
                eu = activeRecipe.value().conditionsMatch(conditionContext)
                        ? behavior.consumeEu(Math.min(recipeMaxEu, recipeEnergy - usedEnergy), ACT)
                        : 0;
                isActive = eu > 0;
                usedEnergy += eu;

                if (usedEnergy == recipeEnergy) {
                    putItemOutputs(activeRecipe.value(), false, false);
                    putFluidOutputs(activeRecipe.value(), false, false);
                    usedEnergy = 0;
                    finishedRecipe = true;
                    behavior.onCraft();
                }
            } else if (behavior.isOverdriving()) {
                eu = activeRecipe.value().conditionsMatch(conditionContext) ? behavior.consumeEu(recipeMaxEu, ACT) : 0;
                isActive = eu > 0;
            } else {
                isActive = false;
            }
        } else {
            isActive = false;
        }

        if (activeRecipe != null) {
            if (previousBaseEu != behavior.getBaseRecipeEu() || previousMaxEu != behavior.getMaxRecipeEu()) {
                previousBaseEu = behavior.getBaseRecipeEu();
                previousMaxEu = behavior.getMaxRecipeEu();
                maxEfficiencyTicks = getRecipeMaxEfficiencyTicks(activeRecipe.value());
                efficiencyTicks = Math.min(efficiencyTicks, maxEfficiencyTicks);
            }

        }

        // ADD OR REMOVE EFFICIENCY TICKS
        // If we finished a recipe, we can add an efficiency tick
        if (finishedRecipe) {
            if (efficiencyTicks < maxEfficiencyTicks)
                ++efficiencyTicks;
        } else if (eu < recipeMaxEu) { // If we didn't use the max energy this tick and the recipe is still ongoing,
            // remove one efficiency tick
            if (efficiencyTicks > 0) {
                efficiencyTicks--;
            }
        }

        // If the recipe is done, allow starting another one when the efficiency reaches zero.
        // A recipe that finished this tick is kept so the following GUI sync reports 100% instead of blanking.
        // Only matters when maxEfficiencyTicks == 0; otherwise the recipe is retained anyway.
        if (!finishedRecipe) {
            clearActiveRecipeIfPossible();
        }

        return isActive;
    }

    private void clearActiveRecipeIfPossible() {
        if (efficiencyTicks == 0 && usedEnergy == 0) {
            activeRecipe = null;
        }
    }

    /**
     * Attempt to re-lock hatches to continue the active recipe.
     *
     * @return True if there is no current recipe or if the hatches could be locked
     *         for it, false otherwise.
     */
    public boolean tryContinueRecipe() {
        loadDelayedActiveRecipe();

        if (activeRecipe != null) {
            if (putItemOutputs(activeRecipe.value(), true, false) && putFluidOutputs(activeRecipe.value(), true, false)) {
                // Relock stacks
                putItemOutputs(activeRecipe.value(), true, true);
                putFluidOutputs(activeRecipe.value(), true, true);
            } else {
                return false;
            }
        }

        return true;
    }

    private void loadDelayedActiveRecipe() {
        if (delayedActiveRecipe != null) {
            activeRecipe = behavior.recipeType().getRecipe(behavior.getCrafterWorld(), delayedActiveRecipe);
            delayedActiveRecipe = null;
            if (activeRecipe == null) { // If a recipe got removed, we need to reset the efficiency and the used energy
                // to allow the machine to resume processing.
                efficiencyTicks = 0;
                usedEnergy = 0;
            }
        }
    }

    private static boolean areAllSlotsLocked(List<? extends AbstractConfigurableStack> slots) {
        for (var output : slots) {
            if (!output.canPlayerLock()) {
                return true;
            }
            if (!output.isPlayerLocked()) {
                return false;
            }
        }
        return true;
    }

    private boolean areAllOutputSlotsLocked() {
        return areAllSlotsLocked(inventory.getItemOutputs()) &&
                areAllSlotsLocked(inventory.getFluidOutputs());
    }

    private boolean shouldUpdateActiveRecipe() {
        int currentHash = inventory.hash();
        if (currentHash == lastInvHash) {
            if (lastForcedTick == 0) {
                lastForcedTick = 100;
            } else {
                --lastForcedTick;
                return false;
            }
        } else {
            lastInvHash = currentHash;
        }
        return true;
    }

    private boolean updateActiveRecipe() {
        if (!shouldUpdateActiveRecipe()) {
            return false;
        }
        // Only then can we run the iteration over the recipes
        var outputsLocked = areAllOutputSlotsLocked();
        RecipeHolder<MachineRecipe> newActiveRecipe = null;
        for (RecipeHolder<MachineRecipe> recipe : getRecipes()) {
            if (behavior.banRecipe(recipe.value()))
                continue;
            if (canStartRecipe(recipe.value())) {
                if (newActiveRecipe != null) {
                    if (overlaps(newActiveRecipe.value(), recipe.value())) {
                        matchesMultipleRecipes = true;
                        return false;
                    }
                    continue;
                }
                newActiveRecipe = recipe;
                if (outputsLocked) {
                    break;
                }
            }
        }
        matchesMultipleRecipes = false;
        if (newActiveRecipe != null && tryStartRecipe(newActiveRecipe.value())) {
            // Make sure we recalculate the max efficiency ticks if the recipe changes or if
            // the efficiency has reached 0 (the latter is to recalculate the efficiency for
            // 0.3.6 worlds without having to break and replace the machines)
            if (activeRecipe != newActiveRecipe || efficiencyTicks == 0) {
                maxEfficiencyTicks = getRecipeMaxEfficiencyTicks(newActiveRecipe.value());
            }
            activeRecipe = newActiveRecipe;
            usedEnergy = 0;
            recipeEnergy = newActiveRecipe.value().getTotalEu();
            recipeMaxEu = getRecipeMaxEu(newActiveRecipe.value().eu, recipeEnergy, efficiencyTicks);
            return true;
        }
        return false;
    }

    private boolean overlaps(MachineRecipe first, MachineRecipe second) {
        // When we find which ingredient matches, check if the second recipe has an ingredient that also matches this stack
        // We must do an overlap check this way because ingredients are not able to be easily compared against each other aside from equality
        for (var stack : inventory.getFluidInputs()) {
            for (var input : first.fluidInputs) {
                if (input.fluid().test(stack.toStack())) {
                    for (var otherInput : second.fluidInputs) {
                        if (otherInput.fluid().test(stack.toStack())) {
                            return true;
                        }
                    }
                }
            }
        }
        for (var stack : inventory.getItemInputs()) {
            for (var input : first.itemInputs) {
                if (input.matches(stack.toStack())) {
                    for (var otherInput : second.itemInputs) {
                        if (otherInput.matches(stack.toStack())) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private Iterable<RecipeHolder<MachineRecipe>> getRecipes() {
        if (efficiencyTicks > 0) {
            return Collections.singletonList(activeRecipe);
        } else {
            return getRecipes(behavior.getCrafterWorld(), behavior.recipeType(), inventory.getItemInputs());
        }
    }

    public static Collection<RecipeHolder<MachineRecipe>> getRecipes(ServerLevel level, MachineRecipeType recipeType, List<ConfigurableItemStack> itemInputs) {
        Set<RecipeHolder<MachineRecipe>> recipes = new HashSet<>(recipeType.getFluidOnlyRecipes(level));
        for (ConfigurableItemStack stack : itemInputs) {
            if (!stack.isEmpty()) {
                recipes.addAll(recipeType.getMatchingRecipes(level, stack.getResource().getItem()));
            }
        }
        return recipes;
    }

    private boolean canStartRecipe(MachineRecipe recipe) {
        return takeItemInputs(recipe, true) && takeFluidInputs(recipe, true) && putItemOutputs(recipe, true, false)
                && putFluidOutputs(recipe, true, false) && recipe.conditionsMatch(conditionContext);
    }

    /**
     * Try to start a recipe. Return true if success, false otherwise. If false,
     * nothing was changed.
     */
    private boolean tryStartRecipe(MachineRecipe recipe) {
        if (canStartRecipe(recipe)) {
            takeItemInputs(recipe, false);
            takeFluidInputs(recipe, false);
            putItemOutputs(recipe, true, true);
            putFluidOutputs(recipe, true, true);
            return true;
        } else {
            return false;
        }
    }

    private long getRecipeMaxEu(long recipeEu, long totalEu, int efficiencyTicks) {
        long baseEu = Math.max(behavior.getBaseRecipeEu(), recipeEu);
        long overclockedEu = baseEu + efficiencyTicks * totalEu / (20 * 30);
        return Math.min(totalEu, Math.min(overclockedEu, behavior.getMaxRecipeEu()));
    }

    private int getRecipeMaxEfficiencyTicks(MachineRecipe recipe) {
        long eu = recipe.eu;
        long totalEu = recipe.getTotalEu();
        for (int ticks = 0; true; ++ticks) {
            if (getRecipeMaxEu(eu, totalEu, ticks) == Math.min(behavior.getMaxRecipeEu(), totalEu))
                return ticks;
        }
    }

    public void writeNbt(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("usedEnergy", this.usedEnergy);
        tag.putLong("recipeEnergy", this.recipeEnergy);
        tag.putLong("recipeMaxEu", this.recipeMaxEu);
        if (activeRecipe != null) {
            tag.putString("activeRecipe", this.activeRecipe.id().toString());
        } else if (delayedActiveRecipe != null) {
            tag.putString("activeRecipe", this.delayedActiveRecipe.toString());
        }
        tag.putInt("efficiencyTicks", this.efficiencyTicks);
        tag.putInt("maxEfficiencyTicks", this.maxEfficiencyTicks);
        tag.putBoolean("finishedRecipe", this.finishedRecipe);
    }

    public void readNbt(CompoundTag tag, HolderLookup.Provider registries, boolean isUpgradingMachine) {
        this.usedEnergy = tag.getInt("usedEnergy");
        this.recipeEnergy = tag.getInt("recipeEnergy");
        this.recipeMaxEu = tag.getInt("recipeMaxEu");
        this.delayedActiveRecipe = tag.contains("activeRecipe") ? ResourceLocation.parse(tag.getString("activeRecipe")) : null;
        if (delayedActiveRecipe == null && usedEnergy > 0) {
            usedEnergy = 0;
            MI.LOGGER.error("Had to set the usedEnergy of CrafterComponent to 0, but that should never happen!");
        }
        this.efficiencyTicks = tag.getInt("efficiencyTicks");
        this.maxEfficiencyTicks = tag.getInt("maxEfficiencyTicks");
        this.finishedRecipe = tag.getBoolean("finishedRecipe");
    }

    public static boolean doInputsMatch(List<ConfigurableItemStack> itemInputs, List<ConfigurableFluidStack> fluidInputs, MachineRecipe recipe) {
        return takeItemInputs(itemInputs, PlayerStatistics.DUMMY, recipe, true) &&
                takeFluidInputs(fluidInputs, PlayerStatistics.DUMMY, recipe, false, true);
    }

    protected boolean takeItemInputs(MachineRecipe recipe, boolean simulate) {
        return takeItemInputs(inventory.getItemInputs(), behavior.getStatsOrDummy(), recipe, simulate);
    }

    protected static boolean takeItemInputs(List<ConfigurableItemStack> baseList, PlayerStatistics stats, MachineRecipe recipe, boolean simulate) {
        long[] used = simulate ? new long[baseList.size()] : null;

        boolean ok = true;
        for (MachineRecipe.ItemInput input : recipe.itemInputs) {
            if (!simulate && input.probability() < 1) { // if we are not simulating, there is a chance we don't need to take this output
                if (ThreadLocalRandom.current().nextFloat() >= input.probability()) {
                    continue;
                }
            }
            int remainingAmount = input.amount();
            for (int stackIndex = 0; stackIndex < baseList.size(); stackIndex++) {
                ConfigurableItemStack stack = baseList.get(stackIndex);
                long amount = stack.getAmount();
                if (simulate) {
                    amount -= used[stackIndex];
                }

                if (amount <= 0 || !stack.getResource().test(input.ingredient())) {
                    continue;
                }

                int taken = Math.min((int) amount, remainingAmount);
                if (taken <= 0) {
                    continue;
                }

                if (!simulate) {
                    stats.addUsedItems(stack.getResource().getItem(), taken);
                    stack.decrement(taken);
                } else {
                    used[stackIndex] += taken;
                }

                remainingAmount -= taken;
                if (remainingAmount == 0)
                    break;
            }
            if (remainingAmount > 0)
                ok = false;
        }

        return ok;
    }

    protected boolean takeFluidInputs(MachineRecipe recipe, boolean simulate) {
        return takeFluidInputs(inventory.getFluidInputs(), behavior.getStatsOrDummy(), recipe, behavior.oneFluidInputPerStack(), simulate);
    }

    protected static boolean takeFluidInputs(List<ConfigurableFluidStack> baseList, PlayerStatistics stats, MachineRecipe recipe, boolean oneInputPerStack, boolean simulate) {
        boolean[] usedStacks = oneInputPerStack ? new boolean[baseList.size()] : null;
        long[] used = simulate ? new long[baseList.size()] : null;

        boolean ok = true;
        for (MachineRecipe.FluidInput input : recipe.fluidInputs) {
            if (!simulate && input.probability() < 1) { // if we are not simulating, there is a chance we don't need to take this output
                if (ThreadLocalRandom.current().nextFloat() >= input.probability()) {
                    continue;
                }
            }

            long remainingAmount = input.amount();
            for (int stackIndex = 0; stackIndex < baseList.size(); ++stackIndex) {
                if (oneInputPerStack && usedStacks[stackIndex]) {
                    continue;
                }

                ConfigurableFluidStack stack = baseList.get(stackIndex);
                long amount = stack.getAmount();
                if (simulate) {
                    amount -= used[stackIndex];
                }

                if (amount <= 0 || !fluidIngredientMatch(stack.getResource(), input.fluid())) {
                    continue;
                }

                long taken = Math.min(amount, remainingAmount);
                if (taken <= 0) {
                    continue;
                }

                if (oneInputPerStack) {
                    usedStacks[stackIndex] = true;
                }

                if (!simulate) {
                    stats.addUsedFluids(stack.getResource().getFluid(), taken);
                    stack.decrement(taken);
                } else {
                    used[stackIndex] += taken;
                }

                remainingAmount -= taken;
                if (remainingAmount == 0) {
                    break;
                }
            }
            if (remainingAmount > 0)
                ok = false;
        }
        return ok;
    }

    private static boolean fluidIngredientMatch(FluidVariant resource, FluidIngredient ingredient) {
        if (ingredient.isSimple()) {
            for (var stack : ingredient.getStacks()) {
                if (resource.equals(FluidVariant.of(stack.getFluid()))) {
                    return true;
                }
            }
            return false;
        } else {
            return ingredient.test(resource.toStack(1));
        }
    }

    private record OptimizedUpdatedStacksArray<T>(List<T> baseList, T @Nullable [] updatedStacks, Function<T, T> copyFunction) {
        public T get(int index) {
            T stack = updatedStacks[index];
            if (stack == null) {
                stack = baseList.get(index);
            }
            return stack;
        }

        public T getToModify(T baseValue, int index) {
            var simStack = updatedStacks[index];
            if (simStack == null) {
                simStack = copyFunction.apply(baseValue);
                updatedStacks[index] = simStack;
            }
            return simStack;
        }
    }

    protected boolean putItemOutputs(MachineRecipe recipe, boolean simulate, boolean toggleLock) {
        List<ConfigurableItemStack> baseList = inventory.getItemOutputs();
        var simulatedStacks = simulate ? new OptimizedUpdatedStacksArray<>(baseList, new ConfigurableItemStack[baseList.size()], ConfigurableItemStack::new) : null;

        List<Integer> locksToToggle = new ArrayList<>();
        List<Item> lockItems = new ArrayList<>();

        boolean ok = true;
        for (MachineRecipe.ItemOutput output : recipe.itemOutputs) {
            if (output.probability() < 1) {
                if (simulate)
                    continue; // don't check output space for probabilistic recipes
                float randFloat = ThreadLocalRandom.current().nextFloat();
                if (randFloat > output.probability())
                    continue;
            }
            int remainingAmount = output.amount();
            // Try to insert in non-empty stacks or locked first, then also allow insertion
            // in empty stacks.
            for (int loopRun = 0; loopRun < 2; loopRun++) {
                for (int stackIndex = 0; stackIndex < baseList.size(); stackIndex++) {
                    var stack = simulate ? simulatedStacks.get(stackIndex) : baseList.get(stackIndex);
                    ItemVariant key = stack.getResource();
                    if (stack.isResourceAllowedByLock(output.variant()) &&
                            (key.equals(output.variant()) || key.isBlank())) {
                        // If simulating or chanced output or is the first try, respect the adjusted capacity.
                        // If putting the output on the second try, don't respect the adjusted capacity in case it was
                        // reduced during the processing.
                        int remainingCapacity = simulate || output.probability() < 1 || loopRun == 0
                                ? (int) stack.getRemainingCapacityFor(output.variant())
                                : output.variant().getMaxStackSize() - (int) stack.getAmount();
                        int ins = Math.min(remainingAmount, remainingCapacity);
                        if (ins > 0) {
                            if (key.isBlank()) {
                                if (stack.isMachineLocked() || stack.isPlayerLocked() || loopRun == 1) {
                                    var stackToModify = simulate ? simulatedStacks.getToModify(stack, stackIndex) : stack;
                                    stackToModify.setAmount(ins);
                                    stackToModify.setKey(output.variant());
                                } else {
                                    ins = 0;
                                }
                            } else {
                                var stackToModify = simulate ? simulatedStacks.getToModify(stack, stackIndex) : stack;
                                stackToModify.increment(ins);
                            }
                        }
                        remainingAmount -= ins;
                        // ins changed inside of previous if, need to check again!
                        if (ins > 0) {
                            locksToToggle.add(stackIndex);
                            lockItems.add(output.variant().getItem());
                            if (!simulate) {
                                behavior.getStatsOrDummy().addProducedItems(behavior.getCrafterWorld(), output.variant().getItem(), ins);
                            }
                        }
                        if (remainingAmount == 0)
                            break;
                    }
                }
            }
            if (remainingAmount > 0)
                ok = false;
        }

        if (toggleLock) {
            for (int i = 0; i < locksToToggle.size(); i++) {
                baseList.get(locksToToggle.get(i)).enableMachineLock(lockItems.get(i));
            }
        }
        return ok;
    }

    protected boolean putFluidOutputs(MachineRecipe recipe, boolean simulate, boolean toggleLock) {
        List<ConfigurableFluidStack> baseList = inventory.getFluidOutputs();
        var simulatedStacks = simulate ? new OptimizedUpdatedStacksArray<>(baseList, new ConfigurableFluidStack[baseList.size()], ConfigurableFluidStack::new) : null;

        List<Integer> locksToToggle = new ArrayList<>();
        List<Fluid> lockFluids = new ArrayList<>();

        boolean ok = true;
        for (int i = 0; i < Math.min(recipe.fluidOutputs.size(), behavior.getMaxFluidOutputs()); ++i) {
            MachineRecipe.FluidOutput output = recipe.fluidOutputs.get(i);
            if (output.probability() < 1) {
                if (simulate)
                    continue; // don't check output space for probabilistic recipes
                float randFloat = ThreadLocalRandom.current().nextFloat();
                if (randFloat > output.probability())
                    continue;
            }
            // First, try to find a slot that contains the fluid. If we couldn't find one,
            // we insert in any stack
            outer:
            for (int tries = 0; tries < 2; ++tries) {
                for (int stackIndex = 0; stackIndex < baseList.size(); stackIndex++) {
                    ConfigurableFluidStack stack = simulate ? simulatedStacks.get(stackIndex) : baseList.get(stackIndex);
                    FluidVariant outputKey = FluidVariant.of(output.fluid());
                    if (stack.isResourceAllowedByLock(outputKey)
                            && ((tries == 1 && stack.isResourceBlank()) || stack.getResource().equals(outputKey))) {
                        long inserted = Math.min(output.amount(), stack.getRemainingSpace());
                        if (inserted > 0) {
                            var stackToModify = simulate ? simulatedStacks.getToModify(stack, stackIndex) : stack;
                            stackToModify.setKey(outputKey);
                            stackToModify.increment(inserted);
                            locksToToggle.add(stackIndex);
                            lockFluids.add(output.fluid());
                            if (!simulate) {
                                behavior.getStatsOrDummy().addProducedFluids(output.fluid(), inserted);
                            }
                        }
                        if (inserted < output.amount()) {
                            ok = false;
                        }
                        break outer;
                    }
                }
                if (tries == 1) {
                    ok = false;
                }
            }
        }

        if (toggleLock) {
            for (int i = 0; i < locksToToggle.size(); i++) {
                baseList.get(locksToToggle.get(i)).enableMachineLock(lockFluids.get(i));
            }
        }
        return ok;
    }

    /**
     * Runs at the start of every tick, after the completion tick's GUI sync: the finished craft drops its 100%
     * progress and output locks here.
     */
    private void resetFinishedState() {
        if (finishedRecipe) {
            finishedRecipe = false;
            clearLocks();
        }
    }

    protected void clearLocks() {
        for (ConfigurableItemStack stack : inventory.getItemOutputs()) {
            if (stack.isMachineLocked())
                stack.disableMachineLock();
        }
        for (ConfigurableFluidStack stack : inventory.getFluidOutputs()) {
            if (stack.isMachineLocked())
                stack.disableMachineLock();
        }
    }

    private record LockEntry<T>(Predicate<T> matches, long amount, Supplier<@Nullable T> target) {}

    private static <T, K extends TransferVariant<T>, S extends AbstractConfigurableStack<T, K>> boolean handleLocking(
            List<S> stacks,
            LockEntry<T> entry) {
        long requiredAmount = entry.amount();
        for (S stack : stacks) {
            if (stack.getLockedInstance() != null && entry.matches().apply(stack.getLockedInstance())) {
                requiredAmount -= stack.getTotalCapacityFor(stack.getLockedInstance());
                if (requiredAmount <= 0) {
                    // We have all we need already
                    return true;
                }
            }
        }
        var newLockedInstance = entry.target().get();
        if (newLockedInstance == null) {
            return false;
        }

        return AbstractConfigurableStack.playerLockNoOverride(newLockedInstance, requiredAmount, stacks) <= 0;
    }

    private static <T, K extends TransferVariant<T>, S extends AbstractConfigurableStack<T, K>> void lockGroup(
            List<S> stacks,
            List<LockEntry<T>> entries,
            boolean overwrite,
            Consumer<S> evict) {
        if (lockEntries(stacks, entries) || !overwrite) {
            return;
        }
        // Not enough free slots: replace the player locks that serve no entry of this recipe
        for (S stack : stacks) {
            if (stack.isPlayerLockedExcept(instance -> entries.stream().anyMatch(entry -> entry.matches().apply(instance)))) {
                evict.accept(stack);
                stack.clearPlayerLock();
            }
        }
        lockEntries(stacks, entries);
    }

    private static <T, K extends TransferVariant<T>, S extends AbstractConfigurableStack<T, K>> boolean lockEntries(
            List<S> stacks,
            List<LockEntry<T>> entries) {
        boolean satisfied = true;
        for (var entry : entries) {
            satisfied &= handleLocking(stacks, entry);
        }
        return satisfied;
    }

    private static void evictItems(ConfigurableItemStack stack, Player player) {
        if (stack.isEmpty()) {
            return;
        }
        var evicted = stack.getResource().toStack((int) stack.getAmount());
        stack.empty();
        player.getInventory().placeItemBackInInventory(evicted);
    }

    public void lockRecipe(ResourceLocation recipeId, net.minecraft.world.entity.player.Inventory inventory, boolean overwrite) {
        // Find MachineRecipe
        Optional<RecipeHolder<MachineRecipe>> optionalMachineRecipe = behavior.recipeType().getRecipesWithCache(behavior.getCrafterWorld()).stream()
                .filter(recipe -> recipe.id().equals(recipeId)).findFirst();
        if (optionalMachineRecipe.isEmpty())
            return;
        var recipe = optionalMachineRecipe.get();

        List<LockEntry<Item>> itemInputs = new ArrayList<>();
        for (MachineRecipe.ItemInput input : recipe.value().itemInputs) {
            itemInputs.add(new LockEntry<>(
                    item -> input.matches(new ItemStack(item)),
                    input.amount(),
                    () -> {
                        // Find the first match in the player inventory (useful for logs for example)
                        for (int i = 0; i < inventory.getContainerSize(); i++) {
                            ItemStack playerStack = inventory.getItem(i);
                            if (!playerStack.isEmpty() && input.matches(new ItemStack(playerStack.getItem()))) {
                                return playerStack.getItem();
                            }
                        }
                        List<Item> inputItems = input.getInputItems();
                        // Find the preferred item with Almost Unified if possible
                        if (!inputItems.isEmpty()) {
                            var targetItem = AlmostUnifiedFacade.INSTANCE.getTargetItem(inputItems.getFirst());
                            if (targetItem != null) {
                                return targetItem;
                            }
                        }
                        // Find the first match that is an item from MI or vanilla (useful for ingots for example)
                        for (Item item : inputItems) {
                            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                            if (id.getNamespace().equals(MI.ID) || id.getNamespace().equals("minecraft")) {
                                return item;
                            }
                        }
                        // If there are items in the tag, pick the first one
                        if (!inputItems.isEmpty()) {
                            return inputItems.get(0);
                        }
                        return null;
                    }));
        }
        List<LockEntry<Item>> itemOutputs = new ArrayList<>();
        for (MachineRecipe.ItemOutput output : recipe.value().itemOutputs) {
            itemOutputs.add(new LockEntry<>(
                    item -> output.variant().isOf(item),
                    output.amount(),
                    output.variant()::getItem));
        }
        List<LockEntry<Fluid>> fluidInputs = new ArrayList<>();
        for (MachineRecipe.FluidInput input : recipe.value().fluidInputs) {
            fluidInputs.add(new LockEntry<>(
                    fluid -> input.fluid().test(new FluidStack(fluid, 1)),
                    input.amount(),
                    () -> {
                        // Find the first match in the player inventory
                        for (int i = 0; i < inventory.getContainerSize(); i++) {
                            var playerStack = FluidUtil.getFluidContained(inventory.getItem(i)).orElse(FluidStack.EMPTY);
                            if (!playerStack.isEmpty() && input.fluid().test(new FluidStack(playerStack.getFluid(), 1))) {
                                return playerStack.getFluid();
                            }
                        }
                        List<Fluid> inputFluids = input.getInputFluids();
                        // Find the first match that is an item from MI or vanilla
                        for (Fluid fluid : inputFluids) {
                            ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
                            if (id.getNamespace().equals(MI.ID) || id.getNamespace().equals("minecraft")) {
                                return fluid;
                            }
                        }
                        // If there are fluids in the tag, pick the first one
                        if (!inputFluids.isEmpty()) {
                            return inputFluids.get(0);
                        }
                        return null;
                    }));
        }
        List<LockEntry<Fluid>> fluidOutputs = new ArrayList<>();
        for (MachineRecipe.FluidOutput output : recipe.value().fluidOutputs) {
            fluidOutputs.add(new LockEntry<>(
                    fluid -> output.fluid() == fluid,
                    output.amount(),
                    output::fluid));
        }

        lockGroup(this.inventory.getItemInputs(), itemInputs, overwrite, stack -> evictItems(stack, inventory.player));
        lockGroup(this.inventory.getItemOutputs(), itemOutputs, overwrite, stack -> evictItems(stack, inventory.player));
        lockGroup(this.inventory.getFluidInputs(), fluidInputs, overwrite, stack -> {});
        lockGroup(this.inventory.getFluidOutputs(), fluidOutputs, overwrite, stack -> {});

        // LOCK ITEMS
        lockAll(this.inventory.getItemInputs());
        lockAll(this.inventory.getItemOutputs());
        // LOCK FLUIDS
        lockAll(this.inventory.getFluidInputs());
        lockAll(this.inventory.getFluidOutputs());
    }

    private static void lockAll(List<? extends AbstractConfigurableStack<?, ?>> stacks) {
        for (var stack : stacks) {
            if (stack.isEmpty() && stack.getLockedInstance() == null) {
                stack.togglePlayerLock();
            }
        }
    }
}
