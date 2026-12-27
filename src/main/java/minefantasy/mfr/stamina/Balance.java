/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.stamina;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.network.BalancePacket;
import minefantasy.mfr.network.MFRNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Heavy weapons drag the wielder's aim down and to the side when swung (1.12.2 TacticalManager.throwPlayerOffBalance).
 * The view belongs to the client, so the server sends how far and the client pulls it over the next ticks.
 */
public final class Balance {

	public static final float AMPLIFY = 30F;
	private static final String MESSAGE_TICK = "mfr_off_balance_msg";

	private Balance() {}

	public static void throwOff(LivingEntity entity, float balance)
	{
		if (balance > 0 && MFRConfig.get(MFRConfig.WEAPON_BALANCE) && entity instanceof ServerPlayer player)
			MFRNetwork.sendTo(player, new BalancePacket(balance));
	}

	/** A two-handed weapon swung one-handed: a big pull and a warning, at most every two seconds */
	public static void throwOffOneHanded(ServerPlayer player)
	{
		long last = player.getPersistentData().getLong(MESSAGE_TICK);
		if (player.level().getGameTime() - last > 40)
		{
			player.sendSystemMessage(Component.translatable("info.offBalance.message"));
			player.getPersistentData().putLong(MESSAGE_TICK, player.level().getGameTime());
		}
		throwOff(player, 5F);
	}

	/** Client: queue a pull (pitch by the balance, yaw by half of it) */
	public static void receive(float balance)
	{
		ClientStamina.balancePitch = Math.max(ClientStamina.balancePitch, balance * AMPLIFY);
		ClientStamina.balanceYaw = Math.max(ClientStamina.balanceYaw, balance / 2F * AMPLIFY);
	}
}
