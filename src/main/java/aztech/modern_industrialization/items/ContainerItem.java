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

import aztech.modern_industrialization.blocks.storage.ResourceStorage;
import aztech.modern_industrialization.blocks.storage.StorageBehaviour;
import com.google.common.primitives.Ints;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ItemAccessResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Interface use for Tanks, Barrels, SteamMiningDrill and other items that can contain a resource.
 */
public interface ContainerItem<T extends Resource> {
    default T getResource(ItemStack stack) {
        return stack.getOrDefault(getComponentType(), getDefaultComponent()).resource();
    }

    default void setResourceNoClean(ItemStack stack, T resource) {
        stack.update(getComponentType(), getDefaultComponent(), resource, ResourceStorage::withResource);
        onChange(stack);
    }

    default void setResource(ItemStack stack, T resource) {
        setResourceNoClean(stack, resource);
        clean(stack);
    }

    default boolean isUnlocked(ItemStack stack) {
        if (getBehaviour().isLockable()) {
            return !stack.getOrDefault(getComponentType(), getDefaultComponent()).locked();
        } else {
            return true;
        }
    }

    default void setLockedNoClean(ItemStack stack, boolean locked) {
        if (getBehaviour().isLockable()) {
            stack.update(getComponentType(), getDefaultComponent(), locked, ResourceStorage::withLocked);
        }
    }

    default void setLocked(ItemStack stack, boolean locked) {
        setLockedNoClean(stack, locked);
        clean(stack);
    }

    default long getAmount(ItemStack stack) {
        var component = stack.getOrDefault(getComponentType(), getDefaultComponent());
        if (component.resource().isEmpty()) {
            return 0;
        }
        if (getBehaviour().isCreative()) {
            return Long.MAX_VALUE;
        } else {
            return component.amount();
        }
    }

    default void setAmountNoClean(ItemStack stack, long amount) {
        if (!getBehaviour().isCreative()) {
            stack.update(getComponentType(), getDefaultComponent(), amount, ResourceStorage::withAmount);
            onChange(stack);
        }
    }

    default void setAmount(ItemStack stack, long amount) {
        setAmountNoClean(stack, amount);
        clean(stack);
    }

    default void clean(ItemStack stack) {
        var component = stack.get(getComponentType());
        if (component != null && !component.locked() && (component.resource().isEmpty() || component.amount() == 0)) {
            stack.remove(getComponentType());
        }
    }

    default boolean isEmpty(ItemStack stack) {
        return stack.getOrDefault(getComponentType(), getDefaultComponent()).amount() == 0;
    }

    default void onChange(ItemStack stack) {}

    StorageBehaviour<T> getBehaviour();

    DataComponentType<ResourceStorage<T>> getComponentType();

    ResourceStorage<T> getDefaultComponent();

    // TODO 26.1 remove once fluid handler below is done, if we dont need this anymore
//    class BaseHandler<T extends Resource> {
//        protected final ItemStack stack;
//        protected final ContainerItem<T> containerItem;
//
//        public BaseHandler(ItemStack stack, ContainerItem<T> containerItem) {
//            this.stack = stack;
//            this.containerItem = containerItem;
//        }
//
//        public boolean isResourceBlank() {
//            return getResource().isEmpty();
//        }
//
//        public T getResource() {
//            return containerItem.getResource(stack);
//        }
//
//        public long getAmount() {
//            if (isResourceBlank()) {
//                return 0;
//            }
//            if (!containerItem.getBehaviour().isCreative()) {
//                return containerItem.getAmount(stack);
//            } else {
//                return Long.MAX_VALUE;
//            }
//        }
//
//        protected void update(T newResource, long newAmount) {
//            containerItem.setResourceNoClean(stack, newResource);
//            containerItem.setAmountNoClean(stack, newAmount);
//
//            containerItem.clean(stack);
//        }
//    }

    class ItemHandler extends ItemAccessResourceHandler<ItemResource> {
        protected final ContainerItem<ItemResource> containerItem;

        public ItemHandler(ItemAccess itemAccess, ContainerItem<ItemResource> containerItem) {
            super(itemAccess, 1);
            this.containerItem = containerItem;
            if (itemAccess.getAmount() != 1) {
                throw new UnsupportedOperationException("Cannot have item handler for container item stack that is not exactly 1 item");
            }
        }

        @Override
        protected ItemResource getResourceFrom(ItemResource accessResource, int index) {
            return containerItem.getResource(accessResource.toStack());
        }

        @Override
        protected int getAmountFrom(ItemResource accessResource, int index) {
            var stack = accessResource.toStack();
            if (containerItem.getResource(stack).isEmpty()) {
                return 0;
            }
            if (containerItem.getBehaviour().isCreative()) {
                return Integer.MAX_VALUE;
            }
            return Ints.saturatedCast(containerItem.getAmount(stack));
        }

