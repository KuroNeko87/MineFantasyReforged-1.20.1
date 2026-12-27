/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.network;

import minefantasy.mfr.stamina.StaminaEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: the player dodged; 0 back, 1 left, -1 right (1.12.2 DodgeCommandPacket) */
public record DodgePacket(int direction) {

	public void encode(FriendlyByteBuf buf)
	{
		buf.writeByte(direction);
	}

	public static DodgePacket decode(FriendlyByteBuf buf)
	{
		return new DodgePacket(Math.max(-1, Math.min(1, buf.readByte())));
	}

	public void handle(Supplier<NetworkEvent.Context> context)
	{
		ServerPlayer player = context.get().getSender();
		if (player != null && !player.hasDisconnected())   // R4-03: never change a disconnected player
			StaminaEvents.onDodge(player, direction);
		context.get().setPacketHandled(true);
	}
}
