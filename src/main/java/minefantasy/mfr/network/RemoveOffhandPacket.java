/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> server: put the off-hand item back in the inventory (1.12.2 RemoveOffhandPacket, the G key; audit
 * MFR-022). Only unstackable things such as shields and tools, as in 1.12.2; whatever doesn't fit is dropped.
 */
public record RemoveOffhandPacket() {

	public void encode(FriendlyByteBuf buf)
	{
	}

	public static RemoveOffhandPacket decode(FriendlyByteBuf buf)
	{
		return new RemoveOffhandPacket();
	}

	public void handle(Supplier<NetworkEvent.Context> context)
	{
		ServerPlayer player = context.get().getSender();
		// queued work (consumerMainThread) can run after the player's disconnect was handled and the player saved:
		// never change a disconnected player (R4-03)
		if (player != null && !player.hasDisconnected())
		{
			ItemStack offhand = player.getOffhandItem();
			if (!offhand.isEmpty() && offhand.getMaxStackSize() == 1)
			{
				player.getInventory().offhand.set(0, ItemStack.EMPTY);
				// no separate slot packet: the inventory menu sends the changed slots on its next sync, which keeps its
				// record of the client's view correct; the packet that placeItemBackInInventory(stack) sends would not
				// update that record, leaving a stale copy on the client after a quick hand swap (R4-10)
				player.getInventory().placeItemBackInInventory(offhand, false);
			}
		}
		context.get().setPacketHandled(true);
	}
}
