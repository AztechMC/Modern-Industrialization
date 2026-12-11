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
import net.neoforged.neoforge.transfer.fluid.FluidResource;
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

    class BaseHandler<T extends Resource> extends ItemAccessResourceHandler<T> {
        protected final ContainerItem<T> containerItem;

        public BaseHandler(ItemAccess access, ContainerItem<T> containerItem) {
            super(access, 1);
            this.containerItem = containerItem;
        }

        @Override
        protected T getResourceFrom(ItemResource accessResource, int index) {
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
        public int insert(int index, T resource, int amount, TransactionContext transaction) {
            if (resource.isEmpty() || amount <= 0 || index != 0) {
                return 0;
            }
            return super.insert(index, resource, amount, transaction);
        }

        @Override
        public int extract(int index, T resource, int amount, TransactionContext transaction) {
            if (index != 0 || amount <= 0 || !containerItem.getBehaviour().canExtract(resource)) {
                return 0;
            }
            if (containerItem.getBehaviour().isCreative()) {
                var currentResource = getResourceFrom(itemAccess.getResource(), index);
                return currentResource.equals(resource) ? amount : 0;
            }
            return super.extract(index, resource, amount, transaction);
        }

        @Override
        protected ItemResource update(ItemResource accessResource, int index, T newResource, int newAmount) {
            var copy = accessResource.toStack();
            containerItem.setResourceNoClean(copy, newResource);
            containerItem.setAmountNoClean(copy, newAmount);
            containerItem.clean(copy);
            return ItemResource.of(copy);
        }

        @Override
        protected int getCapacity(int index, T resource) {
            return Ints.saturatedCast(containerItem.getBehaviour().getCapacityForResource(resource));
        }

        @Override
        public boolean isValid(int index, T resource) {
            return containerItem.getBehaviour().canInsert(resource);
        }
    }

    class ItemHandler extends BaseHandler<ItemResource> {
        public ItemHandler(ItemAccess access, ContainerItem<ItemResource> containerItem) {
            super(access, containerItem);
            if (access.getAmount() != 1) {
                throw new UnsupportedOperationException("Cannot have item handler for container item stack that is not exactly 1 item");
            }
        }
    }

    class FluidHandler extends BaseHandler<FluidResource> {
        public FluidHandler(ItemAccess access, ContainerItem<FluidResource> containerItem) {
            super(access, containerItem);
        }
    }
}
