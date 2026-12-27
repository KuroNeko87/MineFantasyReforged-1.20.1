/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.stamina;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.weapon.WeaponItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;

/**
 * A player's stamina (1.12.2 StaminaBar and StaminaMechanics). Kept in the player's persistent data on the server
 * and mirrored to their client ({@link ClientStamina}). Creative players and other entities have unlimited stamina.
 */
public final class Stamina {

	public static final String TAG = "mfr_stamina";
	private static final String VALUE = "value";
	private static final String BONUS = "bonus";
	private static final String BONUS_TICKS = "bonus_ticks";
	private static final String REGEN_BONUS = "regen_bonus";
	private static final String REGEN_TICKS = "regen_ticks";
	private static final String IDLE = "idle";
	private static final String FLASH = "flash";

	private Stamina() {}

	public static boolean isEnabled()
	{
		return MFRConfig.get(MFRConfig.STAMINA_ENABLED);
	}

	/** Survival players only (1.12.2 doesAffectEntity with restrictSystem) */
	public static boolean affects(Entity entity)
	{
		return isEnabled() && entity instanceof Player player && !player.isCreative() && !player.isSpectator();
	}

	private static CompoundTag data(Player player)
	{
		CompoundTag persistent = player.getPersistentData();
		if (!persistent.contains(TAG))
		{
			CompoundTag tag = new CompoundTag();
			tag.putFloat(VALUE, getBaseMax(player));
			persistent.put(TAG, tag);
		}
		return persistent.getCompound(TAG);
	}

	// ------------------------------------------------------------------ values

	public static float getValue(Player player)
	{
		if (player.level().isClientSide)
			return ClientStamina.value;
		return data(player).getFloat(VALUE);
	}

	/** The config maximum, plus experience levels when that's on, less what fat costs (1.12.2 getBaseMaxStamina) */
	public static float getBaseMax(Player player)
	{
		float max = MFRConfig.getF(MFRConfig.STAMINA_MAX);
		if (MFRConfig.get(MFRConfig.STAMINA_LEVEL_UP))
			max += player.experienceLevel * MFRConfig.getF(MFRConfig.STAMINA_LEVEL_AMOUNT);
		return Math.max(1F, max - minefantasy.mfr.food.FoodData.getStaminaPenalty(player));
	}

	public static float getBonus(Player player)
	{
		if (player.level().isClientSide)
			return ClientStamina.bonus;
		return data(player).getFloat(BONUS);
	}

	public static float getMax(Player player)
	{
		if (player.level().isClientSide)
			return ClientStamina.max;
		return getBaseMax(player) + getBonus(player);
	}

	public static float getFraction(Player player)
	{
		float max = getMax(player);
		return max > 0 ? getValue(player) / max : 0F;
	}

	public static void setValue(Player player, float value)
	{
		data(player).putFloat(VALUE, Math.max(0F, Math.min(getMax(player), value)));
	}

	/** A powered cogwork suit does the work: nothing drains its wearer (1.12.2 modifyStaminaValue) */
	public static void modify(Player player, float amount)
	{
		if (amount < 0F && minefantasy.mfr.cogwork.PowerArmour.isPowered(player))
			return;
		setValue(player, getValue(player) + amount);
	}

	public static void refill(Player player)
	{
		setValue(player, getMax(player));
	}

	public static float getIdle(Player player)
	{
		return data(player).getFloat(IDLE);
	}

	public static void setIdle(Player player, float ticks)
	{
		data(player).putFloat(IDLE, ticks);
	}

	public static float getFlash(Player player)
	{
		if (player.level().isClientSide)
			return ClientStamina.flash;
		return data(player).getFloat(FLASH);
	}

	/** Flashes the bar when something wants more stamina than there is */
	public static void flash(Player player)
	{
		if (!player.level().isClientSide)
			data(player).putFloat(FLASH, 40F);
	}

	/** A temporary boost to max stamina (1.12.2 buffStamina; food and potions use it from M6) */
	public static void buff(Player player, float amount, int seconds)
	{
		if (!isEnabled() || amount < getBonus(player))
			return;
		data(player).putFloat(BONUS, amount);
		data(player).putInt(BONUS_TICKS, seconds * 20);
	}

	/** A temporary boost to regeneration, in points per second (1.12.2 buffStaminaRegen) */
	public static void buffRegen(Player player, float amount, int seconds)
	{
		CompoundTag data = data(player);
		if (!isEnabled() || amount < data.getFloat(REGEN_BONUS) || seconds * 20 < data.getInt(REGEN_TICKS))
			return;
		data.putFloat(REGEN_BONUS, amount);
		data.putInt(REGEN_TICKS, seconds * 20);
	}

	public static boolean isAvailable(Player player, float points, boolean flashIfNot)
	{
		if (!affects(player) || getValue(player) >= points || minefantasy.mfr.cogwork.PowerArmour.isPowered(player))
			return true;
		if (flashIfNot)
			flash(player);
		return false;
	}

