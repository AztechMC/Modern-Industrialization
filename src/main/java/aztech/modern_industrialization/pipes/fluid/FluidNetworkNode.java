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

package aztech.modern_industrialization.pipes.fluid;

import static aztech.modern_industrialization.pipes.api.PipeEndpointType.*;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIComponents;
import aztech.modern_industrialization.MIItem;
import aztech.modern_industrialization.pipes.api.NetworkNodeConnection;
import aztech.modern_industrialization.pipes.api.PipeConfigType;
import aztech.modern_industrialization.pipes.api.PipeEndpointType;
import aztech.modern_industrialization.pipes.api.PipeMenuProvider;
import aztech.modern_industrialization.pipes.api.PipeNetworkNode;
import aztech.modern_industrialization.pipes.api.PipeNetworkType;
import aztech.modern_industrialization.pipes.api.SavedPipeConfig;
import aztech.modern_industrialization.pipes.gui.PipeScreenHandlerHelper;
import aztech.modern_industrialization.pipes.impl.PipeBlockEntity;
import aztech.modern_industrialization.pipes.impl.PipeNetworks;
import aztech.modern_industrialization.transfer.IOResourceHandler;
import aztech.modern_industrialization.util.IOFluidHandler;
import aztech.modern_industrialization.util.NbtHelper;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.EmptyResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

public class FluidNetworkNode extends PipeNetworkNode {
    long amount = 0;
    private final List<FluidConnection> connections = new ArrayList<>();
    private FluidResource cachedFluid = FluidResource.EMPTY;

    /**
     * Add all valid targets to the target list, and pick the fluid for the network
     * if no fluid is set.
     */
    void gatherTargetsAndPickFluid(ServerLevel world, BlockPos pos, List<FluidTarget> targets, List<FluidNetworkExtensionTank> extensions) {
        FluidNetworkData data = (FluidNetworkData) network.data;
        FluidNetwork network = (FluidNetwork) this.network;

        if (amount > network.nodeCapacity) {
            MI.LOGGER.warn("Fluid amount > nodeCapacity, deleting some fluid!");
            amount = network.nodeCapacity;
        }
        if (amount > 0 && data.fluid().isEmpty()) {
            MI.LOGGER.warn("Amount > 0 but fluid is empty, deleting some fluid!");
            amount = 0;
        }

        for (FluidConnection connection : connections) {
            var storage = getNeighborStorage(world, pos, connection);
            if (data.fluid().isEmpty() && connection.canExtract()) {
                // Try to set fluid, will return null if none could be found.
                var extractableResource = ResourceHandlerUtil.findExtractableResource(storage, fr -> true, null);
                if (extractableResource != null) {
                    network.data = data = new FluidNetworkData(extractableResource);
                }
            }
            if (connection.canInsert() && connection.canExtract() && storage instanceof FluidNetworkExtensionTank extension) {
                extensions.add(extension);
            } else {
                targets.add(new FluidTarget(connection.priority, new IOResourceHandler<>(storage, connection.canInsert(), connection.canExtract())));
            }
        }
    }

