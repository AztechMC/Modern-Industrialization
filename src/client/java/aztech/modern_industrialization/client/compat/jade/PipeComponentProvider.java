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

package aztech.modern_industrialization.client.compat.jade;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIText;
import aztech.modern_industrialization.MITooltips;
import aztech.modern_industrialization.compat.jade.server.MIJadeCommonPlugin;
import aztech.modern_industrialization.pipes.MIPipes;
import aztech.modern_industrialization.pipes.impl.PipeBlockEntity;
import aztech.modern_industrialization.pipes.impl.PipeVoxelShape;
import aztech.modern_industrialization.pipes.item.ItemNetwork;
import aztech.modern_industrialization.util.FluidHelper;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.IDisplayHelper;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.view.ProgressView;

/**
 * Overrides the name of the pipes in Waila to prevent "block.modern_industrialization.pipe" being displayed.
 */
public class PipeComponentProvider implements IBlockComponentProvider {
    @Override
    public Identifier getUid() {
        return MI.id("pipe");
    }

    private @Nullable PipeVoxelShape getHitShape(BlockAccessor accessor) {
        PipeBlockEntity pipe = (PipeBlockEntity) accessor.getBlockEntity();
        Vec3 hitPos = accessor.getHitResult().getLocation();
        BlockPos blockPos = accessor.getPosition();
        for (PipeVoxelShape partShape : pipe.getPartShapes()) {
            Vec3 posInBlock = hitPos.subtract(blockPos.getX(), blockPos.getY(), blockPos.getZ());
            for (AABB box : partShape.shape.toAabbs()) {
                // move slightly towards box center
                Vec3 dir = box.getCenter().subtract(posInBlock).normalize().scale(1e-4);
                if (box.contains(posInBlock.add(dir))) {
                    return partShape;
                }
            }
        }
        return null;
    }

