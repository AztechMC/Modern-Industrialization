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

package aztech.modern_industrialization.datagen.recipe;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIFluids;
import aztech.modern_industrialization.MIItem;
import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import aztech.modern_industrialization.machines.recipe.MachineRecipeBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.WeatheringCopperItems;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;

/**
 * Datagen for recipes that produce vanilla materials using MI machines.
 */
public class VanillaCompatRecipeProvider extends BaseRecipeProvider {
    protected VanillaCompatRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    @Override
    public void buildRecipes() {
        List<WeatheringCopperItems> copperItems = List.of(
                new WeatheringCopperItems(
                        Items.COPPER_BLOCK, Items.EXPOSED_COPPER, Items.WEATHERED_COPPER, Items.OXIDIZED_COPPER,
                        Items.WAXED_COPPER_BLOCK, Items.WAXED_EXPOSED_COPPER, Items.WAXED_WEATHERED_COPPER, Items.WAXED_OXIDIZED_COPPER),
                new WeatheringCopperItems(
                        Items.CUT_COPPER, Items.EXPOSED_CUT_COPPER, Items.WEATHERED_CUT_COPPER, Items.OXIDIZED_CUT_COPPER,
                        Items.WAXED_CUT_COPPER, Items.WAXED_EXPOSED_CUT_COPPER, Items.WAXED_WEATHERED_CUT_COPPER, Items.WAXED_OXIDIZED_CUT_COPPER),
                new WeatheringCopperItems(
                        Items.CUT_COPPER_SLAB, Items.EXPOSED_CUT_COPPER_SLAB, Items.WEATHERED_CUT_COPPER_SLAB, Items.OXIDIZED_CUT_COPPER_SLAB,
                        Items.WAXED_CUT_COPPER_SLAB, Items.WAXED_EXPOSED_CUT_COPPER_SLAB, Items.WAXED_WEATHERED_CUT_COPPER_SLAB, Items.WAXED_OXIDIZED_CUT_COPPER_SLAB),
                new WeatheringCopperItems(
                        Items.CUT_COPPER_STAIRS, Items.EXPOSED_CUT_COPPER_STAIRS, Items.WEATHERED_CUT_COPPER_STAIRS, Items.OXIDIZED_CUT_COPPER_STAIRS,
                        Items.WAXED_CUT_COPPER_STAIRS, Items.WAXED_EXPOSED_CUT_COPPER_STAIRS, Items.WAXED_WEATHERED_CUT_COPPER_STAIRS, Items.WAXED_OXIDIZED_CUT_COPPER_STAIRS),
                new WeatheringCopperItems(
                        Items.COPPER_BULB, Items.EXPOSED_COPPER_BULB, Items.WEATHERED_COPPER_BULB, Items.OXIDIZED_COPPER_BULB,
                        Items.WAXED_COPPER_BULB, Items.WAXED_EXPOSED_COPPER_BULB, Items.WAXED_WEATHERED_COPPER_BULB, Items.WAXED_OXIDIZED_COPPER_BULB),
                new WeatheringCopperItems(
                        Items.COPPER_DOOR, Items.EXPOSED_COPPER_DOOR, Items.WEATHERED_COPPER_DOOR, Items.OXIDIZED_COPPER_DOOR,
                        Items.WAXED_COPPER_DOOR, Items.WAXED_EXPOSED_COPPER_DOOR, Items.WAXED_WEATHERED_COPPER_DOOR, Items.WAXED_OXIDIZED_COPPER_DOOR),
                new WeatheringCopperItems(
                        Items.COPPER_TRAPDOOR, Items.EXPOSED_COPPER_TRAPDOOR, Items.WEATHERED_COPPER_TRAPDOOR, Items.OXIDIZED_COPPER_TRAPDOOR,
                        Items.WAXED_COPPER_TRAPDOOR, Items.WAXED_EXPOSED_COPPER_TRAPDOOR, Items.WAXED_WEATHERED_COPPER_TRAPDOOR, Items.WAXED_OXIDIZED_COPPER_TRAPDOOR),
                new WeatheringCopperItems(
                        Items.CHISELED_COPPER, Items.EXPOSED_CHISELED_COPPER, Items.WEATHERED_CHISELED_COPPER, Items.OXIDIZED_CHISELED_COPPER,
                        Items.WAXED_CHISELED_COPPER, Items.WAXED_EXPOSED_CHISELED_COPPER, Items.WAXED_WEATHERED_CHISELED_COPPER, Items.WAXED_OXIDIZED_CHISELED_COPPER),
                new WeatheringCopperItems(
                        Items.COPPER_GRATE, Items.EXPOSED_COPPER_GRATE, Items.WEATHERED_COPPER_GRATE, Items.OXIDIZED_COPPER_GRATE,
                        Items.WAXED_COPPER_GRATE, Items.WAXED_EXPOSED_COPPER_GRATE, Items.WAXED_WEATHERED_COPPER_GRATE, Items.WAXED_OXIDIZED_COPPER_GRATE),
                new WeatheringCopperItems(
                        Items.COPPER_CHEST, Items.EXPOSED_COPPER_CHEST, Items.WEATHERED_COPPER_CHEST, Items.OXIDIZED_COPPER_CHEST,
                        Items.WAXED_COPPER_CHEST, Items.WAXED_EXPOSED_COPPER_CHEST, Items.WAXED_WEATHERED_COPPER_CHEST, Items.WAXED_OXIDIZED_COPPER_CHEST),
                new WeatheringCopperItems(
                        Items.LIGHTNING_ROD, Items.EXPOSED_LIGHTNING_ROD, Items.WEATHERED_LIGHTNING_ROD, Items.OXIDIZED_LIGHTNING_ROD,
                        Items.WAXED_LIGHTNING_ROD, Items.WAXED_EXPOSED_LIGHTNING_ROD, Items.WAXED_WEATHERED_LIGHTNING_ROD, Items.WAXED_OXIDIZED_LIGHTNING_ROD),
                new WeatheringCopperItems(
                        Items.COPPER_GOLEM_STATUE, Items.EXPOSED_COPPER_GOLEM_STATUE, Items.WEATHERED_COPPER_GOLEM_STATUE, Items.OXIDIZED_COPPER_GOLEM_STATUE,
                        Items.WAXED_COPPER_GOLEM_STATUE, Items.WAXED_EXPOSED_COPPER_GOLEM_STATUE, Items.WAXED_WEATHERED_COPPER_GOLEM_STATUE, Items.WAXED_OXIDIZED_COPPER_GOLEM_STATUE),
                Items.COPPER_CHAIN,
                Items.COPPER_BARS,
                Items.COPPER_LANTERN);

        for (var group : copperItems) {
            generateCopperOxidation(group);
            generateWax(group);
        }

        // misc recipes
        machine(MIMachineRecipeTypes.MACERATOR, 2, 100)
                .itemIn(Items.STONE, 1)
                .itemOut(Items.COBBLESTONE, 1)
                .save(output, "vanilla_recipes/macerator/stone_to_cobblestone");
        machine(MIMachineRecipeTypes.COMPRESSOR, 2, 100)
                .itemIn(Items.STRING, 4)
                .itemOut(Items.WHITE_WOOL, 1)
                .save(output, "vanilla_recipes/compressor/string_to_wool");
        generateGrasslike(Ingredient.of(Items.WHEAT_SEEDS), Items.GRASS_BLOCK);
        generateGrasslike(Ingredient.of(items.getOrThrow(Tags.Items.MUSHROOMS)), Items.MYCELIUM);
        generateGrasslike(Ingredient.of(Items.SPRUCE_SAPLING), Items.PODZOL);
    }

