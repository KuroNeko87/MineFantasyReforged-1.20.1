/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.network;

import minefantasy.mfr.stamina.Balance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: the player's swing threw their aim off by this much */
public record BalancePacket(float balance) {

	public void encode(FriendlyByteBuf buf)
	{
		buf.writeFloat(balance);
	}

	public static BalancePacket decode(FriendlyByteBuf buf)
	{
		return new BalancePacket(buf.readFloat());
	}

	public void handle(Supplier<NetworkEvent.Context> context)
	{
		Balance.receive(balance);
		context.get().setPacketHandled(true);
	}
}
