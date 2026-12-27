/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client;

import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.knowledge.Skill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Client half of the packets; only loaded on the client */
public final class ClientPacketHandlers {

	private ClientPacketHandlers() {}

	public static void syncPlayerData(CompoundTag data)
	{
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null)
		{
			PlayerData.get(player).load(data);
			minefantasy.mfr.compat.common.CompatHooks.researchChanged.run();
		}
	}

	public static void levelUp(Skill skill, int level)
	{
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null)
			return;
		player.playSound(SoundEvents.PLAYER_LEVELUP, 1.0F, 0.5F);
		player.displayClientMessage(Component.translatable("rpg.levelup", skill.getDisplayName().getString().toLowerCase(), level), false);
	}
}
