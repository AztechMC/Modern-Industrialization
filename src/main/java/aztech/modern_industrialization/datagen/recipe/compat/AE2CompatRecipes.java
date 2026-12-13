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

package aztech.modern_industrialization.datagen.recipe.compat;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIFluids;
import aztech.modern_industrialization.MITags;
import aztech.modern_industrialization.compat.ae2.AECompatCondition;
import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import aztech.modern_industrialization.materials.MIMaterials;
import aztech.modern_industrialization.materials.part.MIParts;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;

public class AE2CompatRecipes extends CompatRecipesProvider {
    public AE2CompatRecipes(HolderLookup.Provider registries, RecipeOutput recipeOutput) {
        super(registries, recipeOutput, "ae2");
    }

    @Override
    protected void generate() {
        addMiRecipe(MIMachineRecipeTypes.ELECTROLYZER, "ae2:certus_quartz_crystal", "ae2:charged_certus_quartz_crystal", 1, 8, 60);

        addMiRecipe(MIMachineRecipeTypes.MACERATOR, "#c:gems/certus_quartz", "ae2:certus_quartz_dust", 1, 2, 100);
        addMiRecipe(MIMachineRecipeTypes.MACERATOR, "minecraft:ender_pearl", "ae2:ender_dust", 1, 2, 100);
        addMiRecipe(MIMachineRecipeTypes.MACERATOR, "ae2:fluix_crystal", "ae2:fluix_dust", 1, 2, 100);
        addMiRecipe(MIMachineRecipeTypes.MACERATOR, "ae2:sky_stone_block", "ae2:sky_dust", 1, 2, 100);

        addCompatRecipe("mixer/fluix", machine(MIMachineRecipeTypes.MIXER, 8, 100)
                .itemIn(Tags.Items.GEMS_QUARTZ, 1)
                .itemIn(itemInstance("ae2:charged_certus_quartz_crystal"), 1)
                .itemIn(Items.REDSTONE, 1)
                .fluidIn(Fluids.WATER, 1000, 0)
                .itemOut(itemInstance("ae2:fluix_crystal"), 2));

        for (var entry : Map.of(
                "calculation", item("ae2:certus_quartz_crystal"),
                "engineering", conventionTag("gems/diamond"),
                "logic", conventionTag("ingots/gold")).entrySet()) {
            var type = entry.getKey();
            var ingredient = entry.getValue();

            addCompatRecipe("printed_" + type + "_processor", machine(MIMachineRecipeTypes.PACKER, 8, 200)
                    .itemIn(ingredient, 1)
                    .itemIn(itemInstance("ae2:" + type + "_processor_press"), 1, 0)
                    .itemOut(itemInstance("ae2:printed_" + type + "_processor"), 1));
            addCompatRecipe(type + "_processor", machine(MIMachineRecipeTypes.ASSEMBLER, 8, 200)
                    .itemIn(itemInstance("ae2:printed_" + type + "_processor"), 1)
                    .itemIn(itemInstance("ae2:printed_silicon"), 1)
                    .fluidIn(MIFluids.MOLTEN_REDSTONE, 90)
                    .itemOut(itemInstance("ae2:" + type + "_processor"), 1));
        }

        addCompatRecipe("printed_silicon", machine(MIMachineRecipeTypes.PACKER, 8, 200)
                .itemIn(conventionTag("silicon"), 1)
                .itemIn(itemInstance("ae2:silicon_press"), 1, 0)
                .itemOut(itemInstance("ae2:printed_silicon"), 1));

        addCompatRecipe("printed_silicon_from_ingot", machine(MIMachineRecipeTypes.PACKER, 8, 200)
                .itemIn(partIngredient(MIMaterials.SILICON, MIParts.INGOT), 1)
                .itemIn(itemInstance("ae2:silicon_press"), 1, 0)
                .itemOut(itemInstance("ae2:printed_silicon"), 1));

        // ME Wire stuff follows - only enable if AE2 is loaded AND if AE2 compat is enabled
        conditions = new ICondition[] { AECompatCondition.INSTANCE };

        for (DyeColor color : DyeColor.values()) {
            // 16 me wires with dye in the center
            var meWiresDirect = ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, itemInstance("modern_industrialization:" + color.getName() + "_me_wire"), 16)
                    .pattern("qCq")
                    .pattern("GdG")
                    .pattern("qCq")
                    .define('C', partIngredient(MIMaterials.BRONZE, MIParts.CURVED_PLATE))
                    .define('G', tag("ae2:glass_cable"))
                    .define('d', conventionTag("dyes/" + color.getName()))
                    .define('q', itemInstance("ae2:quartz_fiber"))
                    .unlockedBy("has_bronze_curved_plate", hasPartTag(MIMaterials.BRONZE, MIParts.CURVED_PLATE))
                    .unlockedBy("has_glass_cable", hasTag("ae2:glass_cable"))
                    .unlockedBy("has_quartz_fiber", has(itemInstance("ae2:quartz_fiber")));
            addCompatRecipe("dyes/" + color.getName() + "/craft/me_wire_direct", meWiresDirect);
            addCompatRecipe("dyes/" + color.getName() + "/assembler/me_wire_direct", exportToAssembler(meWiresDirect));
            // 8 me wires
            var eightMeWires = ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, itemInstance("modern_industrialization:" + color.getName() + "_me_wire"), 8)
                    .pattern("ppp")
                    .pattern("pdp")
                    .pattern("ppp")
                    .define('d', conventionTag("dyes/" + color.getName()))
                    .define('p', MITags.ME_WIRES)
                    .group(MI.id("dye_me_wires").toString())
                    .unlockedBy("has_wire", has(MITags.ME_WIRES));
            addCompatRecipe("dyes/" + color.getName() + "/craft/me_wire_8", eightMeWires);
            addCompatRecipe("dyes/" + color.getName() + "/mixer/me_wire_8",
                    exportToMachine(eightMeWires, MIMachineRecipeTypes.MIXER, 2, 100, 1));
            // 1 me wire
            addCompatRecipe("dyes/" + color.getName() + "/craft/me_wire_1",
                    ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, itemInstance("modern_industrialization:" + color.getName() + "_me_wire"), 1)
                            .pattern("pd")
                            .define('d', conventionTag("dyes/" + color.getName()))
                            .define('p', MITags.ME_WIRES)
                            .group(MI.id("dye_me_wires").toString())
                            .unlockedBy("has_wire", has(MITags.ME_WIRES)));

            // AE cables
            for (String name : new String[] { "glass", "covered", "smart", "covered_dense", "smart_dense" }) {
                addCompatRecipe("dyes/" + color.getName() + "/mixer/" + name + "_cables_8", machine(MIMachineRecipeTypes.MIXER, 2, 100)
                        .itemIn(tag("ae2:" + name + "_cable"), 8)
                        .itemIn(conventionTag("dyes/" + color.getName()), 1)
                        .itemOut(itemInstance("ae2:" + color.getName() + "_" + name + "_cable"), 8));
            }
        }

        // decolor 8 me wires
        addCompatRecipe("dyes/decolor/craft/me_wire_8", ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, itemInstance("modern_industrialization:me_wire"), 8)
                .pattern("ppp")
                .pattern("pbp")
                .pattern("ppp")
                .define('b', Items.WATER_BUCKET)
                .define('p', MITags.ME_WIRES)
                .group(MI.id("dye_me_wires").toString())
                .unlockedBy("has_wire", has(MITags.ME_WIRES)));
        // decolor 1 me wire
        addCompatRecipe("dyes/decolor/craft/me_wire_1", ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, itemInstance("modern_industrialization:me_wire"), 1)
                .pattern("pb")
                .define('b', Items.WATER_BUCKET)
                .define('p', MITags.ME_WIRES)
                .group(MI.id("dye_me_wires").toString())
                .unlockedBy("has_wire", has(MITags.ME_WIRES)));
        // decolor 1 me wire with mixer
        addCompatRecipe("dyes/decolor/mixer/me_wire", machine(MIMachineRecipeTypes.MIXER, 2, 100)
                .itemIn(tag("modern_industrialization:me_wires"), 1)
                .fluidIn(Fluids.WATER, 125)
                .itemOut(itemInstance("modern_industrialization:me_wire"), 1));
        // 16 me wires direct
        var meWiresDirect = ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, itemInstance("modern_industrialization:me_wire"), 16)
                .pattern("qCq")
                .pattern("G G")
                .pattern("qCq")
                .define('C', partIngredient(MIMaterials.BRONZE, MIParts.CURVED_PLATE))
                .define('G', tag("ae2:glass_cable"))
                .define('q', itemInstance("ae2:quartz_fiber"))
                .unlockedBy("has_bronze_curved_plate", hasPartTag(MIMaterials.BRONZE, MIParts.CURVED_PLATE))
                .unlockedBy("has_glass_cable", hasTag("ae2:glass_cable"))
                .unlockedBy("has_quartz_fiber", has(itemInstance("ae2:quartz_fiber")));
        addCompatRecipe("craft/me_wire_direct", meWiresDirect);
        addCompatRecipe("assembler/me_wire_direct", exportToAssembler(meWiresDirect));

        // decolor AE cables
        for (String name : new String[] { "glass", "covered", "smart", "covered_dense", "smart_dense" }) {
            addCompatRecipe("dyes/decolor/mixer/" + name + "_cables_8", machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn(tag("ae2:" + name + "_cable"), 8)
                    .fluidIn(Fluids.WATER, 125)
                    .itemOut(itemInstance("ae2:fluix_" + name + "_cable"), 8));
        }
    }

    public static class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new AE2CompatRecipes(registries, output);
        }

        @Override
        public String getName() {
            return "AE2 Compat Recipes";
        }
    }
}
