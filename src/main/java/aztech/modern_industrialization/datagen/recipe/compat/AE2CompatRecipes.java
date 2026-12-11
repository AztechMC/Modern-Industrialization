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

import aztech.modern_industrialization.MIFluids;
import aztech.modern_industrialization.compat.ae2.AECompatCondition;
import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import aztech.modern_industrialization.machines.recipe.MachineRecipeBuilder;
import aztech.modern_industrialization.materials.MIMaterials;
import aztech.modern_industrialization.materials.part.MIParts;
import aztech.modern_industrialization.recipe.json.ShapedRecipeJson;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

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
                .itemIn("ae2:charged_certus_quartz_crystal", 1)
                .itemIn(Items.REDSTONE, 1)
                .fluidIn(Fluids.WATER, 1000, 0)
                .itemOut("ae2:fluix_crystal", 2));

        for (var entry : Map.of(
                "calculation", "ae2:certus_quartz_crystal",
                "engineering", "#c:gems/diamond",
                "logic", "#c:ingots/gold").entrySet()) {
            var type = entry.getKey();
            var ingredient = entry.getValue();

            addCompatRecipe("printed_" + type + "_processor", machine(MIMachineRecipeTypes.PACKER, 8, 200)
                    .itemIn(ingredient, 1)
                    .itemIn("ae2:" + type + "_processor_press", 1, 0)
                    .itemOut("ae2:printed_" + type + "_processor", 1));
            addCompatRecipe(type + "_processor", machine(MIMachineRecipeTypes.ASSEMBLER, 8, 200)
                    .itemIn("ae2:printed_" + type + "_processor", 1)
                    .itemIn("ae2:printed_silicon", 1)
                    .fluidIn(MIFluids.MOLTEN_REDSTONE, 90)
                    .itemOut("ae2:" + type + "_processor", 1));
        }

        addCompatRecipe("printed_silicon", machine(MIMachineRecipeTypes.PACKER, 8, 200)
                .itemIn("#c:silicon", 1)
                .itemIn("ae2:silicon_press", 1, 0)
                .itemOut("ae2:printed_silicon", 1));

        addCompatRecipe("printed_silicon_from_ingot", machine(MIMachineRecipeTypes.PACKER, 8, 200)
                .itemIn(MIMaterials.SILICON.getPart(MIParts.INGOT), 1)
                .itemIn("ae2:silicon_press", 1, 0)
                .itemOut("ae2:printed_silicon", 1));

        // ME Wire stuff follows - only enable if AE2 is loaded AND if AE2 compat is enabled
        conditions = new ICondition[] { AECompatCondition.INSTANCE };

        for (DyeColor color : DyeColor.values()) {
            // 16 me wires with dye in the center
            var meWiresDirect = new ShapedRecipeJson(items, "modern_industrialization:" + color.getName() + "_me_wire", 16, "qCq", "GdG", "qCq")
                    .addInput('C', "modern_industrialization:bronze_curved_plate")
                    .addInput('G', "#ae2:glass_cable")
                    .addInput('d', "#c:dyes/" + color.getName())
                    .addInput('q', "ae2:quartz_fiber");
            addCompatRecipe("dyes/" + color.getName() + "/craft/me_wire_direct", meWiresDirect);
            addCompatRecipe("dyes/" + color.getName() + "/assembler/me_wire_direct", meWiresDirect.exportToAssembler());
            // 8 me wires
            var eightMeWires = new ShapedRecipeJson(items, "modern_industrialization:" + color.getName() + "_me_wire", 8, "ppp", "pdp",
                    "ppp").addInput('d', "#c:dyes/" + color.getName()).addInput('p', "#modern_industrialization:me_wires");
            addCompatRecipe("dyes/" + color.getName() + "/craft/me_wire_8", eightMeWires);
            addCompatRecipe("dyes/" + color.getName() + "/mixer/me_wire_8",
                    eightMeWires.exportToMachine(MIMachineRecipeTypes.MIXER, 2, 100, 1));
            // 1 me wire
            addCompatRecipe("dyes/" + color.getName() + "/craft/me_wire_1",
                    new ShapedRecipeJson(items, "modern_industrialization:" + color.getName() + "_me_wire", 1, "pd")
                            .addInput('d', "#c:dyes/" + color.getName()).addInput('p', "#modern_industrialization:me_wires"));

            // AE cables
            for (String name : new String[] { "glass", "covered", "smart", "covered_dense", "smart_dense" }) {
                addCompatRecipe("dyes/" + color.getName() + "/mixer/" + name + "_cables_8", machine(MIMachineRecipeTypes.MIXER, 2, 100)
                        .itemIn("#ae2:" + name + "_cable", 8)
                        .itemIn("#c:dyes/" + color.getName(), 1)
                        .itemOut("ae2:" + color.getName() + "_" + name + "_cable", 8));
            }
        }

        // decolor 8 me wires
        addCompatRecipe("dyes/decolor/craft/me_wire_8", new ShapedRecipeJson(items, "modern_industrialization:me_wire", 8, "ppp", "pbp",
                "ppp").addInput('b', "minecraft:water_bucket").addInput('p', "#modern_industrialization:me_wires"));
        // decolor 1 me wire
        addCompatRecipe("dyes/decolor/craft/me_wire_1", new ShapedRecipeJson(items, "modern_industrialization:me_wire", 1, "pb")
                .addInput('b', "minecraft:water_bucket").addInput('p', "#modern_industrialization:me_wires"));
        // decolor 1 me wire with mixer
        addCompatRecipe("dyes/decolor/mixer/me_wire", machine(MIMachineRecipeTypes.MIXER, 2, 100)
                .itemIn("#modern_industrialization:me_wires", 1)
                .fluidIn(Fluids.WATER, 125)
                .itemOut("modern_industrialization:me_wire", 1));
        // 16 me wires direct
        var meWiresDirect = new ShapedRecipeJson(items, "modern_industrialization:me_wire", 16, "qCq", "G G", "qCq")
                .addInput('C', "modern_industrialization:bronze_curved_plate")
                .addInput('G', "#ae2:glass_cable")
                .addInput('q', "ae2:quartz_fiber");
        addCompatRecipe("craft/me_wire_direct", meWiresDirect);
        addCompatRecipe("assembler/me_wire_direct", meWiresDirect.exportToAssembler());

        // decolor AE cables
        for (String name : new String[] { "glass", "covered", "smart", "covered_dense", "smart_dense" }) {
            addCompatRecipe("dyes/decolor/mixer/" + name + "_cables_8", machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn("#ae2:" + name + "_cable", 8)
                    .fluidIn(Fluids.WATER, 125)
                    .itemOut("ae2:fluix_" + name + "_cable", 8));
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
