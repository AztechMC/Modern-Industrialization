package aztech.modern_industrialization.util;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public class MIIngredientHelper {
    public static ItemStack[] getItemStacks(@Nullable Level level, Ingredient ingredient, int count) {
        var context = level == null ?
                new ContextMap.Builder()
                        .withParameter(SlotDisplayContext.REGISTRIES, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
                        .create(SlotDisplayContext.CONTEXT) :
                SlotDisplayContext.fromLevel(level);
        var stacks = ingredient.display()
                .resolve(context, SlotDisplay.ItemStackContentsFactory.INSTANCE)
                .toArray(ItemStack[]::new);
        if (count > 1) {
            for (int i = 0; i < stacks.length; i++) {
                stacks[i] = stacks[i].copyWithCount(count);
            }
        }
        return stacks;
    }
}
