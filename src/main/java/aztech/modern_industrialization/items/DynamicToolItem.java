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

package aztech.modern_industrialization.items;

import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

public interface DynamicToolItem {
    record ToolAction(TagKey<Item> item, ItemAbility ability, @Nullable SoundEvent sound) {}

    List<ToolAction> DYNAMIC_TOOL_ACTIONS = List.of(
            new ToolAction(ItemTags.AXES, ItemAbilities.AXE_STRIP, SoundEvents.AXE_STRIP),
            new ToolAction(ItemTags.SHOVELS, ItemAbilities.SHOVEL_FLATTEN, SoundEvents.SHOVEL_FLATTEN),
            new ToolAction(ItemTags.HOES, ItemAbilities.HOE_TILL, SoundEvents.HOE_TILL),
            new ToolAction(Tags.Items.TOOLS_SHEAR, ItemAbilities.SHEARS_TRIM, null));

    @ApiStatus.NonExtendable
    default boolean dynamicCanPerformAction(ItemInstance stack, ItemAbility ability) {
        if (ItemAbilities.DEFAULT_AXE_ACTIONS.contains(ability)) {
            return stack.is(ItemTags.AXES);
        }
        if (ItemAbilities.DEFAULT_SHOVEL_ACTIONS.contains(ability)) {
            return stack.is(ItemTags.SHOVELS);
        }
        if (ItemAbilities.DEFAULT_HOE_ACTIONS.contains(ability)) {
            return stack.is(ItemTags.HOES);
        }
        if (ItemAbilities.DEFAULT_SHEARS_ACTIONS.contains(ability)) {
            return stack.is(Tags.Items.TOOLS_SHEAR);
        }
        return false;
    }

    @ApiStatus.NonExtendable
    default boolean dynamicUseOn(UseOnContext context) {
        var stack = context.getItemInHand();
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = level.getBlockState(pos);
        var player = context.getPlayer();
        for (var action : DYNAMIC_TOOL_ACTIONS) {
            if (stack.is(action.item())) {
                var result = state.getToolModifiedState(context, action.ability(), false);
                if (result != null) {
                    if (action.sound() != null) {
                        level.playSound(player, pos, action.sound(), SoundSource.BLOCKS, 1, 1);
                    }
                    if (!level.isClientSide()) {
                        level.setBlock(pos, result, Block.UPDATE_ALL_IMMEDIATE);
                        this.consumeFuel(stack, player);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @ApiStatus.NonExtendable
    default boolean isSupportedBlock(ItemStack stack, BlockState state) {
        return stack.is(ItemTags.AXES) && state.is(BlockTags.MINEABLE_WITH_AXE)
                || stack.is(ItemTags.PICKAXES) && state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || stack.is(ItemTags.SHOVELS) && state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                || stack.is(ItemTags.HOES) && state.is(BlockTags.MINEABLE_WITH_HOE)
                || stack.is(ItemTags.SWORDS) && state.is(BlockTags.SWORD_EFFICIENT);
    }

    void consumeFuel(ItemStack stack, @Nullable LivingEntity entity);
}