	public static boolean isAny(LivingEntity entity)
	{
		return !(entity instanceof Player player) || isAvailable(player, 1F, false);
	}

	/** At least this fraction of the maximum (1.12.2 isPercentStamAvailable, canAcceptCost) */
	public static boolean hasFraction(LivingEntity entity, float fraction)
	{
		return !(entity instanceof Player player) || isAvailable(player, getMax(player) * fraction, true);
	}

	// ------------------------------------------------------------------ spending

	/**
	 * Spends stamina on an ability if there's enough, scaled by how tiring the player's load is (1.12.2
	 * tryPerformAbility). Entities stamina doesn't affect can always perform it.
	 */
	public static boolean tryAbility(LivingEntity user, float points, boolean flash, boolean countArmour, boolean countWeapon, boolean take)
	{
		if (!(user instanceof Player player) || !affects(player))
			return true;
		points *= getDecayModifier(player, countArmour, countWeapon);
		if (!isAvailable(player, points, flash))
			return false;
		if (take && !player.level().isClientSide)
			fatigue(player, points, 50F);
		return true;
	}

	public static boolean tryAbility(LivingEntity user, float points)
	{
		return tryAbility(user, points, true, true, true, true);
	}

	/** Takes points and pauses regeneration (1.12.2 applyFatigue) */
	public static void fatigue(LivingEntity user, float points, float pause)
	{
		if (!(user instanceof Player player) || !affects(player) || player.level().isClientSide)
			return;
		if (getValue(player) > 0)
			modify(player, -points);
		setIdle(player, pause * MFRConfig.getF(MFRConfig.STAMINA_IDLE));
	}

	public static void fatigue(LivingEntity user, float points)
	{
		fatigue(user, points, 50F);
	}

	/** Scaled tiring work, e.g. each extra block a heavy tool breaks (1.12.2 tirePlayer) */
	public static void tire(Player player, float points)
	{
		if (!affects(player) || player.level().isClientSide)
			return;
		modify(player, -getDecayModifier(player, true, true) * points);
		setIdle(player, getIdle(player) + 5F * points);
	}

	// ------------------------------------------------------------------ modifiers

	/**
	 * How tiring everything is: the config, difficulty, the fitness skill, the held weapon's weight and kind, and the
	 * weight of worn armour (1.12.2 getBaseDecayModifier)
	 */
	public static float getDecayModifier(Player player, boolean countArmour, boolean countHeld)
	{
		float value = getDifficultyDecay(player.level());
		if (GridRecipe.knowsResearch(player, "fitness"))
			value *= 0.75F;
		if (countHeld && player.getMainHandItem().getItem() instanceof WeaponItem weapon)
			value *= weapon.getDecayModifier(player.getMainHandItem());
		if (countArmour)
		{
			float armour = 1F + ArmourLoad.getDecayModifier(player);
			float mass = ArmourLoad.getWeight(player) - ArmourLoad.ENCUMBRANCE_MIN;
			if (mass > 0)
				armour += (mass + ArmourLoad.ENCUMBRANCE_MIN) / ArmourLoad.ENCUMBRANCE_MAX;
			value *= armour;
		}
		return value;
	}

	private static float getDifficultyDecay(Level level)
	{
		float value = MFRConfig.getF(MFRConfig.STAMINA_DECAY) * 0.5F;
		if (MFRConfig.get(MFRConfig.STAMINA_SCALE_DIFFICULTY))
			value += 0.25F * (level.getDifficulty().getId() - 2);
		return value;
	}

	/** How fast it comes back: weapon, armour weight (less with armour pro), sneaking (1.12.2 getBaseRegenModifier) */
	public static float getRegenModifier(Player player)
	{
		float value = MFRConfig.getF(MFRConfig.STAMINA_REGEN) * 1.5F * (5F / 3F);
		if (player.getMainHandItem().getItem() instanceof WeaponItem weapon)
			value *= weapon.getRegenModifier(player);
		float armourMod = 1F + ArmourLoad.getRegenModifier(player);
		float weight = ArmourLoad.getWeight(player);
		if (weight > 0)
		{
			float pro = GridRecipe.knowsResearch(player, "armour_pro") ? 0.5F : 1F;
			value /= 1F + (ArmourLoad.ENCUMBRANCE_MIN + weight) / (ArmourLoad.ENCUMBRANCE_MAX / 2F) * pro * 0.5F;
		}
		value *= armourMod;
		if (player.isShiftKeyDown())
			value *= 1.5F;
		return value;
	}

	/** Badly hurt players catch their breath sooner (1.12.2 getIdleRate's adrenaline) */
	public static float getIdleRate(Player player)
	{
		float value = MFRConfig.getF(MFRConfig.STAMINA_IDLE);
		if (player.getHealth() <= 4F)
			value *= 0.2F;
		return value;
	}

