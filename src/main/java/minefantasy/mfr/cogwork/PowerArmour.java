/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.cogwork;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.init.MFREntities;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Wearing a cogwork suit (1.12.2 PowerArmour and its hooks in CombatMechanics): the suit takes blows for its
 * wearer, and a powered suit adds 3 to its wearer's punches.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class PowerArmour {

	private PowerArmour() {}

	public static CogworkEntity getSuit(Entity user)
	{
		return user.getVehicle() instanceof CogworkEntity suit ? suit : null;
	}

	public static boolean isWearing(Entity user)
	{
		return getSuit(user) != null;
	}

	public static boolean isPowered(Entity user)
	{
		CogworkEntity suit = getSuit(user);
		return suit != null && suit.isPowered();
	}

	/** Before worn armour: the suit's plating comes first */
	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void onHurt(LivingHurtEvent event)
	{
		LivingEntity victim = event.getEntity();
		DamageSource source = event.getSource();
		CogworkEntity suit = getSuit(victim);
		if (suit != null && !victim.level().isClientSide)
			event.setAmount(suit.absorb(victim, source, event.getAmount()));
		if (source.getEntity() instanceof Player attacker && source.getDirectEntity() == attacker && isPowered(attacker))
			event.setAmount(event.getAmount() + 3F);
	}

	@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
	public static final class Attributes {

		private Attributes() {}

		@SubscribeEvent
		public static void register(EntityAttributeCreationEvent event)
		{
			event.put(MFREntities.COGWORK.get(), CogworkEntity.createAttributes().build());
		}
	}
}