    private void generateCopperOxidation(Item unaffected, Item exposed, Item weathered, Item oxidized) {
        oxidize(unaffected, exposed);
        oxidize(exposed, weathered);
        oxidize(weathered, oxidized);
    }

    private void generateCopperOxidation(WeatheringCopperItems items) {
        generateCopperOxidation(items.unaffected(), items.exposed(), items.weathered(), items.oxidized());
        generateCopperOxidation(items.waxed(), items.waxedExposed(), items.waxedWeathered(), items.waxedOxidized());
    }

    private void oxidize(Item from, Item to) {
        machine(MIMachineRecipeTypes.CHEMICAL_REACTOR, 8, 100)
                .itemIn(from, 1)
                .fluidIn(MIFluids.OXYGEN, 100)
                .itemOut(to, 1)
                .save(output, "vanilla_recipes/oxidation/" + BuiltInRegistries.ITEM.getKey(from).getPath());
    }

    private void generateWax(Item from, Item to) {
        var recipe = ShapelessRecipeBuilder.shapeless(items, RecipeCategory.MISC, to)
                .requires(from)
                .requires(MIItem.WAX)
                .group(MI.id("waxing").toString())
                .unlockedBy("has_wax", has(MIItem.WAX));
        recipe.save(output, MI.id("vanilla_recipes/waxing/" + BuiltInRegistries.ITEM.getKey(from).getPath()).toString());

        MachineRecipeBuilder chemicalReactorRecipe = machine(MIMachineRecipeTypes.CHEMICAL_REACTOR, 8, 100)
                .itemIn(from, 1)
                .itemIn(MIItem.WAX, 1)
                .itemOut(to, 1);

        chemicalReactorRecipe.save(output, "vanilla_recipes/chemical_reactor/waxing/" + BuiltInRegistries.ITEM.getKey(from).getPath());
    }

    private void generateWax(WeatheringCopperItems items) {
        generateWax(items.unaffected(), items.waxed());
        generateWax(items.exposed(), items.waxedExposed());
        generateWax(items.weathered(), items.waxedWeathered());
        generateWax(items.oxidized(), items.waxedOxidized());
    }

    private void generateGrasslike(Ingredient from, Item to) {
        machine(MIMachineRecipeTypes.CHEMICAL_REACTOR, 2, 320)
                .fluidIn(Fluids.WATER, 1000)
                .itemIn(Items.DIRT, 1)
                .itemIn(from, 1, 0)
                .itemOut(to, 1)
                .save(output, "vanilla_recipes/chemical_reactor/grasslike/" + BuiltInRegistries.ITEM.getKey(to).getPath());
    }

    public static class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new VanillaCompatRecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Vanilla Compat Recipes";
        }
    }
}
