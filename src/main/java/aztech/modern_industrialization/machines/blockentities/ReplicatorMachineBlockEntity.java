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

package aztech.modern_industrialization.machines.blockentities;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIFluids;
import aztech.modern_industrialization.inventory.*;
import aztech.modern_industrialization.machines.BEP;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.MachineComponent;
import aztech.modern_industrialization.machines.components.IsActiveComponent;
import aztech.modern_industrialization.machines.components.MachineInventoryComponent;
import aztech.modern_industrialization.machines.components.OrientationComponent;
import aztech.modern_industrialization.machines.components.RedstoneControlComponent;
import aztech.modern_industrialization.machines.gui.MachineGuiParameters;
import aztech.modern_industrialization.machines.guicomponents.AutoExtract;
import aztech.modern_industrialization.machines.guicomponents.ProgressBar;
import aztech.modern_industrialization.machines.guicomponents.SlotPanel;
import aztech.modern_industrialization.machines.models.MachineModelClientData;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import aztech.modern_industrialization.util.Tickable;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;

public class ReplicatorMachineBlockEntity extends MachineBlockEntity implements Tickable {
    private final IsActiveComponent isActiveComponent;
    private final MachineInventoryComponent inventoryComponent;
    private final RedstoneControlComponent redstoneControl;

    private int progressTick = 0;

    public static final TagKey<Item> BLACKLISTED = ItemTags.create(MI.id("replicator_blacklist"));
    public static final TagKey<Fluid> BLACKLISTED_FLUIDS = FluidTags.create(MI.id("replicator_blacklist"));

    public ReplicatorMachineBlockEntity(BEP bep) {
        super(bep, new MachineGuiParameters.Builder("replicator", true).build(), new OrientationComponent.Params(true, true, false));

        this.isActiveComponent = new IsActiveComponent();
        this.redstoneControl = new RedstoneControlComponent();
        ProgressBar.Params progressBarParams = new ProgressBar.Params(85, 34, "arrow");

        int capacity = FluidType.BUCKET_VOLUME * 256;

        List<ConfigurableFluidStack> fluidInput = Collections
                .singletonList(ConfigurableFluidStack.lockedInputSlot(capacity, MIFluids.UU_MATTER.asFluid()));
        List<ConfigurableItemStack> itemInputs = Collections.singletonList(ConfigurableItemStack.standardInputSlot());
        List<ConfigurableItemStack> itemOutputs = Collections.singletonList(ConfigurableItemStack.standardOutputSlot());

        SlotPositions fluidSlotPositions = new SlotPositions.Builder().addSlot(35, 35).build();
        SlotPositions itemSlotPositions = new SlotPositions.Builder().addSlot(60, 35).addSlot(115, 35).build();

        this.inventoryComponent = new MachineInventoryComponent(itemInputs, itemOutputs, fluidInput, Collections.emptyList(), itemSlotPositions,
                fluidSlotPositions);

        this.registerComponents(isActiveComponent, inventoryComponent, redstoneControl, new MachineComponent() {
            @Override
            public void writeNbt(ValueOutput output) {
                output.putInt("progressTick", progressTick);
            }

            @Override
            public void readNbt(ValueInput input, boolean isUpgradingMachine) {
                progressTick = input.getIntOr("progressTick", 0);
            }
        });

        registerGuiComponent(new ProgressBar(progressBarParams, () -> (float) progressTick / 20));
        registerGuiComponent(new AutoExtract(orientation, false));
        registerGuiComponent(new SlotPanel(this).withRedstoneControl(redstoneControl));
    }

    @Override
    public MIInventory getInventory() {
        return inventoryComponent.inventory;
    }

    @Override
    public MachineModelClientData getMachineModelData() {
        MachineModelClientData data = new MachineModelClientData();
        data.isActive = isActiveComponent.isActive;
        orientation.writeModelData(data);
        return data;
    }

    private static boolean canReplicate(ItemStack stack) {
        if (stack.is(BLACKLISTED)) {
            return false;
        }

        // Containers are only allowed if they are empty.
        var itemAccess = ItemAccess.forStack(stack);
        var itemHandler = itemAccess.getCapability(Capabilities.Item.ITEM);
        if (itemHandler != null) {
            if (!ResourceHandlerUtil.isEmpty(itemHandler)) {
                return false;
            }
        }

        // Disallow anything that contains disallowed fluids
        var fluidItem = itemAccess.getCapability(Capabilities.Fluid.ITEM);
        if (fluidItem != null) {
            for (int tank = 0; tank < fluidItem.size(); ++tank) {
                if (fluidItem.getResource(tank).is(BLACKLISTED_FLUIDS)) {
                    return false;
                }
            }
        }

        return true;
    }

    public boolean replicationStep(boolean simulate) {
        ItemResource itemVariant = inventoryComponent.getItemInputs().get(0).getResource();

        if (!itemVariant.isEmpty()) {
            if (!canReplicate(itemVariant.toStack())) {
                return false;
            }

            try (Transaction tx = Transaction.openRoot()) {
                MIItemStorage itemStorage = new MIItemStorage(inventoryComponent.getItemOutputs());
                MIFluidStorage fluidStorage = new MIFluidStorage(inventoryComponent.getFluidInputs());

                long inserted = itemStorage.insertAllSlot(itemVariant, 1, tx);
                long uuMatterExtraced = fluidStorage.extractAllSlot(MIFluids.UU_MATTER.resource(), FluidType.BUCKET_VOLUME / 10, tx);

                if (inserted == 1 && uuMatterExtraced == FluidType.BUCKET_VOLUME / 10) {
                    if (!simulate) {
                        tx.commit();
                    }
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public void tick() {
        if (!level.isClientSide()) {
            if (!redstoneControl.doAllowNormalOperation(this)) {
                isActiveComponent.updateActive(false, this);
            } else {
                if (replicationStep(true)) {
                    progressTick++;
                    isActiveComponent.updateActive(true, this);
                    if (progressTick == 20) {
                        replicationStep(false);
                        progressTick = 0;
                    }
                } else {
                    isActiveComponent.updateActive(false, this);
                    progressTick = 0;
                }
            }

            if (orientation.extractItems) {
                inventoryComponent.inventory.autoExtractItems(level, worldPosition, orientation.outputDirection);
            }

            setChanged();
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(Player player, InteractionHand hand, Direction face) {
        var result = super.useItemOn(player, hand, face);
        if (!result.consumesAction()) {
            result = redstoneControl.onUse(this, player, hand);
        }
        return result;
    }
}
