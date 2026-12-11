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

package aztech.modern_industrialization.network.pipes;

import aztech.modern_industrialization.network.BasePacket;
import aztech.modern_industrialization.pipes.MIPipes;
import aztech.modern_industrialization.pipes.api.PipeNetworkType;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public record PickPipeBlockPacket(BlockPos pos, PipeNetworkType pipeType) implements BasePacket {
    public static final StreamCodec<ByteBuf, PickPipeBlockPacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            PickPipeBlockPacket::pos,
            ByteBufCodecs.fromCodec(PipeNetworkType.CODEC),
            PickPipeBlockPacket::pipeType,
            PickPipeBlockPacket::new);

    @Override
    public void handle(Context ctx) {
        ctx.assertOnServer();

        var player = (ServerPlayer) ctx.getPlayer();
        var stack = new ItemStack(MIPipes.INSTANCE.getPipeItem(pipeType));
        tryPickItem(player, stack);
    }

    /// @see net.minecraft.server.network.ServerGamePacketListenerImpl#tryPickItem(ItemStack)
    private static void tryPickItem(ServerPlayer player, ItemStack itemStack) {
        if (itemStack.isItemEnabled(player.level().enabledFeatures())) {
            Inventory inventory = player.getInventory();
            int slotWithExistingItem = inventory.findSlotMatchingItem(itemStack);
            if (slotWithExistingItem != -1) {
                if (Inventory.isHotbarSlot(slotWithExistingItem)) {
                    inventory.setSelectedSlot(slotWithExistingItem);
                } else {
                    inventory.pickSlot(slotWithExistingItem);
                }
            } else if (player.hasInfiniteMaterials()) {
                inventory.addAndPickItem(itemStack);
            }

            player.connection.send(new ClientboundSetHeldSlotPacket(inventory.getSelectedSlot()));
            player.inventoryMenu.broadcastChanges();
        }
    }
}
