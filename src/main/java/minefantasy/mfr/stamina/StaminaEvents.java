/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.stamina;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.network.MFRNetwork;
import minefantasy.mfr.network.StaminaSyncPacket;
import minefantasy.mfr.weapon.CombatEvents;
import minefantasy.mfr.weapon.WeaponItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/** Server-side stamina hooks (1.12.2 StaminaMechanics, PlayerTickHandler, CombatMechanics.jump) */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class StaminaEvents {

	/** What each player's client was last told, so the bar only syncs when it changes */
	private static final Map<Player, StaminaSyncPacket> SENT = new WeakHashMap<>();

	private StaminaEvents() {}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player))
			return;
		if (Stamina.affects(player))
			Stamina.tick(player);
		else if (Stamina.getValue(player) < Stamina.getMax(player))
			Stamina.refill(player);
		sync(player, false);
	}

	public static void sync(ServerPlayer player, boolean force)
	{
		StaminaSyncPacket packet = new StaminaSyncPacket(Stamina.getValue(player), Stamina.getMax(player), Stamina.getBonus(player),
				Stamina.getFlash(player), minefantasy.mfr.food.FoodData.getFat(player), minefantasy.mfr.food.FoodData.getEatDelay(player));
		StaminaSyncPacket last = SENT.get(player);
		if (force || last == null || !packet.similar(last) || player.tickCount % 100 == 0)
		{
			SENT.put(player, packet);
			MFRNetwork.sendTo(player, packet);
		}
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event)
	{
		if (event.getEntity() instanceof ServerPlayer player)
			sync(player, true);
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event)
	{
		if (event.getEntity() instanceof ServerPlayer player)
		{
			Stamina.refill(player);
			sync(player, true);
		}
	}

	@SubscribeEvent
	public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event)
	{
		if (event.getEntity() instanceof ServerPlayer player)
			sync(player, true);
	}

	/** Players jump on the server too, from their movement packets (dodging is handled client side) */
	@SubscribeEvent
	public static void onJump(LivingEvent.LivingJumpEvent event)
	{
		if (event.getEntity() instanceof ServerPlayer player && Stamina.affects(player))
			Stamina.onJump(player);
	}

	/** Breaking anything but plants and snow tires you; with nothing left you're weakened (1.12.2 onBlockBreak) */
	@SubscribeEvent
	public static void onBreak(BlockEvent.BreakEvent event)
	{
		Player player = event.getPlayer();
		if (player.level().isClientSide || !Stamina.affects(player) || !minefantasy.mfr.config.MFRConfig.get(minefantasy.mfr.config.MFRConfig.STAMINA_AFFECT_MINING))
			return;
		BlockState state = event.getState();
		if (state.getBlock() instanceof BushBlock || state.is(BlockTags.SNOW) || state.is(BlockTags.LEAVES) || state.getDestroySpeed(event.getLevel(), event.getPos()) <= 0)
			return;
		Stamina.fatigue(player, 2F * minefantasy.mfr.config.MFRConfig.getF(minefantasy.mfr.config.MFRConfig.STAMINA_MINING)
				* Stamina.getDecayModifier(player, true, true), 20F);
		if (!Stamina.isAny(player))
			player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
	}

	/** A good night's sleep (1.12.2 onWakeUp) */
	@SubscribeEvent
	public static void onWake(PlayerWakeUpEvent event)
	{
		if (!event.getEntity().level().isClientSide)
			Stamina.refill(event.getEntity());
	}

	/**
	 * Tired archers draw weaker (1.12.2 onArrowLoose; it multiplied by (int) 0.85, which made every exhausted shot a
	 * dud)
	 */
	@SubscribeEvent
	public static void onArrowLoose(ArrowLooseEvent event)
	{
		Player player = event.getEntity();
		if (Stamina.affects(player) && !Stamina.isAny(player))
			event.setCharge((int) (event.getCharge() * minefantasy.mfr.config.MFRConfig.getF(minefantasy.mfr.config.MFRConfig.STAMINA_EXHAUSTED_DAMAGE_DEALT)));
	}

	/** No raising a weapon to parry while still reeling from the last one */
	@SubscribeEvent
	public static void onStartUsing(LivingEntityUseItemEvent.Start event)
	{
		if (event.getItem().getItem() instanceof WeaponItem && CombatEvents.getParryCooldown(event.getEntity()) > 0)
			event.setCanceled(true);
	}

	// ------------------------------------------------------------------ dodging

	/** What a dodge costs before load scaling: 15 back, 10 to the side, more in medium armour or with a shield */
	/**
	 * Base stamina cost of a dodge, before the decay modifiers, in 1.12.2's whole-number arithmetic
	 * (CombatMechanics.initDodge, R4-04): the base is rounded down, the shield cost added as a whole number, and the
	 * multiplied cost rounded down again.
	 */
	public static float getDodgeCost(Player player, int direction)
	{
		float bulk = minefantasy.mfr.armour.ArmourCalculator.getTotalBulk(player);
		int cost = (int) ((direction == 0 ? 15 : 10) * (bulk + 1));
		if (player.getOffhandItem().canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK))
			cost += (int) minefantasy.mfr.config.MFRConfig.getF(minefantasy.mfr.config.MFRConfig.STAMINA_DODGE_SHIELD_COST);
		cost *= minefantasy.mfr.config.MFRConfig.getF(minefantasy.mfr.config.MFRConfig.STAMINA_DODGE_COST);
		return cost;
	}

	/** Heavy armour can't dodge */
	public static boolean canDodge(Player player)
	{
		return minefantasy.mfr.armour.ArmourCalculator.getTotalBulk(player) <= 1F;
	}

	/** Server half of a dodge the client already made: pay for it (1.12.2 DodgeCommandPacket) */
	public static void onDodge(ServerPlayer player, int direction)
	{
		if (canDodge(player))
			Stamina.tryAbility(player, getDodgeCost(player, direction));
	}
}
