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

package aztech.modern_industrialization.machines.recipe;

import aztech.modern_industrialization.MI;
import net.minecraft.advancements.Criterion;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

public class MachineRecipeBuilder extends MIRecipeJson<MachineRecipeBuilder> implements RecipeBuilder {
    public MachineRecipeBuilder(HolderGetter<Fluid> fluids, HolderGetter<Item> items, MachineRecipeType machineRecipeType, int eu, int duration) {
        super(fluids, items, machineRecipeType, eu, duration);
    }

    public MachineRecipeBuilder(MIRecipeJson<?> otherWithSameData) {
        super(otherWithSameData);
    }

    @Override
    public MachineRecipeBuilder unlockedBy(String name, Criterion<?> criterion) {
        return this;
    }

    @Override
    public MachineRecipeBuilder group(@Nullable String group) {
        return this;
    }

    @Override
    public ResourceKey<Recipe<?>> defaultId() {
        for (var output : recipe.itemOutputs) {
            var id = output.template().item().getKey().identifier();
            return ResourceKey.create(Registries.RECIPE, MI.id(id.getNamespace() + "/" + id.getPath()));
        }
        for (var output : recipe.fluidOutputs) {
            var fluid = output.fluid();
            var id = BuiltInRegistries.FLUID.getKey(fluid);
            return ResourceKey.create(Registries.RECIPE, MI.id(id.getNamespace() + "/" + id.getPath()));
        }
        throw new IllegalStateException("Recipe has no outputs");
    }

    @Override
    public void save(RecipeOutput recipeOutput, ResourceKey<Recipe<?>> key) {
        recipeOutput.accept(key, recipe, null);
    }

    @Override
    public void save(RecipeOutput recipeOutput, String id) {
        RecipeBuilder.super.save(recipeOutput, id.contains(":") ? id : (MI.ID + ":" + id));
    }
}