        @Override
        protected ItemResource update(ItemResource accessResource, int index, ItemResource newResource, int newAmount) {
            var copy = accessResource.toStack();
            containerItem.setResourceNoClean(copy, newResource);
            containerItem.setAmountNoClean(copy, newAmount);
            containerItem.clean(copy);
            return ItemResource.of(copy);
        }

        @Override
        protected int getCapacity(int index, ItemResource resource) {
            return Ints.saturatedCast(containerItem.getBehaviour().getCapacityForResource(resource));
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return containerItem.getBehaviour().canInsert(resource);
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            return insert(index, resource, amount, transaction, false, false);
        }

        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction, boolean ignoreFilter, boolean ignoreLock) {
            if (resource.isEmpty() || amount <= 0 || index != 0) {
                return 0;
            }
            if (containerItem.getBehaviour().isCreative()) {
                return 0;
            }
            var currentStack = itemAccess.getResource().toStack();
            var currentResource = containerItem.getResource(currentStack);
            if (containerItem.getBehaviour().canInsert(resource) || ignoreFilter) {
                if ((currentResource.isEmpty() && (ignoreLock || containerItem.isUnlocked(currentStack)))
                        || currentResource.equals(resource)) {
                    return super.insert(index, resource, amount, transaction);
                }
            }
            return 0;
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            if (index != 0 || amount <= 0 || !containerItem.getBehaviour().canExtract(resource)) {
                return 0;
            }
            if (containerItem.getBehaviour().isCreative()) {
                var currentResource = getResourceFrom(itemAccess.getResource(), index);
                return currentResource.equals(resource) ? amount : 0;
            }
            return super.extract(index, resource, amount, transaction);
        }
    }

    // TODO 26.1
//    class FluidHandler extends BaseHandler<FluidVariant> implements IFluidHandlerItem {
//        public FluidHandler(ItemStack stack, ContainerItem<FluidVariant> containerItem) {
//            super(stack, containerItem);
//        }
//
//        @Override
//        public ItemStack getContainer() {
//            return stack;
//        }
//
//        @Override
//        public int getTanks() {
//            return 1;
//        }
//
//        @Override
//        public FluidStack getFluidInTank(int slot) {
//            return getResource().toStack(Ints.saturatedCast(getAmount()));
//        }
//
//        @Override
//        public int fill(FluidStack resource, FluidAction action) {
//            return fill(resource, action, false, false);
//        }
//
//        public int fill(FluidStack stack, FluidAction action, boolean ignoreFilter, boolean ignoreLock) {
//            if (stack.isEmpty()) {
//                return 0;
//            }
//
//            if (containerItem.getBehaviour().isCreative()) {
//                return 0;
//            }
//
//            var resource = FluidVariant.of(stack);
//            if (containerItem.getBehaviour().canInsert(resource) || ignoreFilter) {
//
//                if ((isResourceBlank() && (ignoreLock || containerItem.isUnlocked(this.stack)))
//                        || getResource().equals(resource)) {
//                    long amount = getAmount();
//                    int inserted = (int) Math.min(stack.getAmount(), containerItem.getBehaviour().getCapacityForResource(resource) - amount);
//                    if (inserted > 0 && action.execute()) {
//                        update(resource, amount + inserted);
//                    }
//                    return inserted;
//                }
//            }
//            return 0;
//        }
//
//        @Override
//        public FluidStack drain(FluidStack resource, FluidAction action) {
//            if (resource.isEmpty() || isResourceBlank() || !getResource().matches(resource)) {
//                return FluidStack.EMPTY;
//            }
//            return drain(resource.getAmount(), action);
//        }
//
//        @Override
//        public FluidStack drain(int maxAmount, FluidAction action) {
//            if (maxAmount <= 0 || isResourceBlank()) {
//                return FluidStack.EMPTY;
//            }
//
//            var resource = getResource();
//            if (containerItem.getBehaviour().canExtract(resource)) {
//                if (containerItem.getBehaviour().isCreative()) {
//                    return resource.toStack(maxAmount);
//                } else {
//                    long amount = getAmount();
//                    int extracted = (int) Math.min(maxAmount, amount);
//
//                    if (extracted > 0 && action.execute()) {
//                        update(resource, amount - extracted);
//                    }
//                    return resource.toStack(extracted);
//                }
//            }
//            return FluidStack.EMPTY;
//        }
//
//        @Override
//        public int getTankCapacity(int slot) {
//            return Ints.saturatedCast(containerItem.getBehaviour().getCapacityForResource(FluidVariant.blank()));
//        }
//
//        @Override
//        public boolean isFluidValid(int slot, FluidStack stack) {
//            return containerItem.getBehaviour().canInsert(FluidVariant.of(stack));
//        }
//    }
}
