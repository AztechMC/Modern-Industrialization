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

package aztech.modern_industrialization.blocks.storage.barrel;

import aztech.modern_industrialization.MICommonProxy;
import aztech.modern_industrialization.blocks.storage.AbstractStorageBlock;
import aztech.modern_industrialization.blocks.storage.StorageBehaviour;
import aztech.modern_industrialization.transfer.MITransferUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import aztech.modern_industrialization.util.MobSpawning;
import aztech.modern_industrialization.util.TransferHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public class BarrelBlock extends AbstractStorageBlock<ItemResource> implements EntityBlock {
    public BarrelBlock(Properties properties, EntityBlock factory, StorageBehaviour<ItemResource> behaviour) {
        super(properties.mapColor(MapColor.METAL).destroyTime(4.0f).isValidSpawn(MobSpawning.NO_SPAWN)
                .isRedstoneConductor(Blocks::never), factory, behaviour);
    }

    private static boolean transferWithItem(ItemStack stack, BarrelBlockEntity barrelBlockEntity, Direction direction, boolean fromItemToBarrel) {
        if (stack.getItem() instanceof BarrelItem barrelItem && stack.getCount() == 1) {
            var itemItemHandler = Capabilities.Item.ITEM.getCapability(stack, null);
            var blockItemHandler = Capabilities.Item.BLOCK.getCapability(
                    barrelBlockEntity.getLevel(), barrelBlockEntity.getBlockPos(), barrelBlockEntity.getBlockState(),
                    barrelBlockEntity, direction);
            var source = fromItemToBarrel ? itemItemHandler : blockItemHandler;
            var target = fromItemToBarrel ? blockItemHandler : itemItemHandler;
            if (source != null && target != null) {
                try (var transaction = Transaction.open(null)) {
                    return MITransferUtil.move(source, target::insert, item -> true, Integer.MAX_VALUE, transaction) > 0;
                }
            }
        }
        return false;
    }

    private static boolean useBlock(BlockHitResult hitResult, InteractionHand hand, Player player, Level world) {
        if (world.getBlockEntity(hitResult.getBlockPos()) instanceof BarrelBlockEntity barrel
                && hitResult.getDirection().getAxis().isHorizontal()) {

            if (barrel.behaviour.isCreative()) {
                var currentInHand = player.getItemInHand(hand);
                if (!currentInHand.isEmpty() && barrel.getResource(0).isEmpty()) {
                    barrel.setResource(ItemResource.of(currentInHand));
                    return true;
                }
            }

            if (!player.isShiftKeyDown()) {
                var handItem = player.getItemInHand(hand);
                if (!handItem.isEmpty()) {
                    if (transferWithItem(handItem, barrel, hitResult.getDirection(), true)) {
                        return true;
                    }
                    try (var tx = Transaction.openRoot()) {
                        long inserted = barrel.insert(0, ItemResource.of(handItem), handItem.getCount(), tx, true);
                        if (inserted > 0) {
                            tx.commit();
                            handItem.shrink((int) inserted);
                            return true;
                        }
                    }
                }
            } else {
                ItemResource currentInHand = ItemResource.of(player.getMainHandItem());
                if (!currentInHand.isEmpty()) {
                    try (var tx = Transaction.openRoot()) {
                        long inserted = 0;
                        for (int i = 0; i < Inventory.INVENTORY_SIZE; ++i) {
                            ItemStack stack = player.getInventory().getItem(i);
                            if (!currentInHand.matches(stack)) {
                                continue;
                            }

                            long thisIter = barrel.insert(0, currentInHand, stack.getCount(), tx, true);
                            inserted += thisIter;
                            stack.shrink((int) thisIter);
                        }
                        if (inserted > 0) {
                            tx.commit();
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean attackBlock(BlockPos pos, Direction direction, InteractionHand hand, Player player, Level world) {
        if (world.getBlockEntity(pos) instanceof BarrelBlockEntity barrel && direction.getAxis().isHorizontal()) {
            if (!barrel.isEmpty()) {
                ItemStack stack = player.getItemInHand(hand);

                if (transferWithItem(stack, barrel, direction, false)) {
                    return true;
                }

                try (Transaction transaction = Transaction.openRoot()) {
                    var extractedResource = barrel.getResource(0);

                    long extracted = barrel.extract(extractedResource,
                            player.isShiftKeyDown() ? 1 : extractedResource.toStack().getMaxStackSize(),
                            transaction);
                    transaction.commit();

                    player.getInventory().placeItemBackInInventory(extractedResource.toStack((int) extracted));
                }
                return true;
            }
        }
        return false;
    }

    public static void setupBarrelEvents() {
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickBlock.class, event -> {
            if (event.getUseBlock().isFalse()) {
                return;
            }

            if (useBlock(event.getHitVec(), event.getHand(), event.getEntity(), event.getLevel())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.LeftClickBlock.class, event -> {
            if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
                return;
            }

            if (attackBlock(event.getPos(), event.getFace(), event.getHand(), event.getEntity(), event.getLevel())) {
                // NeoForge injects in such a way that the attack will be delayed in creative already,
                // but we want to delay the attack in survival too to prevent the player from ending up with 5 stacks after 0.25s.
                MICommonProxy.INSTANCE.delayNextBlockAttack(event.getEntity());
                event.setCanceled(true);
            }
        });
    }

    public static BarrelStorage withStackCapacity(long stackCapacity) {
        return new BarrelStorage(stackCapacity);
    }

    public static class BarrelStorage extends StorageBehaviour<ItemResource> {
        public final long stackCapacity;

        public BarrelStorage(long stackCapacity) {
            this.stackCapacity = stackCapacity;
        }

        @Override
        public boolean isLockable() {
            return true;
        }

        @Override
        public long getCapacityForResource(ItemResource resource) {
            if (resource.isEmpty()) {
                return stackCapacity * 64;
            } else {
                return stackCapacity * resource.getMaxStackSize();
            }
        }

        @Override
        public boolean canInsert(ItemResource resource) {
            return resource.toStack().canFitInsideContainerItems();
        }
    }
}
