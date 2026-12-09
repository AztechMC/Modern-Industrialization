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

package aztech.modern_industrialization.inventory;

import aztech.modern_industrialization.thirdparty.fabrictransfer.api.storage.StoragePreconditions;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.storage.StorageView;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.storage.TransferVariant;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.storage.base.ResourceAmount;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.transaction.SnapshotJournal;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.transaction.TransactionContext;
import aztech.modern_industrialization.util.Simulation;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;

public abstract class AbstractConfigurableStack<T, K extends TransferVariant<T>> extends SnapshotJournal<ResourceAmount<K>>
        implements StorageView<K>, ConfigurableSlot {
    @Nullable
    private Reference2ReferenceMap<ChangeListener, Object> listeners;
    protected K key = getBlankVariant();
    protected long amount = 0;
    @Nullable
    protected T lockedInstance = null;
    protected boolean playerLocked = false;
    protected boolean machineLocked = false;
    protected boolean playerLockable = true;
    protected boolean playerInsert = false;
    protected boolean playerExtract = true;
    protected boolean pipesInsert = false;
    protected boolean pipesExtract = false;

    public AbstractConfigurableStack() {}

    public AbstractConfigurableStack(AbstractConfigurableStack<T, K> other) {
        this.key = other.key;
        this.amount = other.amount;
        this.lockedInstance = other.lockedInstance;
        this.playerLocked = other.playerLocked;
        this.machineLocked = other.machineLocked;
        this.playerLockable = other.playerLockable;
        this.playerInsert = other.playerInsert;
        this.playerExtract = other.playerExtract;
        this.pipesInsert = other.pipesInsert;
        this.pipesExtract = other.pipesExtract;
    }

    public AbstractConfigurableStack(CompoundTag tag, HolderLookup.Provider registries) {
        this.key = readVariantFromNbt(tag.getCompound("key"), registries);
        this.amount = tag.getLong("amount");
        if (tag.contains("locked")) {
            this.lockedInstance = getRegistry().get(ResourceLocation.parse(tag.getString("locked")));
        }
        this.machineLocked = tag.getBoolean("machineLocked");
        this.playerLocked = tag.getBoolean("playerLocked");
        this.playerLockable = tag.getBoolean("playerLockable");
        this.playerInsert = tag.getBoolean("playerInsert");
        this.playerExtract = tag.getBoolean("playerExtract");
        this.pipesInsert = tag.getBoolean("pipesInsert");
        this.pipesExtract = tag.getBoolean("pipesExtract");
    }

    protected void notifyListeners() {
        if (listeners != null) {
            ChangeListener.notify(listeners);
        }
    }

    public void addListener(ChangeListener listener, Object token) {
        if (listeners == null) {
            listeners = new Reference2ReferenceLinkedOpenHashMap<>();
        }
        listeners.put(listener, token);
    }

    public void removeListener(ChangeListener listener) {
        if (listeners != null) {
            listeners.remove(listener);
        }
    }

    protected abstract T getEmptyInstance();

    protected abstract K getBlankVariant();

    protected abstract Registry<T> getRegistry();

    protected abstract K readVariantFromNbt(CompoundTag compound, HolderLookup.Provider registries);

    protected abstract long getRemainingCapacityFor(K key);

    public abstract long getTotalCapacityFor(T instance);

    @Override
    public SlotConfig getConfig() {
        return new SlotConfig(playerLockable, playerInsert, playerExtract, pipesInsert, pipesExtract);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        AbstractConfigurableStack<?, ?> that = (AbstractConfigurableStack<?, ?>) o;
        return amount == that.amount && playerLocked == that.playerLocked && machineLocked == that.machineLocked
                && playerLockable == that.playerLockable && playerInsert == that.playerInsert && playerExtract == that.playerExtract
                && pipesInsert == that.pipesInsert && pipesExtract == that.pipesExtract && key.equals(that.key)
                && lockedInstance == that.lockedInstance;
    }

    @Override
    public int hashCode() {
        return Objects.hash(key, amount, lockedInstance, playerLocked, machineLocked, playerLockable, playerInsert, playerExtract, pipesInsert,
                pipesExtract);
    }

    public void setAmount(long amount) {
        this.amount = amount;
        if (amount == 0) {
            this.key = getBlankVariant();
        }
        notifyListeners();
    }

    public void empty() {
        this.setAmount(0);
    }

    public void increment(long amount) {
        setAmount(this.amount + amount);
    }

    public void decrement(long amount) {
        increment(-amount);
    }

    public void setKey(K key) {
        this.key = key;
        notifyListeners();
    }

    public boolean isResourceAllowedByLock(T instance) {
        return lockedInstance == null || lockedInstance == instance;
    }

    public boolean isResourceAllowedByLock(K key) {
        return isResourceAllowedByLock(key.getObject());
    }

    public boolean canPlayerInsert() {
        return playerInsert;
    }

    public boolean canPlayerExtract() {
        return playerExtract;
    }

    public boolean isPlayerLocked() {
        return playerLocked;
    }

    public boolean isMachineLocked() {
        return machineLocked;
    }

    public void enableMachineLock(T lockedInstance) {
        if (this.lockedInstance != null && lockedInstance != this.lockedInstance)
            throw new RuntimeException("Trying to override locked instance from %s to %s".formatted(this.lockedInstance, lockedInstance));
        machineLocked = true;
        this.lockedInstance = lockedInstance;
        notifyListeners();
    }

    public void disableMachineLock() {
        machineLocked = false;
        updatedLockedInstance();
    }

    @Nullable
    public T getLockedInstance() {
        return lockedInstance;
    }

    public boolean isLockedTo(T otherInstance) {
        return getLockedInstance() == otherInstance;
    }

    public void togglePlayerLock() {
        if (playerLockable) {
            playerLocked = !playerLocked;
            updatedLockedInstance();
        }
    }

    public void togglePlayerLock(T cursorInstance) {
        if (playerLockable) {
            if (playerLocked && lockedInstance == getEmptyInstance() && cursorInstance != getEmptyInstance()) {
                lockedInstance = cursorInstance;
            } else {
                playerLocked = !playerLocked;
            }
            updatedLockedInstance();
        }
    }

    public boolean isPlayerLockedExcept(Predicate<T> keep) {
        return playerLocked && !machineLocked && lockedInstance != null && lockedInstance != getEmptyInstance() && !keep.test(lockedInstance);
    }

    public void clearPlayerLock() {
        if (playerLockable && playerLocked) {
            playerLocked = false;
            updatedLockedInstance();
        }
    }

    private void updatedLockedInstance() {
        if (!machineLocked && !playerLocked) {
            lockedInstance = null;
        } else if (lockedInstance == null) {
            lockedInstance = key.getObject();
        }
        notifyListeners();
    }

    public boolean canPlayerLock() {
        return playerLockable;
    }

    /**
     * Lock range of stacks (without overriding existing locks).
     */
    public static <T, K extends TransferVariant<T>> long playerLockNoOverride(T instance, long requiredAmount,
            List<? extends AbstractConfigurableStack<T, K>> stacks) {
        for (int iter = 0; iter < 2; ++iter) {
            boolean allowEmptyStacks = iter == 1;

            for (AbstractConfigurableStack<T, K> stack : stacks) {
                if (stack.lockedInstance == null || stack.lockedInstance == stack.getEmptyInstance()) {
                    if (stack.key.isOf(instance) || (stack.isResourceBlank() && allowEmptyStacks)) {
                        var capacity = stack.getTotalCapacityFor(instance);
                        if (capacity <= 0) {
                            continue;
                        }
                        stack.lockedInstance = instance;
                        stack.playerLocked = true;
                        stack.notifyListeners();
                        requiredAmount -= capacity;
                        if (requiredAmount <= 0) {
                            return requiredAmount;
                        }
                    }
                }
            }
        }
        return requiredAmount;
    }

    /**
     * Try locking the slot to the given instance, return true if it succeeded
     */
    public boolean playerLock(T instance, Simulation simulation) {
        if (key.isBlank() || key.getObject() == instance) {
            if (simulation.isActing()) {
                lockedInstance = instance;
                playerLocked = true;
                notifyListeners();
            }
            return true;
        }
        return false;
    }

    public boolean canPipesExtract() {
        return pipesExtract;
    }

    public boolean canPipesInsert() {
        return pipesInsert;
    }

    @Override
    public long extract(K key, long maxAmount, TransactionContext transaction) {
        if (pipesExtract) {
            return extractDirect(key, maxAmount, transaction);
        } else {
            return 0;
        }
    }

    public long extractDirect(K key, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(key, maxAmount);
        if (key.equals(this.key)) {
            long extracted = Math.min(amount, maxAmount);
            updateSnapshots(transaction);
            decrement(extracted);
            return extracted;
        }
        return 0;
    }

    @Override
    public boolean isResourceBlank() {
        return key.isBlank();
    }

    public boolean isEmpty() {
        return isResourceBlank();
    }

    @Override
    public K getResource() {
        return key;
    }

    @Override
    public long getAmount() {
        return amount;
    }

    @Override
    public ResourceAmount<K> createSnapshot() {
        return new ResourceAmount<>(key, amount);
    }

    @Override
    public void revertToSnapshot(ResourceAmount<K> ra) {
        this.amount = ra.amount();
        this.key = ra.resource();
    }

    @Override
    protected void onRootCommit(ResourceAmount<K> originalState) {
        notifyListeners();
    }

    public CompoundTag toNbt(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("key", key.toNbt(registries));
        tag.putLong("amount", amount);
        if (lockedInstance != null) {
            tag.putString("locked", getRegistry().getKey(lockedInstance).toString());
        }
        // TODO: more efficient encoding?
        tag.putBoolean("machineLocked", machineLocked);
        tag.putBoolean("playerLocked", playerLocked);
        tag.putBoolean("playerLockable", playerLockable);
        tag.putBoolean("playerInsert", playerInsert);
        tag.putBoolean("playerExtract", playerExtract);
        tag.putBoolean("pipesInsert", pipesInsert);
        tag.putBoolean("pipesExtract", pipesExtract);
        return tag;
    }
}
