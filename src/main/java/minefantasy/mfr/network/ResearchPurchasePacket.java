/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.network;

import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.knowledge.KnowledgeEntry;
import minefantasy.mfr.knowledge.KnowledgeRegistry;
import minefantasy.mfr.knowledge.ResearchLogic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> server: buy an "easy" research entry from the research book (1.12.2 ResearchRequestPacket). Everything is
 * checked again here; the client only shows the button.
 */
public record ResearchPurchasePacket(String entry) {

	public void encode(FriendlyByteBuf buf)
	{
		buf.writeUtf(entry, 256);
	}

	public static ResearchPurchasePacket decode(FriendlyByteBuf buf)
	{
		return new ResearchPurchasePacket(buf.readUtf(256));
	}

	public void handle(Supplier<NetworkEvent.Context> context)
	{
		ServerPlayer player = context.get().getSender();
		context.get().setPacketHandled(true);
		if (player == null || player.hasDisconnected())   // R4-03: never change a disconnected player
			return;
		KnowledgeEntry knowledge = KnowledgeRegistry.get(entry);
		if (knowledge == null || !ResearchLogic.isEasy(knowledge) || !ResearchLogic.canPurchase(player, knowledge)
				|| !ResearchLogic.hasSkills(player, knowledge))
			return;
		ResearchLogic.unlock(player, knowledge);
		player.level().playSound(null, player.blockPosition(), MFRSounds.UPDATE_RESEARCH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
		if (knowledge.isPerk())
			player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
		MFRNetwork.syncPlayerData(player);
	}
}