    @Override
    public @Nullable Element getIcon(BlockAccessor accessor, IPluginConfig config, @Nullable Element currentIcon) {
        PipeVoxelShape shape = getHitShape(accessor);
        if (shape != null && shape.type != null) {
            var item = MIPipes.INSTANCE.getPipeItem(shape.type);
            return JadeUI.item(new ItemStack(item));
        }
        return null;
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        PipeVoxelShape shape = getHitShape(accessor);
        if (shape != null && shape.type != null) {
            CompoundTag tag = accessor.getServerData().getCompoundOrEmpty(shape.type.getIdentifier().toString());
            if (tag.contains("fluid")) {
                FluidResource fluid = tag.read("fluid", FluidResource.OPTIONAL_CODEC).orElse(FluidResource.EMPTY);
                long stored = tag.getLongOr("amount", 0);
                long capacity = tag.getIntOr("capacity", 0);
                long transfer = tag.getLongOr("transfer", 0);
                long maxTransfer = tag.getLongOr("maxTransfer", 0);

                var fluidName = IDisplayHelper.get().stripColor(FluidHelper.getFluidName(fluid, true)).withStyle(ChatFormatting.WHITE);

                // Stored fluid
                var storedText = MIJadeClientPlugin.getUnicodeMillibuckets(stored, true);
                var capacityText = MIJadeClientPlugin.getUnicodeMillibuckets(capacity, true);

                Component text;
                if (fluid.isEmpty()) {
                    text = Component.translatable("jade.fluid", MIText.Empty.text(), Component.literal(capacityText).withStyle(ChatFormatting.GRAY));
                } else if (accessor.showDetails()) {
                    text = Component.translatable("jade.fluid.with_capacity",
                            Component.literal(storedText).withStyle(ChatFormatting.WHITE),
                            Component.literal(capacityText).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY);
                } else {
                    text = Component.translatable("jade.fluid", fluidName, Component.literal(storedText).withStyle(ChatFormatting.WHITE));
                }

                tooltip.add(JadeUI.progress(new ProgressView(
                        ProgressView.Part.of(
                                MIJadeClientPlugin.ratio(stored, capacity),
                                JadeUI.fluid(MIJadeCommonPlugin.fluidStack(fluid, stored))),
                        text,
                        JadeUI.progressStyle(),
                        BoxStyle.nestedBox())));

                // Transfer rate
                if (!fluid.isEmpty()) {
                    var transferText = MIJadeClientPlugin.getUnicodeMillibuckets(transfer, true);
                    var maxTransferText = MIJadeClientPlugin.getUnicodeMillibuckets(maxTransfer, true);

                    Component maxText;
                    if (accessor.showDetails()) {
                        maxText = MIJadeClientPlugin.textAndRatio(MIText.NetworkTransfer.text(), transferText, maxTransferText);
                    } else {
                        maxText = MIText.NetworkTransfer.text()
                                .append(" ")
                                .append(Component.literal(transferText));
                    }

                    tooltip.add(JadeUI.progress(new ProgressView(
                            ProgressView.Part.of(
                                    MIJadeClientPlugin.ratio(transfer, maxTransfer),
                                    JadeUI.fluid(MIJadeCommonPlugin.fluidStack(fluid, transfer))),
                            maxText.copy().withStyle(ChatFormatting.WHITE),
                            JadeUI.progressStyle(),
                            BoxStyle.nestedBox())));
                }
            }

            if (tag.contains("eu")) {
                long stored = tag.getLongOr("eu", 0);
                long capacity = tag.getLongOr("maxEu", 0);
                long transfer = tag.getLongOr("transfer", 0);
                long maxTransfer = tag.getLongOr("maxTransfer", 0);

                var energyProgressOverlay = JadeUI.horizontalTiledSprite(
                        RenderPipelines.GUI_TEXTURED,
                        JadeIds.JADE("energy_progress"),
                        16,
                        16);

                // Total EU
                // TODO: fix spacing between EU and the rest (another day)
                tooltip.add(JadeUI.progress(new ProgressView(
                        ProgressView.Part.of(MIJadeClientPlugin.ratio(stored, capacity), energyProgressOverlay),
                        Component.literal("")
                                .append(Component.literal(IDisplayHelper.get().humanReadableNumber(stored, " EU", false))
                                        .withStyle(ChatFormatting.WHITE))
                                .append(" / ")
                                .append(Component.literal(IDisplayHelper.get().humanReadableNumber(capacity, " EU", false)))
                                .withStyle(ChatFormatting.GRAY),
                        JadeUI.progressStyle(),
                        BoxStyle.nestedBox())));

                // Voltage tier
                tooltip.add(
                        List.of(
                                JadeUI.spacer(0, 0).flexGrow(1),
                                JadeUI.text(MIText.NetworkTier.text().withStyle(ChatFormatting.WHITE)),
                                JadeUI.spacer(10, 0),
                                JadeUI.text(MIPipes.ELECTRICITY_PIPE_TIER.get(MIPipes.INSTANCE.getPipeItem(shape.type).type).longEnglishName()
                                        .withStyle(MITooltips.NUMBER_TEXT)),
                                JadeUI.spacer(0, 0).flexGrow(1)));

                // EU/t
                tooltip.add(JadeUI.progress(new ProgressView(
                        ProgressView.Part.of(MIJadeClientPlugin.ratio(transfer, maxTransfer), energyProgressOverlay),
                        MIJadeClientPlugin.textAndRatio(
                                MIText.NetworkTransfer.text(),
                                IDisplayHelper.get().humanReadableNumber(transfer, "", false),
                                IDisplayHelper.get().humanReadableNumber(maxTransfer, " EU/t", false)),
                        JadeUI.progressStyle(),
                        BoxStyle.nestedBox())));
            }

            if (tag.contains("items")) {
                long items = tag.getLongOr("items", 0);
                int pulse = tag.getIntOr("pulse", 0);

                double delay = (ItemNetwork.TICK_RATE - pulse) / 20.0;
                double maxDelay = ItemNetwork.TICK_RATE / 20.0;

                // Delay
                tooltip.add(JadeUI.progress(new ProgressView(
                        ProgressView.Part.of(MIJadeClientPlugin.ratio(delay, maxDelay), 0xFFFFD14A),
                        MIJadeClientPlugin.textAndRatio(
                                MIText.NetworkDelay.text(),
                                IDisplayHelper.get().humanReadableNumber(delay + 0.3, "", false),
                                IDisplayHelper.get().humanReadableNumber(maxDelay, " s", false)),
                        JadeUI.progressStyle(),
                        BoxStyle.nestedBox()))
                        .tag(MI.id("pipe/items/delay")) // tag to give the progress bar its own interpolation
                );

                // Moved items
                tooltip.add(
                        List.of(
                                JadeUI.spacer(0, 0).flexGrow(1),
                                JadeUI.text(MIText.NetworkMovedItems.text().withStyle(ChatFormatting.WHITE)),
                                JadeUI.spacer(10, 0),
                                JadeUI.text(Component.literal("" + items).withStyle(MITooltips.NUMBER_TEXT)),
                                JadeUI.spacer(0, 0).flexGrow(1)));
            }
        }
    }
}
