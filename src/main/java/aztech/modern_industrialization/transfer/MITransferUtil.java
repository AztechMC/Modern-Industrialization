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

package aztech.modern_industrialization.transfer;

import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.CrashReport;
import net.minecraft.ReportedException;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.resource.ResourceStack;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

public class MITransferUtil {
    /**
     * @see ResourceHandlerUtil#move
     */
    public static <T extends Resource> int move(
            @Nullable ResourceHandler<T> from,
            @Nullable InsertionHandler<T> to,
            Predicate<T> filter,
            int amount,
            @Nullable TransactionContext transaction) {
        Objects.requireNonNull(filter, "Filter may not be null");
        TransferPreconditions.checkNonNegative(amount);
        if (from == null || to == null || amount == 0) return 0;

        try (Transaction subTransaction = Transaction.open(transaction)) {
            int totalMoved = 0;
            int size = from.size();

            for (int index = 0; index < size; ++index) {
                T fromResource = from.getResource(index);
                if (fromResource.isEmpty() || !filter.test(fromResource)) continue;

                // check how much can be extracted
                int maxExtracted;
                try (Transaction simulatedExtract = Transaction.open(subTransaction)) {
                    maxExtracted = from.extract(index, fromResource, amount - totalMoved, simulatedExtract);
                }

                if (maxExtracted == 0) continue;

                try (Transaction transferTransaction = Transaction.open(subTransaction)) {
                    // check how much can be inserted
                    int inserted = to.insert(fromResource, maxExtracted, transferTransaction);

                    // extract it, or rollback if we cannot actually extract the amount we inserted
                    // this can happen even for a well-behaving handler if it only supports extracting the exact
                    // amount we previously simulated, but the destination only accepted less.
                    if (inserted != from.extract(index, fromResource, inserted, transferTransaction))
                        continue;

                    totalMoved += inserted;
                    transferTransaction.commit();

                    //if we have the amount we are targeting exit the for-loop
                    if (totalMoved >= amount) break;
                }

            }

            subTransaction.commit();
            return totalMoved;
        } catch (Exception e) {
            CrashReport report = CrashReport.forThrowable(e, "Moving resources between resource handlers");
            //noinspection DataFlowIssue
            report.addCategory("Move details")
                    .setDetail("Input", from::toString)
                    .setDetail("Output", to::toString)
                    .setDetail("Filter", filter::toString)
                    .setDetail("Amount", amount)
                    .setDetail("Transaction", transaction);
            throw new ReportedException(report);
        }
    }

    public static ResourceStack<ItemResource> extractMatchingItems(Player player, Predicate<ItemResource> filter, int maxAmount, boolean containers, @Nullable TransactionContext transaction) {
        var ret = extractMatchingItems(PlayerInventoryWrapper.of(player), filter, maxAmount, transaction);

        // Try to extract from item containing items
        if (containers) {
            if (!ret.isEmpty()) {
                final var finalRet = ret;
                filter = other -> other.equals(finalRet.resource());
            }
            var inventory = player.getInventory();
            int srcSlots = inventory.getContainerSize();
            for (int slot = 0; slot < srcSlots && maxAmount > ret.amount(); ++slot) {
                var stack = inventory.getItem(slot);
                if (stack.getCount() != 1) {
                    continue;
                }
                var handler = ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Item.ITEM);
                if (handler != null) {
                    var extracted = extractMatchingItems(handler, filter, maxAmount - ret.amount(), transaction);
                    if (ret.isEmpty()) {
                        ret = extracted;
                    } else {
                        ret = new ResourceStack<>(ret.resource(), ret.amount() + extracted.amount());
                    }
                }
            }
        }

        return ret;
    }

    public static ResourceStack<ItemResource> extractMatchingItems(ResourceHandler<ItemResource> src, Predicate<ItemResource> filter, int maxAmount, @Nullable TransactionContext transaction) {
        try (var inner = Transaction.open(transaction)) {
            int srcSlots = src.size();

            // Find first stack
            ResourceStack<ItemResource> ret = new ResourceStack<>(ItemResource.EMPTY, 0);
            int slot;
            for (slot = 0; slot < srcSlots; slot++) {
                var resource = src.getResource(slot);
                if (!resource.isEmpty() && filter.test(resource)) {
                    int extractedAmount = src.extract(slot, resource, maxAmount, inner);
                    if (extractedAmount > 0) {
                        ret = new ResourceStack<>(resource, extractedAmount);
                        break;
                    }
                }
            }
            if (ret.isEmpty()) {
                return ret;
            }

            // Try to extract more
            for (; slot < srcSlots && maxAmount > ret.amount(); slot++) {
                var resource = src.getResource(slot);
                if (resource.equals(ret.resource())) {
                    int extractedAmount = src.extract(slot, resource, maxAmount, inner);
                    if (extractedAmount > 0) {
                        ret = new ResourceStack<>(resource, ret.amount() + extractedAmount);
                    }
                }
            }

            inner.commit();
            return ret;
        }
    }
}