    private ResourceHandler<FluidResource> getNeighborStorage(ServerLevel world, BlockPos pos, FluidConnection connection) {
        if (connection.cache == null) {
            connection.cache = BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, world, pos.relative(connection.direction),
                    connection.direction.getOpposite());
        }
        var storage = connection.cache.getCapability();
        return Objects.requireNonNullElse(storage, EmptyResourceHandler.instance());
    }

    @Override
    public void updateConnections(Level world, BlockPos pos) {
        // Remove the connection to the outside world if a connection to another pipe is made.
        var levelNetworks = PipeNetworks.get((ServerLevel) world);
        connections.removeIf(connection -> {
            for (var type : PipeNetworkType.getTypes().values()) {
                var manager = levelNetworks.getOptionalManager(type);
                if (manager != null && manager.hasLink(pos, connection.direction)) {
                    return true;
                }
            }
            return false;
        });
    }

    @Override
    public @Nullable PipeEndpointType[] getConnections(BlockPos pos) {
        PipeEndpointType[] connections = new PipeEndpointType[6];
        for (Direction direction : network.manager.getNodeLinks(pos)) {
            connections[direction.get3DDataValue()] = PipeEndpointType.PIPE;
        }
        for (FluidConnection connection : this.connections) {
            connections[connection.direction.get3DDataValue()] = connection.type;
        }
        return connections;
    }

    private boolean canConnect(Level world, BlockPos pos, Direction direction) {
        return world.getCapability(Capabilities.Fluid.BLOCK, pos.relative(direction), direction.getOpposite()) != null;
    }

    @Override
    public void removeConnection(Level world, BlockPos pos, Direction direction) {
        // Cycle if it exists
        for (int i = 0; i < connections.size(); i++) {
            FluidConnection conn = connections.get(i);
            if (conn.direction == direction) {
                if (conn.type == BLOCK_IN)
                    conn.type = BLOCK_IN_OUT;
                else if (conn.type == BLOCK_IN_OUT)
                    conn.type = BLOCK_OUT;
                else
                    connections.remove(i);
                return;
            }
        }
    }

    @Override
    public void addConnection(PipeBlockEntity pipe, Player player, Level world, BlockPos pos, Direction direction) {
        // Refuse if it already exists
        for (FluidConnection connection : connections) {
            if (connection.direction == direction) {
                return;
            }
        }
        // Otherwise try to connect
        if (canConnect(world, pos, direction)) {
            var conn = new FluidConnection(direction, BLOCK_IN, 0);
            connections.add(conn);
            var offhandItem = player.getOffhandItem();
            if (MIItem.CONFIG_CARD.is(offhandItem)) {
                conn.applyConfig(pipe, offhandItem.get(MIComponents.SAVED_CONFIG), player);
            }
        }
    }

    @Override
    public void save(ValueOutput output) {
        output.putLong("amount", amount);
        for (FluidConnection connection : connections) {
            CompoundTag connectionTag = new CompoundTag();
            connectionTag.putByte("connections", (byte) encodeConnectionType(connection.type));
            connectionTag.putInt("priority", connection.priority);
            output.store(connection.direction.toString(), CompoundTag.CODEC, connectionTag);
        }
    }

    @Override
    public void read(ValueInput input) {
        amount = input.getLongOr("amount", 0);
        var keys = input.keySet();
        for (Direction direction : Direction.values()) {
            if (keys.contains(direction.toString())) {
                CompoundTag connectionTag = input.read(direction.toString(), CompoundTag.CODEC).orElseThrow();
                connections.add(new FluidConnection(direction, decodeConnectionType(connectionTag.getByteOr("connections", (byte) 0)),
                        connectionTag.getIntOr("priority", 0)));
            }
        }
    }

    @Override
    public PipeMenuProvider getConnectionGui(Direction guiDirection, PipeScreenHandlerHelper helper) {
        for (FluidConnection connection : connections) {
            if (connection.direction == guiDirection) {
                return connection.new ScreenHandlerFactory(helper, getType().getIdentifier());
            }
        }
        return null;
    }

    @Override
    public boolean customUse(PipeBlockEntity pipe, Player player, InteractionHand hand, @Nullable Direction hitDirection) {
        return NetworkNodeConnection.use(connections, pipe, player, hand, hitDirection);
    }

    private class FluidConnection implements NetworkNodeConnection {
        private final Direction direction;
        private PipeEndpointType type;
        private int priority;
        private @Nullable BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction> cache;

        private FluidConnection(Direction direction, PipeEndpointType type, int priority) {
            this.direction = direction;
            this.type = type;
            this.priority = priority;
        }

        private boolean canInsert() {
            return type == BLOCK_IN || type == BLOCK_IN_OUT;
        }

        private boolean canExtract() {
            return type == BLOCK_OUT || type == BLOCK_IN_OUT;
        }

        public SavedPipeConfig getConfig() {
            return new SavedPipeConfig(
                    PipeConfigType.FLUID, type,
                    true,
                    priority,
                    0,
                    new ArrayList<>(),
                    ItemStack.EMPTY,
                    cachedFluid);
        }

        public void applyConfig(PipeBlockEntity pipe, @Nullable SavedPipeConfig config, Player player) {
            if (config == null) {
                return;
            }
            boolean remesh = config.connectionType() != type;
            type = config.connectionType();
            priority = config.insertPriority();
            if (((FluidNetwork) network).isEmpty(false)) {
                ((FluidNetworkData) network.data).fluid = config.fluid();
            }
            pipe.setChanged();
            if (remesh) {
                pipe.sync();
            }
        }

        @Override
        public Direction getDirection() {
            return direction;
        }

        @Override
        public PipeConfigType getConfigType() {
            return PipeConfigType.FLUID;
        }

        private class ScreenHandlerFactory implements PipeMenuProvider {
            private final FluidPipeInterface iface;
            private final Identifier pipeType;

            private ScreenHandlerFactory(PipeScreenHandlerHelper helper, Identifier pipeType) {
                this.iface = new FluidPipeInterface() {
                    @Override
                    public FluidResource getNetworkFluid() {
                        if (network != null) {
                            return getFluid();
                        } else {
                            return FluidResource.EMPTY;
                        }
                    }

                    @Override
                    public void setNetworkFluid(FluidResource fluid) {
                        FluidNetwork network = (FluidNetwork) FluidNetworkNode.this.network;
                        if (network != null && !getNetworkFluid().equals(fluid)) {
                            network.clearFluid();
                            if (!fluid.isEmpty()) {
                                network.setFluid(fluid);
                            }
                            helper.callMarkDirty();
                        }
                    }

                    @Override
                    public int getConnectionType() {
                        return encodeConnectionType(type);
                    }

                    @Override
                    public void setConnectionType(int type) {
                        if (0 <= type && type < 3) {
                            FluidConnection.this.type = decodeConnectionType(type);
                            helper.callMarkDirty();
                            helper.callSync();
                        }
                    }

                    @Override
                    public int getPriority(int channel) {
                        return priority;
                    }

                    @Override
                    public void setPriority(int channel, int priority) {
                        FluidConnection.this.priority = priority;
                        helper.callMarkDirty();
                    }

                    @Override
                    public boolean canUse(Player player) {
                        // Check that the BE is within distance
                        if (!helper.isWithinUseDistance(player)) {
                            return false;
                        }
                        // Check that this connection still exists
                        return helper.doesNodeStillExist(FluidNetworkNode.this) && connections.contains(FluidConnection.this);
                    }
                };
                this.pipeType = pipeType;
            }

            @Override
            public Component getDisplayName() {
                return Component.translatable("item." + pipeType.getNamespace() + "." + pipeType.getPath());
            }

            @Override
            public @Nullable AbstractContainerMenu createMenu(int syncId, Inventory inv, Player player) {
                return new FluidPipeScreenHandler(syncId, inv, iface);
            }

            @Override
            public void writeAdditionalData(RegistryFriendlyByteBuf buf) {
                iface.toBuf(buf);
            }
        }
    }

    @Override
    public CompoundTag writeCustomData(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.store("fluid", FluidResource.OPTIONAL_CODEC, ((FluidNetworkData) network.data).fluid());
        return tag;
    }

    public void afterTick(ServerLevel world, BlockPos pos) {
        FluidResource networkFluid = ((FluidNetworkData) network.data).fluid();
        if (!networkFluid.equals(cachedFluid)) {
            cachedFluid = networkFluid;
            // Equivalent to calling sync()
            world.getChunkSource().blockChanged(pos);
        }
    }

    public long getAmount() {
        return amount;
    }

    // Used in the Waila plugin
    private FluidResource getFluid() {
        return ((FluidNetworkData) network.data).fluid();
    }

    public InGameInfo collectNetworkInfo() {
        long stored = 0, capacity = 0;
        var fluidNetwork = (FluidNetwork) network;
        for (var posNode : network.iterateTickingNodes()) {
            var node = (FluidNetworkNode) posNode.getNode();
            stored += node.amount;
            capacity += fluidNetwork.nodeCapacity;
        }
        return new InGameInfo(getFluid(), stored, capacity, fluidNetwork.stats.getValue(), fluidNetwork.capacityStats.getValue());
    }

    public record InGameInfo(FluidResource fluid, long stored, long capacity, long transfer, long maxTransfer) {}
}
