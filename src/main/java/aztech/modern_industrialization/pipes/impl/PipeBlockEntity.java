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

package aztech.modern_industrialization.pipes.impl;

import static net.minecraft.core.Direction.NORTH;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIItem;
import aztech.modern_industrialization.MITags;
import aztech.modern_industrialization.MIText;
import aztech.modern_industrialization.MITooltips;
import aztech.modern_industrialization.blocks.FastBlockEntity;
import aztech.modern_industrialization.blocks.WrenchableBlockEntity;
import aztech.modern_industrialization.items.ConfigCardItem;
import aztech.modern_industrialization.pipes.MIPipes;
import aztech.modern_industrialization.pipes.api.*;
import aztech.modern_industrialization.pipes.gui.PipeScreenHandlerHelper;
import aztech.modern_industrialization.util.NbtHelper;
import aztech.modern_industrialization.util.TransferHelper;
import aztech.modern_industrialization.util.WorldHelper;
import com.mojang.logging.LogUtils;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Tuple;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The BlockEntity for a pipe.
 */
public class PipeBlockEntity extends FastBlockEntity implements PipeScreenHandlerHelper, WrenchableBlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_PIPES = 3;
    private static final VoxelShape[][][] SHAPE_CACHE;
    private static final VoxelShape[] ME_WIRE_CONNECTOR_SHAPES;
    static final VoxelShape DEFAULT_SHAPE;
    /**
     * The current collision shape, i.e. the union of the shapes of the pipe parts.
     */
    VoxelShape currentCollisionShape = Shapes.empty();
    /**
     * The loaded nodes, server-side only.
     */
    private final SortedSet<PipeNetworkNode> pipes = new TreeSet<>(Comparator.comparing(PipeNetworkNode::getType));
    /**
     * The rendered connections, both client-side for rendering and server-side for
     * bounds check.
     */
    SortedMap<PipeNetworkType, @Nullable PipeEndpointType[]> connections = new TreeMap<>();
    /**
     * Extra rendering data
     */
    SortedMap<PipeNetworkType, CompoundTag> customData = new TreeMap<>();
    /**
     * Current camouflage, both client-side and server-side.
     */
    @Nullable
    BlockState camouflage = null;

    // Because we can't access the PipeNetworksComponent in fromTag because the
    // world is null, we defer the node loading.
    private final List<Tuple<PipeNetworkType, PipeNetworkNode>> unloadedPipes = new ArrayList<>();
    /**
     * Set to true in PipeBlock to tell apart unloads and removals.
     */
    boolean stateReplaced = false;

    public void loadPipes() {
        if (level.isClientSide() || unloadedPipes.isEmpty())
            return;

        for (Tuple<PipeNetworkType, PipeNetworkNode> unloaded : unloadedPipes) {
            PipeNetworks.get((ServerLevel) level).getManager(unloaded.getA()).nodeLoaded(unloaded.getB(), worldPosition);
            pipes.add(unloaded.getB());
        }
        unloadedPipes.clear();

        // Defer connection update to after the pipes are loaded, because updating the connections might trigger a neighbor update,
        // which would cause a nested loadPipes() call, leading to a concurrent modification exception.
        updateConnections();
    }

    public PipeBlockEntity(BlockPos pos, BlockState state) {
        super(MIPipes.BLOCK_ENTITY_TYPE_PIPE.get(), pos, state);
    }

    void updateConnections() {
        loadPipes();
        for (PipeNetworkNode pipe : pipes) {
            pipe.updateConnections(level, worldPosition);
        }
        onConnectionsChanged();
    }

    public SortedSet<PipeNetworkNode> getNodes() {
        loadPipes();
        return Collections.unmodifiableSortedSet(pipes);
    }

    /**
     * Check if it's possible to add a pipe.
     *
     * @param type The type to add.
     * @return True if the pipe can be added, false otherwise.
     */
    boolean canAddPipe(PipeNetworkType type) {
        loadPipes();
        if (level.isClientSide()) {
            return connections.size() < MAX_PIPES && !connections.containsKey(type);
        } else {
            if (pipes.size() == MAX_PIPES)
                return false;
            for (PipeNetworkNode pipe : pipes) {
                if (pipe.getType() == type)
                    return false;
            }
            return true;
        }
    }

    /**
     * Add a pipe type. Will not do anything if the pipe couldn't be added.
     *
     * @param type The type to add.
     */
    public void addPipe(PipeNetworkType type, PipeNetworkData data) {
        if (!canAddPipe(type))
            return;

        PipeNetworkNode node = type.getNodeCtor().get();
        PipeNetworkManager manager = PipeNetworks.get((ServerLevel) level).getManager(type);
        manager.addNode(node, worldPosition, data);
        for (Direction direction : Direction.values()) {
            manager.addLink(worldPosition, direction, false);
        }
        pipes.add(node);
        node.buildInitialConnections(level, worldPosition);
        updateConnections();
    }

    /**
     * Remove a pipe type.
     *
     * @param type The type to remove.
     */
    public void removePipeAndDropContainedItems(PipeNetworkType type) {
        loadPipes();
        PipeNetworkNode removedPipe = null;
        for (PipeNetworkNode pipe : pipes) {
            if (pipe.getType() == type) {
                removedPipe = pipe;
                break;
            }
        }
        if (removedPipe == null) {
            throw new IllegalArgumentException("Can't remove type " + type.getIdentifier() + " from BlockEntity at pos " + worldPosition);
        }
        pipes.remove(removedPipe);
        removedPipe.getManager().removeNode(worldPosition);
        onConnectionsChanged();

        // Drop items
        List<ItemStack> droppedStacks = new ArrayList<>();
        removedPipe.appendDroppedStacks(droppedStacks);
        for (ItemStack droppedStack : droppedStacks) {
            level.addFreshEntity(new ItemEntity(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), droppedStack));
        }
    }

    /**
     * Remove a pipe connection.
     */
    public void removeConnection(PipeNetworkType type, Direction direction) {
        for (PipeNetworkNode pipe : pipes) {
            if (pipe.getType() == type) {
                pipe.removeConnection(level, worldPosition, direction);
                pipe.getManager().removeLink(worldPosition, direction);
                onConnectionsChanged();
                return;
            }
        }
    }

    /**
     * Add a pipe connection.
     */
    public void addConnection(Player player, PipeNetworkType type, Direction direction) {
        for (PipeNetworkNode pipe : pipes) {
            if (pipe.getType() == type) {
                pipe.addConnection(this, player, level, worldPosition, direction);
                pipe.getManager().addLink(worldPosition, direction, true);
                pipe.updateConnections(level, worldPosition);

                onConnectionsChanged();
                return;
            }
        }
    }

    public boolean hasCamouflage() {
        return camouflage != null;
    }

    public ItemStack getCamouflageStack() {
        Objects.requireNonNull(camouflage, "Can't get camouflage stack when there is no camouflage");

        return new ItemStack(camouflage.getBlock());
    }

    /**
     * Set the camouflage directly. The camouflage block should be consumed from the player before calling this.
     */
    private void setCamouflage(@Nullable BlockState newCamouflage) {
        if (level.isClientSide()) {
            throw new IllegalStateException("Cannot call setCamouflage on the client");
        }

        if (camouflage == newCamouflage) {
            return;
        }
        newCamouflage = PipeBlock.guaranteeNotWaterlogged(newCamouflage);

        if (camouflage != null) {
            // Give stack back
            if (newCamouflage == null || newCamouflage.getBlock() != camouflage.getBlock()) {
                var pos = worldPosition;
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), getCamouflageStack());
            }

            // Play a cool sound
            if (newCamouflage == null) {
                var group = camouflage.getSoundType(level, worldPosition, null);
                var sound = group.getBreakSound();
                level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, (group.getVolume() + 1.0F) / 4.0F, group.getPitch() * 0.8F);
            }

            // Remove camouflage
            camouflage = null;
            setChanged();
            sync();
            rebuildCollisionShape();
        }

        camouflage = newCamouflage;

        if (newCamouflage != null) {
            // Play a cool sound
            var group = newCamouflage.getSoundType(level, worldPosition, null);
            var sound = group.getPlaceSound();
            level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, (group.getVolume() + 1.0F) / 4.0F, group.getPitch() * 0.8F);

            setChanged();
            sync();
            rebuildCollisionShape();
        }

        var originalState = getBlockState();
        var newState = originalState.setValue(PipeBlock.CAMOUFLAGED, hasCamouflage());
        if (hasCamouflage()) {
            newState = newState.setValue(PipeBlock.WATERLOGGED, false); // sorry not sorry
            newState = newState.setValue(PipeBlock.TRANSPARENT, camouflage.is(MITags.TRANSPARENT_PIPE_CAMOUFLAGE));
        } else {
            newState = newState.setValue(PipeBlock.TRANSPARENT, false);
        }
        if (newState != originalState) {
            level.setBlockAndUpdate(worldPosition, newState);
        }
    }

    public boolean tryRemoveCamouflage(Player player, InteractionHand hand) {
        var handStack = player.getItemInHand(hand);

        if (camouflage == null || !handStack.is(MITags.WRENCHES)) {
            return false;
        }

        if (!player.level().isClientSide()) {
            setCamouflage(null);
        }

        return true;
    }

    public boolean tryApplyCamouflage(Player player, InteractionHand hand) {
        var handStack = player.getItemInHand(hand);

        if (!MIItem.CONFIG_CARD.is(handStack)) {
            return false;
        }

        if (player.isShiftKeyDown()) {
            if (camouflage != null) {
                // Copy current camouflage to config card
                return ConfigCardItem.setCamouflage(player, hand, camouflage);
            } else {
                return false;
            }
        }

        var newCamouflage = ConfigCardItem.readCamouflage(handStack);
        if (newCamouflage.isAir()) {
            return false;
        }

        if (newCamouflage == camouflage) {
            return true;
        }

        // Item capabilities shouldn't be messed with (and in some cases cannot - leading to inconsistent behavior) on the client side
        if (player.level().isClientSide()) {
            return true;
        }

        boolean itemChanged = camouflage == null || newCamouflage.getBlock() != camouflage.getBlock();

        if (!player.getAbilities().instabuild && itemChanged) {
            var itemToUse = newCamouflage.getBlock().asItem();
            var extracted = TransferHelper.extractMatching(player.getInventory(), s -> s.is(itemToUse), 1, true);

            if (extracted.isEmpty()) {
                player.sendOverlayMessage(MITooltips.line(MIText.ConfigCardNoCamouflageInInventory)
                        .arg(newCamouflage, MITooltips.BLOCK_STATE_PARSER).build().withStyle(ChatFormatting.RED));
                return true; // return true to prevent other interactions
            }
        }

        setCamouflage(newCamouflage);
        return true;
    }

    public boolean customUse(PipeVoxelShape shape, Player player, InteractionHand hand) {
        for (var node : pipes) {
            if (node.getType() == shape.type) {
                return node.customUse(this, player, hand, shape.direction);
            }
        }
        return false;
    }

    public PipeMenuProvider getGui(PipeNetworkType type, Direction direction) {
        for (PipeNetworkNode pipe : pipes) {
            if (pipe.getType() == type) {
                return pipe.getConnectionGui(direction, this);
            }
        }
        return null;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        stateReplaced = true;
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public void setRemoved() {
        if (stateReplaced) {
            loadPipes();
            for (PipeNetworkNode pipe : pipes) {
                pipe.getManager().removeNode(worldPosition);
            }
            // Don't clear pipes, otherwise they can't be dropped when broken by hand.
        } else {
            for (PipeNetworkNode pipe : pipes) {
                pipe.onUnload();
                pipe.getManager().nodeUnloaded(pipe, worldPosition);
            }
        }

        super.setRemoved();
    }

    @Override
    public void saveAdditional(ValueOutput output) {
        int i = 0;
        for (PipeNetworkNode pipe : pipes) {
            output.putString("pipe_type_" + i, pipe.getType().getIdentifier().toString());
            pipe.save(output.child("pipe_data_" + i));
            i++;
        }
        for (Tuple<PipeNetworkType, PipeNetworkNode> entry : unloadedPipes) {
            output.putString("pipe_type_" + i, entry.getA().getIdentifier().toString());
            entry.getB().save(output.child("pipe_data_" + i));
            i++;
        }
        if (camouflage != null) {
            output.store("camouflage", CompoundTag.CODEC, NbtUtils.writeBlockState(camouflage));
        }
    }

    @Override
    public void loadAdditional(ValueInput input) {
        var keySet = input.keySet();

        camouflage = keySet.contains("camouflage") ? PipeBlock.guaranteeNotWaterlogged(input.read("camouflage", BlockState.CODEC).orElse(null)) : null;

        if (!keySet.contains("pipes")) {
            pipes.clear();

            int i = 0;
            while (keySet.contains("pipe_type_" + i)) {
                Identifier typeId = Identifier.parse(input.getString("pipe_type_" + i).orElseThrow());
                PipeNetworkType type = PipeNetworkType.get(typeId);
                PipeNetworkNode node = type.getNodeCtor().get();
                node.read(input.child("pipe_data_" + i).orElseThrow());
                unloadedPipes.add(new Tuple<>(type, node));
                i++;
            }
        } else {
            connections.clear();
            customData.clear();
            var pipesTag = input.childOrEmpty("pipes");
            for (String key : pipesTag.keySet()) {
                var nodeTag = pipesTag.read(key, CompoundTag.CODEC).orElseThrow();
                PipeNetworkType type = PipeNetworkType.get(Identifier.parse(key));
                connections.put(type, NbtHelper.decodeConnections(nodeTag.getByteArray("connections").orElseThrow()));
                customData.put(type, nodeTag.getCompoundOrEmpty("custom"));
            }
            rebuildCollisionShape();

            requestModelDataUpdate();
            WorldHelper.forceChunkRemesh(level, worldPosition);
        }
    }

    @Override
    public void clearRemoved() {
        PipeNetworks.scheduleLoadPipe(level, this);
    }

    public void onConnectionsChanged() {
        // Update connections on the server side, we need them for the bounding box.
        Map<PipeNetworkType, @Nullable PipeEndpointType[]> oldRendererConnections = connections;
        connections = new TreeMap<>();
        for (PipeNetworkNode pipe : pipes) {
            connections.put(pipe.getType(), pipe.getConnections(worldPosition));
        }
        // Then send the update to the client if there was a change.
        if (!connections.equals(oldRendererConnections)) {
            rebuildCollisionShape();
            sync();
        }
        setChanged();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(this.problemPath(), LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
            loadPipes();
            var pipesTag = output.child("pipes");
            for (PipeNetworkNode pipe : pipes) {
                CompoundTag nodeTag = new CompoundTag();
                nodeTag.put("custom", pipe.writeCustomData(registries));
                nodeTag.putByteArray("connections", NbtHelper.encodeConnections(pipe.getConnections(worldPosition)));
                pipesTag.store(pipe.getType().getIdentifier().toString(), CompoundTag.CODEC, nodeTag);
            }
            if (camouflage != null) {
                output.store("camouflage", CompoundTag.CODEC, NbtUtils.writeBlockState(camouflage));
            }
            return output.buildResult();
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public ModelData getModelData() {
        PipeNetworkType[] types = new PipeNetworkType[connections.size()];
        PipeEndpointType[][] renderedConnections = new PipeEndpointType[connections.size()][];
        @Nullable
        Object[] customData = new Object[connections.size()];
        int i = 0;
        for (Map.Entry<PipeNetworkType, PipeEndpointType[]> entry : connections.entrySet()) {
            types[i] = entry.getKey();
            renderedConnections[i] = Arrays.copyOf(entry.getValue(), 6);
            var data = this.customData.get(entry.getKey());
            if (data.contains("fluid")) {
                customData[i] = data.read("fluid", FluidResource.OPTIONAL_CODEC).orElse(FluidResource.EMPTY);
            }
            i++;
        }
        return ModelData.builder()
                .with(RenderAttachment.KEY, new RenderAttachment(camouflage, types, renderedConnections, customData))
                .build();
    }

    @Override
    public void callSync() {
        sync();
    }

    @Override
    public void callMarkDirty() {
        setChanged();
    }

    @Override
    public boolean isWithinUseDistance(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public boolean doesNodeStillExist(PipeNetworkNode node) {
        return pipes.contains(node);
    }

    @Override
    public boolean useWrench(Player player, InteractionHand hand, BlockHitResult hitResult) {
        return PipeBlock.useWrench(this, player, hand, hitResult);
    }

    public record RenderAttachment(
            @Nullable BlockState camouflage,
            PipeNetworkType[] types,
            PipeEndpointType[][] renderedConnections,
            @Nullable Object[] customData) {
        public static final ModelProperty<RenderAttachment> KEY = new ModelProperty<>();
    }

    /**
     * Get the currently visible shapes.
     */
    public Collection<PipeVoxelShape> getPartShapes() {
        Collection<PipeVoxelShape> shapes = new ArrayList<>();

        PipeEndpointType[][] renderedConnections = new PipeEndpointType[connections.size()][];
        PipeNetworkType[] types = new PipeNetworkType[this.connections.size()];
        int slot = 0;
        for (Map.Entry<PipeNetworkType, PipeEndpointType[]> connections : this.connections.entrySet()) {
            renderedConnections[slot] = connections.getValue();
            types[slot] = connections.getKey();
            slot++;
        }
        for (slot = 0; slot < renderedConnections.length; ++slot) {
            // Center connector
            shapes.add(new PipeVoxelShape(SHAPE_CACHE[slot][NORTH.get3DDataValue()][0], types[slot], null, false));

            // Side connectors
            for (Direction direction : Direction.values()) {
                int connectionType = PipePartBuilder.getRenderType(slot, direction, renderedConnections);
                if (connectionType != 0) {
                    PipeEndpointType connType = renderedConnections[slot][direction.get3DDataValue()];
                    boolean opensGui = connType != null && connType != PipeEndpointType.PIPE && types[slot].opensGui();
                    shapes.add(new PipeVoxelShape(SHAPE_CACHE[slot][direction.get3DDataValue()][connectionType], types[slot], direction, opensGui));
                }
            }
        }
        // ME Wire connectors
        for (Direction direction : Direction.values()) {
            for (var entry : connections.entrySet()) {
                var conn = entry.getValue()[direction.get3DDataValue()];
                if (conn == PipeEndpointType.BLOCK && entry.getKey().getIdentifier().getPath().endsWith("me_wire")) {
                    shapes.add(new PipeVoxelShape(ME_WIRE_CONNECTOR_SHAPES[direction.get3DDataValue()], null, direction, false));
                    break;
                }
            }
        }

        return shapes;
    }

    private void rebuildCollisionShape() {
        currentCollisionShape = getPartShapes().stream().map(vs -> vs.shape).reduce(Shapes.empty(), Shapes::or);
        currentCollisionShape = currentCollisionShape.optimize();
    }

    static {
        // Note: the centor connector are at connectionType 0.
        SHAPE_CACHE = new VoxelShape[3][6][5];
        for (int slot = 0; slot < 3; slot++) {
            for (Direction direction : Direction.values()) {
                int connectionTypes = slot == 0 ? 2 : (slot == 1 ? 4 : 5);
                for (int connectionType = 0; connectionType < connectionTypes; connectionType++) {
                    PipeShapeBuilder psb = new PipeShapeBuilder(PipePartBuilder.getSlotPos(slot), direction);
                    if (connectionType == 0)
                        psb.centerConnector();
                    else if (connectionType == 1)
                        psb.straightLine(false, false);
                    else if (connectionType == 2)
                        psb.shortBend(false, false);
                    else if (connectionType == 3)
                        psb.farShortBend(false, false);
                    else
                        psb.longBend(false, false);
                    SHAPE_CACHE[slot][direction.get3DDataValue()][connectionType] = psb.getShape();
                }
            }
        }

        DEFAULT_SHAPE = SHAPE_CACHE[0][0][0];

        ME_WIRE_CONNECTOR_SHAPES = buildSideShapes(8.0 / 16, 2.0 / 16);
    }

    public static VoxelShape[] buildSideShapes(double connectorSide, double connectorDepth) {
        double connectorSideStart = (1 - connectorSide) / 2;
        double connectorSideEnd = connectorSideStart + connectorSide;
        return new VoxelShape[] {
                Shapes.box(connectorSideStart, 0, connectorSideStart, connectorSideEnd, connectorDepth, connectorSideEnd),
                Shapes.box(connectorSideStart, 1 - connectorDepth, connectorSideStart, connectorSideEnd, 1, connectorSideEnd),
                Shapes.box(connectorSideStart, connectorSideStart, 0, connectorSideEnd, connectorSideEnd, connectorDepth),
                Shapes.box(connectorSideStart, connectorSideStart, 1 - connectorDepth, connectorSideEnd, connectorSideEnd, 1),
                Shapes.box(0, connectorSideStart, connectorSideStart, connectorDepth, connectorSideEnd, connectorSideEnd),
                Shapes.box(1 - connectorDepth, connectorSideStart, connectorSideStart, 1, connectorSideEnd, connectorSideEnd),
        };
    }

    /**
     * Function to validate that pipe shapes never intersect. Quite slow, for debugging use only.
     */
    private static void validateShapes() {
        int intersectingConfigurations = 0;
        int nonIntersectingConfigurations = 0;

        PipeEndpointType[][] endpoints = new PipeEndpointType[3][6];

        int maxMask = 1 << 18;
        for (int mask = 0; mask < maxMask; mask++) {
            VoxelShape[] shapes = new VoxelShape[] { Shapes.empty(), Shapes.empty(), Shapes.empty() };

            for (int i = 0; i < 3; ++i) {
                for (int j = 0; j < 6; ++j) {
                    boolean hasConnection = (mask & (1 << (i * 6 + j))) != 0;
                    endpoints[i][j] = hasConnection ? PipeEndpointType.PIPE : null;

                    int renderType = PipeShapeBuilder.getRenderType(i, Direction.from3DDataValue(j), endpoints);
                    if (renderType != 0) {
                        shapes[i] = Shapes.or(shapes[i], SHAPE_CACHE[i][j][renderType]);
                    }
                }
            }

            if (Shapes.joinIsNotEmpty(shapes[0], shapes[1], BooleanOp.AND) || Shapes.joinIsNotEmpty(shapes[0], shapes[2], BooleanOp.AND)
                    || Shapes.joinIsNotEmpty(shapes[1], shapes[2], BooleanOp.AND)) {
                // Print mask for intersecting configuration
                MI.LOGGER.info("Intersecting configuration: {}", Integer.toBinaryString(mask));
                return;
            } else {
                nonIntersectingConfigurations++;
            }
        }

        System.out.printf("Intersecting configurations: %d, non-intersecting configurations: %d\n", intersectingConfigurations,
                nonIntersectingConfigurations);
    }
}
