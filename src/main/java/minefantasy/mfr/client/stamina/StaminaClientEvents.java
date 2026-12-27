/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.stamina;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.network.DodgePacket;
import minefantasy.mfr.network.MFRNetwork;
import minefantasy.mfr.stamina.ClientStamina;
import minefantasy.mfr.stamina.Stamina;
import minefantasy.mfr.stamina.StaminaEvents;
import minefantasy.mfr.weapon.WeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The client side of stamina: losing balance, heavy breathing, dodging (1.12.2 PlayerTickHandler, CombatMechanics) */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT)
public final class StaminaClientEvents {

	/** Degrees a lost balance pulls the view per tick */
	private static final float PULL = 2F;

	private StaminaClientEvents() {}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END)
			return;
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null)
		{
			ClientStamina.balancePitch = ClientStamina.balanceYaw = 0F;
			return;
		}
		if (ClientStamina.flash > 0)
			ClientStamina.flash--;
		if (ClientStamina.eatDelay > 0)
			ClientStamina.eatDelay--;
		if (Minecraft.getInstance().isPaused())
			return;
		pullBalance(player);
		if (Stamina.affects(player) && MFRConfig.client(MFRConfig.STAMINA_BREATH_SOUND) && player.tickCount % 20 == 0
				&& ClientStamina.max > 0 && ClientStamina.value / ClientStamina.max < 0.2F)
			player.playSound(SoundEvents.BLAZE_AMBIENT, 0.1F, 1.8F);
	}

	/** Down and to the left, a little each tick (1.12.2 PlayerTickHandler.applyBalance) */
	private static void pullBalance(LocalPlayer player)
	{
		if (ClientStamina.balancePitch > 0)
		{
			float step = Math.min(PULL, ClientStamina.balancePitch);
			ClientStamina.balancePitch -= step;
			player.setXRot(Mth.clamp(player.getXRot() + step, -90F, 90F));
			player.xRotO = player.getXRot();
		}
		if (ClientStamina.balanceYaw > 0)
		{
			float step = Math.min(PULL, ClientStamina.balanceYaw);
			ClientStamina.balanceYaw -= step;
			player.setYRot(player.getYRot() - step);
			player.yRotO = player.getYRot();
		}
	}

	/** Jumping while parrying and strafing (or walking back) dodges that way (1.12.2 CombatMechanics.tryDodge) */
	@SubscribeEvent
	public static void onJump(LivingEvent.LivingJumpEvent event)
	{
		if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player)
			return;
		boolean parrying = player.isUsingItem() && player.getUseItem().getItem() instanceof WeaponItem;
		boolean dualWield = player.getMainHandItem().getItem() instanceof WeaponItem main && player.getOffhandItem().getItem() instanceof WeaponItem off
				&& main.allowsOffhand(player.getOffhandItem()) && off.allowsOffhand(player.getMainHandItem());
		if (!parrying && !dualWield)
			return;
		int direction;
		if (player.xxa > 0)
			direction = 1;
		else if (player.xxa < 0)
			direction = -1;
		else if (player.zza < 0)
			direction = 0;
		else
			return;
		if (!StaminaEvents.canDodge(player) || !Stamina.tryAbility(player, StaminaEvents.getDodgeCost(player, direction), true, true, true, false))
			return;
		float force = (1F - minefantasy.mfr.stamina.ArmourLoad.getBulk(player) * 0.25F) * MFRConfig.getF(MFRConfig.STAMINA_DODGE_FORCE);
		float angle = player.getYRot() + (direction == 0 ? 180F : direction == 1 ? -90F : 90F);
		float radians = angle * Mth.DEG_TO_RAD;
		player.push(-Mth.sin(radians) * force, 0, Mth.cos(radians) * force);
		MFRNetwork.sendToServer(new DodgePacket(direction));
	}
}