	/** What a hit costs: MFR weapons by type and weight, other swords 5, tools 10 (1.12.2 getWeaponModifier) */
	public static float getHitCost(Player player)
	{
		ItemStack weapon = player.getMainHandItem();
		if (weapon.isEmpty())
			return 0F;
		float value = 2F;
		if (weapon.getItem() instanceof WeaponItem item)
			value = item.getStaminaDrainOnHit(weapon);
		else if (weapon.getItem() instanceof SwordItem)
			value = 5F;
		// 1.12.2 charged 10 for ItemTool (pickaxe, axe, shovel); a hoe wasn't an ItemTool there and cost 2. In 1.20.1
		// HoeItem is a DiggerItem, so it is left out explicitly (R4-09)
		else if (weapon.getItem() instanceof DiggerItem && !(weapon.getItem() instanceof net.minecraft.world.item.HoeItem))
			value = 10F;
		return value * MFRConfig.getF(MFRConfig.STAMINA_WEAPON) * getDecayModifier(player, true, true);
	}

	// ------------------------------------------------------------------ ticking (server)

	/** Drains for sprinting and bows, regenerates when rested, penalises an empty bar (1.12.2 StaminaMechanics.tickEntity) */
	static void tick(Player player)
	{
		CompoundTag data = data(player);
		float value = data.getFloat(VALUE);
		float max = getMax(player);
		float decay = getConstantDecay(player);
		if (decay > 0)
		{
			if (value > 0)
				modify(player, -decay);
			setIdle(player, 60F * getIdleRate(player));
		}
		else
		{
			if (getIdle(player) <= 0 && value < max && !isUnderwater(player))
			{
				float regen = max / 20F / MFRConfig.getF(MFRConfig.STAMINA_REGEN_SECONDS);
				if (player.getHealth() <= 2F)
					regen *= 1.5F;
				modify(player, regen * getRegenModifier(player));
			}
			float bonus = data.getFloat(REGEN_BONUS);
			if (player.hasEffect(MobEffects.REGENERATION))
				bonus += (player.getEffect(MobEffects.REGENERATION).getAmplifier() + 1) * 2.5F;
			if (bonus > 0 && getValue(player) < max)
				modify(player, bonus / 20F);
		}
		if (getValue(player) <= 0)
		{
			if (MFRConfig.get(MFRConfig.STAMINA_AFFECT_SPEED))
				player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40));
			player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.HUNGER, 40));
			if (isUnderwater(player) && player.getAirSupply() > -20 && player.tickCount % 20 == 0)
				player.setAirSupply(player.getAirSupply() - 1);
		}
		if (getIdle(player) > 0)
			setIdle(player, getIdle(player) - 1);
		if (data.getFloat(FLASH) > 0)
			data.putFloat(FLASH, data.getFloat(FLASH) - 1);
		int bonusTicks = data.getInt(BONUS_TICKS);
		if (bonusTicks > 0 && --bonusTicks <= 0)
		{
			data.putFloat(BONUS, 0F);
			setValue(player, getValue(player));
		}
		data.putInt(BONUS_TICKS, bonusTicks);
		int regenTicks = data.getInt(REGEN_TICKS);
		if (regenTicks > 0 && --regenTicks <= 0)
			data.putFloat(REGEN_BONUS, 0F);
		data.putInt(REGEN_TICKS, regenTicks);
	}

	private static boolean isUnderwater(Player player)
	{
		return player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) && !player.hasEffect(MobEffects.WATER_BREATHING);
	}

	/** Sprinting (counting armour) and drawing a bow (1.12.2 getConstantDecay) */
	private static float getConstantDecay(Player player)
	{
		float value = 0F;
		boolean countArmour = false;
		if (player.isSprinting() && !player.isPassenger())
		{
			countArmour = true;
			value += 5F / 60F * MFRConfig.getF(MFRConfig.STAMINA_SPRINT);
		}
		if (player.isUsingItem() && player.getUseItem().getUseAnimation() == net.minecraft.world.item.UseAnim.BOW)
			value += MFRConfig.getF(MFRConfig.STAMINA_MAX) / 20F / 30F * MFRConfig.getF(MFRConfig.STAMINA_BOW);
		return value * getDecayModifier(player, countArmour, true);
	}

	/** A jump: 2, sprinting 3 (1.12.2 onJump) */
	static void onJump(Player player)
	{
		float cost = (player.isSprinting() ? 3F : 2F) * getDecayModifier(player, true, false);
		if (getValue(player) > 0)
			modify(player, -cost);
		setIdle(player, 40F * getIdleRate(player));
	}

	/** A landed hit (1.12.2 StaminaMechanics.onAttack) */
	public static void onHit(Player player, float highGround)
	{
		if (!affects(player))
			return;
		if (getValue(player) > 0)
			modify(player, -getHitCost(player) * highGround);
		setIdle(player, 50F * getIdleRate(player));
	}
}
