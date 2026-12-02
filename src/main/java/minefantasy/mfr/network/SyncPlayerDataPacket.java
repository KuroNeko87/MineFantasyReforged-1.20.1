/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.network;

import minefantasy.mfr.client.ClientPacketHandlers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: the whole {@link minefantasy.mfr.knowledge.PlayerData} of the receiving player */
public record SyncPlayerDataPacket(CompoundTag data) {

	public void encode(FriendlyByteBuf buf)
	{
		buf.writeNbt(data);
	}

	public static SyncPlayerDataPacket decode(FriendlyByteBuf buf)
	{
		CompoundTag tag = buf.readNbt();
		return new SyncPlayerDataPacket(tag != null ? tag : new CompoundTag());
	}

	public void handle(Supplier<NetworkEvent.Context> context)
	{
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.syncPlayerData(data));
		context.get().setPacketHandled(true);
	}
}
