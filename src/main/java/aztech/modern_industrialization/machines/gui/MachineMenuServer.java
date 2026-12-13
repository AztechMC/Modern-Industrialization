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

package aztech.modern_industrialization.machines.gui;

import aztech.modern_industrialization.MICommonProxy;
import aztech.modern_industrialization.compat.rei.machines.ReiMachineRecipes;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.inventory.MoveRecipeHandler;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.network.machines.MachineComponentSyncPacket;
import com.google.common.primitives.Ints;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class MachineMenuServer extends MachineMenuCommon implements MoveRecipeHandler {
    public final MachineBlockEntity blockEntity;
    protected final List<Object> trackedData;

    public MachineMenuServer(int syncId, Inventory playerInventory, MachineBlockEntity blockEntity, MachineGuiParameters guiParams) {
        super(syncId, playerInventory, blockEntity.getInventory(), guiParams, blockEntity.guiComponents);
        this.blockEntity = blockEntity;
        trackedData = new ArrayList<>();
        for (GuiComponentServer component : blockEntity.guiComponents) {
            trackedData.add(component.extractData());
        }
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        blockEntity.guiComponents.forEachIndexed((i, component) -> {
            var newData = component.extractData();
            if (!Objects.equals(trackedData.get(i), newData)) {
                var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), blockEntity.getLevel().registryAccess(), ConnectionType.OTHER);
                ((GuiComponentServer.Type<?, Object>) component.getType()).dataCodec().encode(buf, newData);
                byte[] bytes = new byte[buf.writerIndex()];
                buf.readBytes(bytes);
                new MachineComponentSyncPacket(containerId, i, bytes).sendToClient((ServerPlayer) playerInventory.player);
                trackedData.set(i, newData);
                buf.release();
            }
        });
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(blockEntity, player);
    }

    @Override
    public void readClientComponentSyncData(int componentIndex, RegistryFriendlyByteBuf buf) {
        throw new UnsupportedOperationException("Data can only be read on the client side!");
    }

    @Override
    public void moveRecipe(Identifier recipeId, int fillAction, int amount) {
        var category = ReiMachineRecipes.categories.get(guiParams.blockId);
        if (category == null) {
            return;
        }
        var world = playerInventory.player.level();
        var recipeHolder = MICommonProxy.INSTANCE.getRecipeMap(world).byType(category.recipeType).stream()
                .filter(r -> r.id().identifier().equals(recipeId)).findFirst().orElse(null);
        if (recipeHolder == null) {
            return;
        }
        var recipe = recipeHolder.value();

        var playerInventory = PlayerInventoryWrapper.of(this.playerInventory);
        var machineItemInventory = this.getMachineInventory().itemStorage;
        var machineFluidInventory = this.getMachineInventory().fluidStorage;

        // Handle item inputs
        itemLoop:
        for (var itemInput : recipe.itemInputs) {
            int remainingAmount = Ints.saturatedCast((long) itemInput.amount() * amount);
            // Check contents of the machine first
            for (int slot = 0; slot < machineItemInventory.size(); slot++) {
                if (remainingAmount <= 0) {
                    continue itemLoop;
                }
                var configurableStack = inventory.getItemStacks().get(slot);
                if (!configurableStack.canPlayerInsert()) {
                    continue;
                }
                var resource = machineItemInventory.getResource(slot);
                if (itemInput.matches(resource.toStack())) {
                    remainingAmount -= machineItemInventory.getAmountAsInt(slot);
                }
            }
            // Try to insert from player inventory
            for (int slot = 0; slot < playerInventory.size(); slot++) {
                if (remainingAmount <= 0) {
                    continue itemLoop;
                }
                var resource = playerInventory.getResource(slot);
                if (itemInput.matches(resource.toStack())) {
                    int amountToExtract;
                    try (var simulate = Transaction.open(null)) {
                        amountToExtract = playerInventory.extract(slot, resource, remainingAmount, simulate);
                    }
                    if (amountToExtract == 0) {
                        continue;
                    }
                    try (var transaction = Transaction.openRoot()) {
                        int insertedAmount = Ints.saturatedCast(machineItemInventory.insert(resource, amountToExtract, transaction, ConfigurableItemStack::canPlayerInsert, false));
                        if (insertedAmount > 0) {
                            playerInventory.extract(slot, resource, insertedAmount, transaction);
                            transaction.commit();
                            remainingAmount -= insertedAmount;
                        }
                    }
                }
            }
        }

        // Handle fluid inputs
        fluidLoop:
        for (var fluidInput : recipe.fluidInputs) {
            int remainingAmount = fluidInput.amount() * amount;
            // Check contents of the machine first
            for (int tank = 0; tank < machineFluidInventory.size(); tank++) {
                if (remainingAmount <= 0) {
                    continue fluidLoop;
                }
                var configurableStack = inventory.getFluidStacks().get(tank);
                if (!configurableStack.canPlayerInsert()) {
                    continue;
                }
                var resource = machineFluidInventory.getResource(tank);
                int fluidAmount = machineFluidInventory.getAmountAsInt(tank);
                if (fluidInput.fluid().test(resource.toStack(fluidAmount))) {
                    remainingAmount -= fluidAmount;
                }
            }
            // Try to insert from fluid containers in player inventory
            for (int slot = 0; slot < playerInventory.size(); slot++) {
                if (remainingAmount <= 0) {
                    continue fluidLoop;
                }
                var originalResourceAccess = ItemAccess.forHandlerIndex(playerInventory, slot);
                if (originalResourceAccess.getCapability(Capabilities.Fluid.ITEM) != null) {
                    if (playerInventory.getAmountAsInt(slot) > 1) {
                        continue;
                    }
                    var resourceAccess = ItemAccess.forStack(playerInventory.getResource(slot).toStack());
                    var fluidContainer = resourceAccess.getCapability(Capabilities.Fluid.ITEM);
                    for (int index = 0; index < fluidContainer.size(); index++) {
                        var resource = fluidContainer.getResource(index);
                        var resourceStack = resource.toStack(fluidContainer.getAmountAsInt(index));
                        if (fluidInput.fluid().test(resourceStack)) {
                            int extractedAmount;
                            try (var simulated = Transaction.open(null)) {
                                extractedAmount = fluidContainer.extract(resource, fluidContainer.getAmountAsInt(index), simulated);
                            }
                            if (extractedAmount == 0) {
                                continue;
                            }
                            try (var transaction = Transaction.openRoot()) {
                                int insertedAmount = Ints.saturatedCast(machineFluidInventory.insert(resource, extractedAmount, transaction, ConfigurableFluidStack::canPlayerInsert, false));
                                if (insertedAmount > 0) {
                                    fluidContainer.extract(resource, remainingAmount, transaction);
                                    originalResourceAccess.exchange(resourceAccess.getResource(), resourceAccess.getAmount(), transaction);
                                    transaction.commit();
                                    remainingAmount -= insertedAmount;
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
