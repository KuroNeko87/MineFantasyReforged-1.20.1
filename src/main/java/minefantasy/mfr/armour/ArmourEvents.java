/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.armour;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * MFR armour at work: it takes its share of every blow, wears by what it took, keeps out fire and magic by its
 * metal, can make weak arrows glance off, and slows a heavily laden wearer (1.12.2 ISpecialArmor, TacticalManager
 * resistances and applyArmourWeight, CombatMechanics' arrow deflection).
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class ArmourEvents {

	private static final UUID WEIGHT_SPEED_UUID = UUID.fromString("c3b6e0b4-5a0c-4b8e-9f1e-5d2a7f3b8c61");
	private static final String DEFLECTED = "mfr_deflected";
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private ArmourEvents() {}

	/** What MFR armour leaves of a blow, and optionally wears the pieces for it */
	public static float reduce(LivingEntity target, DamageSource source, float damage, boolean wear)
	{
		float[] shares = new float[SLOTS.length];
		float total = 0F;
		for (int i = 0; i < SLOTS.length; i++)
		{
			ItemStack stack = target.getItemBySlot(SLOTS[i]);
			if (stack.getItem() instanceof MFRArmourItem item)
			{
				shares[i] = ArmourCalculator.getAbsorbRatio(target, stack, item, source);
				total += shares[i];
			}
		}
		if (total <= 0F)
			return damage;
		// Forge's ISpecialArmor scaled the shares down to the whole blow when they added up to more
		float scale = total > 1F ? 1F / total : 1F;
		if (wear)
		{
			for (int i = 0; i < SLOTS.length; i++)
			{
				float absorbed = damage * shares[i] * scale;
				if (absorbed > 0F)
					ArmourCalculator.wear(target, target.getItemBySlot(SLOTS[i]), SLOTS[i], (int) (Math.max(1F, absorbed) / 5F) + 1);
			}
		}
		return damage * (1F - Math.min(1F, total));
	}

	/** Fire and magic resistance of worn metal, as a damage multiplier (1.12.2 TacticalManager.getResistance) */
	public static float getResistance(LivingEntity target, DamageSource source)
	{
		boolean fire = source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.HOT_FLOOR);
		boolean magic = !fire && (source.is(DamageTypeTags.WITCH_RESISTANT_TO) || source.is(DamageTypes.WITHER));
		if (!fire && !magic)
			return 1F;
		float resistance = 100F;
		for (EquipmentSlot slot : SLOTS)
		{
			ItemStack stack = target.getItemBySlot(slot);
			if (stack.getItem() instanceof MFRArmourItem item)
				resistance -= (fire ? item.getFireResistance(stack) : item.getMagicResistance(stack)) * item.getSize();
		}
		return Math.max(0F, resistance / 100F);
	}

	/** After the combat pipeline (parries, power attacks) and before vanilla armour */
	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onHurt(LivingHurtEvent event)
	{
		LivingEntity target = event.getEntity();
		if (target.level().isClientSide)
			return;
		DamageSource source = event.getSource();
		float damage = event.getAmount() * getResistance(target, source);
		if (damage <= 0F && source.is(DamageTypeTags.IS_FIRE))
			target.clearFire();
		if (damage > 0F)
			damage = reduce(target, source, damage, true);
		event.setAmount(damage);
	}

	/**
	 * An arrow that the armour would bring down to half a heart or less glances off: it bounces away (1.12.2
	 * CombatMechanics.initAttack; there only resistances counted, which never brought an arrow that low)
	 */
	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onAttack(LivingAttackEvent event)
	{
		LivingEntity target = event.getEntity();
		DamageSource source = event.getSource();
		if (target.level().isClientSide || event.isCanceled() || !MFRConfig.get(MFRConfig.ARMOUR_DEFLECT_ARROWS))
			return;
		if (!(source.getDirectEntity() instanceof AbstractArrow arrow) || arrow.getPersistentData().getBoolean(DEFLECTED)
				|| source.is(DamageTypeTags.IS_FIRE))
			return;
		float damage = event.getAmount();
		float left = reduce(target, source, damage * getResistance(target, source), false);
		if (left < damage && left <= 0.5F)
		{
			arrow.getPersistentData().putBoolean(DEFLECTED, true);
			target.level().playSound(null, target.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.NEUTRAL, 1F, 0.5F);
			event.setCanceled(true);
		}
	}

	/** A walking step (FoodEvents tracks steps): very heavy armour clanks (1.12.2 ConfigClient "Armor Sounds") */
	public static void onStep(Player player)
	{
		if (MFRConfig.get(MFRConfig.ARMOUR_STEP_SOUND) && player.onGround() && ArmourCalculator.getWornWeight(player, false) >= 50F)
			player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.IRON_GOLEM_ATTACK,
					net.minecraft.sounds.SoundSource.PLAYERS, 1F, 1F);
	}

	/** Heavy loads slow you down, from 20 kg (1.12.2 applyArmourWeight) */
	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide || event.player.tickCount % 10 != 0)
			return;
		Player player = event.player;
		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null)
			return;
		float percent = player.isCreative() || player.isSpectator() || !MFRConfig.get(MFRConfig.ARMOUR_SLOWS) ? 100F
				: ArmourCalculator.getSpeedPercent(player);
		double amount = percent / 100.0 - 1.0;
		AttributeModifier current = speed.getModifier(WEIGHT_SPEED_UUID);
		if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-4)
			return;
		if (current != null)
			speed.removeModifier(WEIGHT_SPEED_UUID);
		if (amount < 0)
			speed.addTransientModifier(new AttributeModifier(WEIGHT_SPEED_UUID, "MFR armour weight", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
	}
}
