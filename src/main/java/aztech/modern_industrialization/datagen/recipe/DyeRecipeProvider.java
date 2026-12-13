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
import aztech.modern_industrialization.MITags;
import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import aztech.modern_industrialization.materials.MIMaterials;
import aztech.modern_industrialization.materials.part.MIParts;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.Tags;

public class DyeRecipeProvider extends BaseRecipeProvider {
    protected DyeRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    @Override
    public void buildRecipes() {
        for (DyeColor color : DyeColor.values()) {
            String pathPrefix = "dyes/" + color.getName() + "/";
            var dyeTag = tag(color.getTag());
            // 16 item pipes with dye in the center
            var itemPipesDirect = ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, getPipeItem(color, "item"), 16)
                    .pattern("CCC")
                    .pattern("GdG")
                    .pattern("CCC")
                    .define('C', partIngredient(MIMaterials.BRONZE, MIParts.CURVED_PLATE))
                    .define('G', partIngredient(MIMaterials.STEEL, MIParts.GEAR))
                    .define('d', dyeTag)
                    .group(MI.id("dye_item_pipes").toString())
                    .unlockedBy("has_pipe", has(MITags.ITEM_PIPES));
            itemPipesDirect.save(output, id(pathPrefix + "craft/item_pipe_direct"));
            exportToAssembler(itemPipesDirect).save(output, pathPrefix + "assembler/item_pipe_direct");
            // 8 item pipes
            var eightItemPipes = ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, getPipeItem(color, "item"), 8)
                    .pattern("ppp")
                    .pattern("pdp")
                    .pattern("ppp")
                    .define('d', dyeTag)
                    .define('p', tag(MITags.ITEM_PIPES))
                    .group(MI.id("dye_item_pipes").toString())
                    .unlockedBy("has_pipe", has(MITags.ITEM_PIPES));
            eightItemPipes.save(output, id(pathPrefix + "craft/item_pipe_8"));
            exportToMachine(eightItemPipes, MIMachineRecipeTypes.MIXER, 2, 100, 1).save(output, pathPrefix + "mixer/item_pipe_8");
            // 1 item pipe
            ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, getPipeItem(color, "item"), 1)
                    .pattern("pd")
                    .define('d', dyeTag)
                    .define('p', tag(MITags.ITEM_PIPES))
                    .group(MI.id("dye_item_pipes").toString())
                    .unlockedBy("has_pipe", has(MITags.ITEM_PIPES))
                    .save(output, id(pathPrefix + "craft/item_pipe_1"));
            // 16 fluid pipes with stained glass
            var fluidPipesStainedGlass = ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, getPipeItem(color, "fluid"), 16)
                    .pattern("CCC")
                    .pattern("rPr")
                    .pattern("CCC")
                    .define('C', partIngredient(MIMaterials.BRONZE, MIParts.CURVED_PLATE))
                    .define('r', partIngredient(MIMaterials.COPPER, MIParts.ROTOR))
                    .define('P', item(color.getName() + "_stained_glass_pane"))
                    .group(MI.id("dye_fluid_pipes").toString())
                    .unlockedBy("has_pipe", has(MITags.FLUID_PIPES));
            fluidPipesStainedGlass.save(output, id(pathPrefix + "craft/fluid_pipe_stained_glass"));
            exportToAssembler(fluidPipesStainedGlass).save(output, pathPrefix + "assembler/fluid_pipe_stained_glass");
            // 8 fluid pipes
            var eightFluidPipes = ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, getPipeItem(color, "fluid"), 8)
                    .pattern("ppp")
                    .pattern("pdp")
                    .pattern("ppp")
                    .define('d', dyeTag)
                    .define('p', tag(MITags.FLUID_PIPES))
                    .group(MI.id("dye_fluid_pipes").toString())
                    .unlockedBy("has_pipe", has(MITags.FLUID_PIPES));
            eightFluidPipes.save(output, id(pathPrefix + "craft/fluid_pipe_8"));
            exportToMachine(eightFluidPipes, MIMachineRecipeTypes.MIXER, 2, 100, 1).save(output, pathPrefix + "mixer/fluid_pipe_8");
            // 1 fluid pipe
            ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, getPipeItem(color, "fluid"), 1)
                    .pattern("pd")
                    .define('d', dyeTag)
                    .define('p', tag(MITags.FLUID_PIPES))
                    .group(MI.id("dye_fluid_pipes").toString())
                    .unlockedBy("has_pipe", has(MITags.FLUID_PIPES))
                    .save(output, id(pathPrefix + "craft/fluid_pipe_1"));
            // generate dyes with synthetic oil
            machine(MIMachineRecipeTypes.MIXER, 2, 200)
                    .fluidIn(MIFluids.SYNTHETIC_OIL, 100)
                    .itemIn(dyeTag, 1, 0)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_dye"), 1)
                    .save(output, pathPrefix + "mixer/synthetic_oil");
            // generate dyes with benzene
            machine(MIMachineRecipeTypes.MIXER, 2, 200)
                    .fluidIn(MIFluids.BENZENE, 25)
                    .itemIn(dyeTag, 1, 0)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_dye"), 1)
                    .save(output, pathPrefix + "mixer/benzene");

            // wool
            machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn(dyeTag, 1)
                    .itemIn(tag(ItemTags.WOOL), 8)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_wool"), 8)
                    .save(output, pathPrefix + "mixer/wool");

            // glass
            machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn(dyeTag, 1)
                    .itemIn(tag(Tags.Items.GLASS_BLOCKS), 8)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_stained_glass"), 8)
                    .save(output, pathPrefix + "mixer/glass");

            // glassPane
            machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn(dyeTag, 1)
                    .itemIn(tag(Tags.Items.GLASS_PANES), 8)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_stained_glass_pane"), 8)
                    .save(output, pathPrefix + "mixer/glass_pane");

            // shulker Box
            machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn(dyeTag, 1)
                    .itemIn(tag(Tags.Items.SHULKER_BOXES), 1)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_shulker_box"), 1)
                    .save(output, pathPrefix + "mixer/shulker_box");

            // bed
            machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn(dyeTag, 1)
                    .itemIn(tag(ItemTags.BEDS), 1)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_bed"), 1)
                    .save(output, pathPrefix + "mixer/bed");

            // candle
            machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn(dyeTag, 1)
                    .itemIn(tag(ItemTags.CANDLES), 1)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_candle"), 1)
                    .save(output, pathPrefix + "mixer/candle");

            // carpet
            machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn(dyeTag, 1)
                    .itemIn(tag(ItemTags.WOOL_CARPETS), 8)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_carpet"), 8)
                    .save(output, pathPrefix + "mixer/carpet");

            // terracotta
            machine(MIMachineRecipeTypes.MIXER, 2, 100)
                    .itemIn(dyeTag, 1)
                    .itemIn(tag(ItemTags.TERRACOTTA), 8)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_terracotta"), 8)
                    .save(output, pathPrefix + "mixer/terracotta");

            // glass pane cutting
            machine(MIMachineRecipeTypes.CUTTING_MACHINE, 2, 100)
                    .fluidIn(MIFluids.LUBRICANT, 1)
                    .itemIn(item("minecraft:" + color.getName() + "_stained_glass"), 6)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_stained_glass_pane"), 16)
                    .save(output, pathPrefix + "cutting_machine/glass_pane");

            // carpet cutting
            machine(MIMachineRecipeTypes.CUTTING_MACHINE, 2, 100)
                    .fluidIn(MIFluids.LUBRICANT, 1)
                    .itemIn(item("minecraft:" + color.getName() + "_wool"), 1)
                    .itemOut(itemInstance("minecraft:" + color.getName() + "_carpet"), 4)
                    .save(output, pathPrefix + "cutting_machine/carpet");
        }
    }

    private Item getPipeItem(DyeColor color, String type) {
        return items.getOrThrow(ResourceKey.create(Registries.ITEM, MI.id(color.getName() + "_" + type + "_pipe"))).value();
    }

    public static class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new DyeRecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Dye Recipes";
        }
    }
}
