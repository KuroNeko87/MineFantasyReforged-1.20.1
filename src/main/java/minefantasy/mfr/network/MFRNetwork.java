/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.network;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.knowledge.PlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** The mod's packet channel (1.12.2 NetworkHandler) */
public final class MFRNetwork {

	private static final String VERSION = "4";

	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(MineFantasyReforged.id("main"),
			() -> VERSION, VERSION::equals, VERSION::equals);

	private MFRNetwork() {}

	public static void register()
	{
		int id = 0;
		CHANNEL.messageBuilder(SyncPlayerDataPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(SyncPlayerDataPacket::encode).decoder(SyncPlayerDataPacket::decode)
				.consumerMainThread(SyncPlayerDataPacket::handle).add();
		CHANNEL.messageBuilder(LevelUpPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(LevelUpPacket::encode).decoder(LevelUpPacket::decode)
				.consumerMainThread(LevelUpPacket::handle).add();
		CHANNEL.messageBuilder(ResearchPurchasePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
				.encoder(ResearchPurchasePacket::encode).decoder(ResearchPurchasePacket::decode)
				.consumerMainThread(ResearchPurchasePacket::handle).add();
		CHANNEL.messageBuilder(StaminaSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(StaminaSyncPacket::encode).decoder(StaminaSyncPacket::decode)
				.consumerMainThread(StaminaSyncPacket::handle).add();
		CHANNEL.messageBuilder(BalancePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(BalancePacket::encode).decoder(BalancePacket::decode)
				.consumerMainThread(BalancePacket::handle).add();
		CHANNEL.messageBuilder(DodgePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
				.encoder(DodgePacket::encode).decoder(DodgePacket::decode)
				.consumerMainThread(DodgePacket::handle).add();
		CHANNEL.messageBuilder(RemoveOffhandPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
				.encoder(RemoveOffhandPacket::encode).decoder(RemoveOffhandPacket::decode)
				.consumerMainThread(RemoveOffhandPacket::handle).add();
		CHANNEL.messageBuilder(minefantasy.mfr.heating.SmithingData.SyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(minefantasy.mfr.heating.SmithingData.SyncPacket::encode).decoder(minefantasy.mfr.heating.SmithingData.SyncPacket::decode)
				.consumerMainThread(minefantasy.mfr.heating.SmithingData.SyncPacket::handle).add();
		CHANNEL.messageBuilder(minefantasy.mfr.armour.ArmourWeights.SyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(minefantasy.mfr.armour.ArmourWeights.SyncPacket::encode).decoder(minefantasy.mfr.armour.ArmourWeights.SyncPacket::decode)
				.consumerMainThread(minefantasy.mfr.armour.ArmourWeights.SyncPacket::handle).add();
		CHANNEL.messageBuilder(minefantasy.mfr.tool.ExternalTools.SyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(minefantasy.mfr.tool.ExternalTools.SyncPacket::encode).decoder(minefantasy.mfr.tool.ExternalTools.SyncPacket::decode)
				.consumerMainThread(minefantasy.mfr.tool.ExternalTools.SyncPacket::handle).add();
		CHANNEL.messageBuilder(minefantasy.mfr.material.CustomMaterialRegistry.SyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
				.encoder(minefantasy.mfr.material.CustomMaterialRegistry.SyncPacket::encode)
				.decoder(minefantasy.mfr.material.CustomMaterialRegistry.SyncPacket::decode)
				.consumerMainThread(minefantasy.mfr.material.CustomMaterialRegistry.SyncPacket::handle).add();
	}

	public static void sendTo(ServerPlayer player, Object packet)
	{
		CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
	}

	public static void sendToServer(Object packet)
	{
		CHANNEL.sendToServer(packet);
	}

	/** Sends the player's skills and research to their client (1.12.2 PlayerData.sync) */
	public static void syncPlayerData(ServerPlayer player)
	{
		sendTo(player, new SyncPlayerDataPacket(PlayerData.get(player).save()));
	}
}
