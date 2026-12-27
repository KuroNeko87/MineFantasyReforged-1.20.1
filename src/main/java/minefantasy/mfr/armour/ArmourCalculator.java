/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.armour;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.tool.CrafterToolItem;
import minefantasy.mfr.tool.DigTool;
import minefantasy.mfr.tool.ForgedToolItem;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.weapon.WeaponItem;
import minefantasy.mfr.weapon.WeaponType;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;

import javax.annotation.Nullable;

/**
 * Armour maths (1.12.2 ArmourCalculator, ItemArmourBaseMFR.getProperties, Forge's ISpecialArmor): how much of a blow
 * each MFR piece takes, what a blow is made of (cutting, blunt, piercing), worn weight and bulk.
 * <p>
 * A piece's armour class is its rating, times its condition (worn below 80% it weakens, to a tenth at worst) and
 * quality, times how well its design takes this kind of blow, plus one; it takes 1 - 1/class of the blow (at most 99%),
 * times its share of the suit. The pieces' shares add up and can take the whole blow at most.
 */
public final class ArmourCalculator {

	/** Helmet, chest, legs, boots */
	private static final float[] SIZES = {0.2F, 0.3F, 0.3F, 0.2F};
	/** Worn weight starts to tire at 10 kg and fully at 40 (1.12.2 encumberanceArray) */
	public static final float ENCUMBRANCE_MIN = 10F;
	public static final float ENCUMBRANCE_MAX = 40F;
	/** Worn weight slows you from 20 kg, by 10% more each 20 kg (1.12.2 moveSpeedThresholdMin/Max, slowAmount) */
	public static final float SLOW_START = 20F;
	public static final float SLOW_RANGE = 20F;
	public static final float SLOW_AMOUNT = 10F;

	public static final int CUTTING = 0;
	public static final int BLUNT = 1;
	public static final int PIERCING = 2;

	private static final float[] CUT = {1F, 0F, 0F};
	private static final float[] BLUNT_ONLY = {0F, 1F, 0F};
	private static final float[] PIERCE = {0F, 0F, 1F};
	private static final float[] NEUTRAL = {1F, 1F, 1F};
	private static final float[] SPIDER = {20F, 10F, 80F};

	private static boolean applyingWear;

	private ArmourCalculator() {}

	public static float getSize(EquipmentSlot slot)
	{
		return switch (slot)
		{
			case HEAD -> SIZES[0];
			case CHEST -> SIZES[1];
			case LEGS -> SIZES[2];
			case FEET -> SIZES[3];
			default -> 0F;
		};
	}

	public static boolean advancedDamageTypes()
	{
		return MFRConfig.get(MFRConfig.ARMOUR_DAMAGE_TYPES);
	}

	static boolean isApplyingWear()
	{
		return applyingWear;
	}

	/** Wears a piece by MFR's rules; vanilla's own armour wear is ignored on MFR pieces */
	public static void wear(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, int amount)
	{
		applyingWear = true;
		try
		{
			stack.hurtAndBreak(amount, wearer, entity -> entity.broadcastBreakEvent(slot));
		}
		finally
		{
			applyingWear = false;
		}
	}

	// ------------------------------------------------------------------ damage types

	/**
	 * What a blow is made of: cutting, blunt, piercing (1.12.2 getRatioForSource). Null for fire, magic and hunger,
	 * which no armour trait applies to.
	 */
	@Nullable
	public static float[] getRatio(DamageSource source)
	{
		if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.WITCH_RESISTANT_TO) || source.is(DamageTypes.STARVE))
			return null;
		if (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypes.FALLING_ANVIL) || source.is(DamageTypes.FALLING_BLOCK))
			return BLUNT_ONLY;
		if (source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH) || source.is(DamageTypes.STALAGMITE)
				|| source.is(DamageTypes.FALLING_STALACTITE))
			return PIERCE;
		// a minotaur's horns mostly pierce (1.12.2 EntityMinotaur headbutt traits)
		if (source.is(minefantasy.mfr.mob.MobDamage.MINOTAUR_GORE))
			return new float[] {0F, 1F, 4F};
		Entity attacker = source.getEntity();
		Entity direct = source.getDirectEntity();
		if (attacker != null && direct != null)
		{
			if (attacker == direct && attacker instanceof LivingEntity living)
			{
				// an unarmed creature mapped by datapacks (R3-01); a held weapon decides otherwise
				if (living.getMainHandItem().isEmpty())
				{
					float[] creature = minefantasy.mfr.tool.ExternalTools.ratio(living);
					if (creature != null)
						return creature;
				}
				return getRatioForMelee(living, living.getMainHandItem());
			}
			if (direct instanceof minefantasy.mfr.archery.MFRArrowEntity arrow)
				return arrow.getDamageRatio();
			// projectiles and creatures mapped by datapacks (R3-01)
			float[] external = minefantasy.mfr.tool.ExternalTools.ratio(direct);
			if (external != null)
				return external;
			if (direct instanceof AbstractArrow)
				return PIERCE;
			return NEUTRAL;
		}
		return BLUNT_ONLY;
	}

	public static float[] getRatioForMelee(LivingEntity user, ItemStack weapon)
	{
		if (weapon.isEmpty())
			return user instanceof Spider ? SPIDER : BLUNT_ONLY;
		float[] ratio = getRatioForWeapon(user, weapon);
		return ratio != null ? ratio : NEUTRAL;
	}

	/** Weapons by type, tools by kind, vanilla ones by class; null for anything else (1.12.2 getRatioForWeapon) */
	@Nullable
	public static float[] getRatioForWeapon(@Nullable LivingEntity user, ItemStack weapon)
	{
		if (weapon.getItem() instanceof WeaponItem item)
			return item.getDamageRatio(weapon, user);
		if (weapon.getItem() instanceof ForgedToolItem tool)
			return getToolRatio(tool.getKind());
		if (weapon.getItem() instanceof minefantasy.mfr.archery.CrossbowItem crossbow)
			return crossbow.getDamageRatio(weapon);
		if (weapon.getItem() instanceof CrafterToolItem tool)
		{
			Tool type = tool.getToolType(weapon);
			return type == Tool.SAW || type == Tool.KNIFE || type == Tool.SHEARS ? CUT : BLUNT_ONLY;
		}
		// other mods' weapons mapped by datapacks come before the vanilla class defaults (R3-01)
		float[] external = minefantasy.mfr.tool.ExternalTools.ratio(weapon);
		if (external != null)
			return external;
		if (weapon.getItem() instanceof SwordItem)
			return CUT;
		if (weapon.getItem() instanceof AxeItem)
			return WeaponType.Stats.HEAVY_HACKING;
		if (weapon.getItem() instanceof PickaxeItem)
			return PIERCE;
		if (weapon.getItem() instanceof HoeItem || weapon.getItem() instanceof ShovelItem)
			return BLUNT_ONLY;
		return null;
	}

	private static float[] getToolRatio(DigTool kind)
	{
		return switch (kind)
		{
			case PICK, HEAVY_PICK, HANDPICK -> PIERCE;
			case AXE, LUMBER -> WeaponType.Stats.HEAVY_HACKING;
			case SCYTHE -> new float[] {1F, 0F, 2F};
			default -> BLUNT_ONLY;
		};
	}

	/**
	 * Added to the factor on the armour class: waraxes and battleaxes -0.1 (armour stops a tenth less), saws +0.5 (a poor
	 * weapon against armour) (1.12.2 getArmourPenetration)
	 */
	public static float getPenetration(DamageSource source)
	{
		Entity attacker = source.getEntity();
		if (source.getDirectEntity() instanceof minefantasy.mfr.archery.MFRArrowEntity arrow)
			return arrow.getPenetration();
		if (attacker instanceof LivingEntity living && attacker == source.getDirectEntity())
		{
			ItemStack weapon = living.getMainHandItem();
			if (weapon.getItem() instanceof WeaponItem item)
				return item.getPenetration();
			if (weapon.getItem() instanceof CrafterToolItem tool && tool.getToolType(weapon) == Tool.SAW)
				return 0.5F;
		}
		return 0F;
	}

	/** Scales an armour value by how the blow's make-up meets the armour's traits (1.12.2 modifyArmorClassForType) */
	public static float adjustForRatio(float value, float[] ratio, float[] traits, float penetration)
	{
		if (advancedDamageTypes())
		{
			float total = ratio[0] + ratio[1] + ratio[2];
			if (total > 0)
				value *= (ratio[0] * traits[0] + ratio[1] * traits[1] + ratio[2] * traits[2]) / total;
		}
		value *= 1F + penetration;
		return Math.max(value, 0F);
	}

	public static float adjustForSource(DamageSource source, float value, float[] traits)
	{
		float[] ratio = getRatio(source);
		return ratio == null ? value : adjustForRatio(value, ratio, traits, getPenetration(source));
	}

	// ------------------------------------------------------------------ armour class

	/** Inferior pieces are 20% worse, superior 20% better; worn below 80% they weaken (1.12.2 getArmourValueMod) */
	public static float applyCondition(ItemStack stack, float value)
	{
		if (stack.getTag() != null && stack.getTag().contains(minefantasy.mfr.tool.ToolHelper.INFERIOR_TAG))
			value *= stack.getTag().getBoolean(minefantasy.mfr.tool.ToolHelper.INFERIOR_TAG) ? 0.8F : 1.2F;
		if (stack.isDamageableItem() && stack.getMaxDamage() > 0)
		{
			float condition = 1F - (float) stack.getDamageValue() / stack.getMaxDamage();
			if (condition < 0.8F)
				value *= Math.max(0.1F, condition / 0.8F);
		}
		return value;
	}

	private static float[] traits(MFRArmourItem item, ItemStack stack)
	{
		return new float[] {item.getTrait(stack, CUTTING), item.getTrait(stack, BLUNT), item.getTrait(stack, PIERCING)};
	}

	/**
	 * The share of the blow this piece takes, before the suit total is capped (1.12.2 getProperties): fire on you gets
	 * through all but heavy suits a little, magic and anything that bypasses armour gets through entirely
	 */
	public static float getAbsorbRatio(LivingEntity wearer, ItemStack stack, MFRArmourItem item, DamageSource source)
	{
		float armourClass = applyCondition(stack, item.getProtection(stack));
		armourClass = adjustForSource(source, armourClass, traits(item, stack));
		if (source.is(DamageTypes.ON_FIRE))
			armourClass *= item.getSuitWeight() >= ENCUMBRANCE_MAX ? 0.1F : item.getSuitWeight() >= ENCUMBRANCE_MIN ? 0.05F : 0F;
		else if (source.is(DamageTypeTags.WITCH_RESISTANT_TO) || source.is(DamageTypeTags.BYPASSES_ARMOR))
			armourClass = 0F;
		armourClass *= item.getBaneModifier(stack, source.getEntity());
		float percent = Math.min(0.99F, 1F - 1F / (armourClass + 1F));
		return Math.max(0F, percent * item.getSize());
	}

	/**
	 * Display rating of a piece against one kind of blow, x100 in tooltips (1.12.2 getDamageReductionForDisplayPiece)
	 */
	public static float getDisplayRating(ItemStack stack, int type)
	{
		if (!(stack.getItem() instanceof MFRArmourItem item))
			return 0F;
		float rating = item.getProtection(stack) * item.getSize();
		if (advancedDamageTypes())
		{
			float[] ratio = new float[3];
			ratio[type] = 1F;
			rating = adjustForRatio(rating, ratio, traits(item, stack), 0F);
		}
		return applyCondition(stack, rating);
	}

	/** Armour bar points of an MFR piece, down as it wears (1.12.2 getArmorDisplay) */
	public static int getArmourBarPoints(ItemStack stack)
	{
		if (!(stack.getItem() instanceof MFRArmourItem) || stack.getMaxDamage() <= 0)
			return 0;
		float total = 0F;
		for (int type = 0; type < 3; type++)
			total += getDisplayRating(stack, type) * 100F;
		float remaining = stack.getMaxDamage() - stack.getDamageValue();
		return Math.round(total / 50F / stack.getMaxDamage() * remaining);
	}

	// ------------------------------------------------------------------ weight and bulk

	public static float getPieceWeight(ItemStack stack)
	{
		if (stack.isEmpty())
			return 0F;
		if (stack.getItem() instanceof MFRArmourItem item)
			return item.getPieceWeight(stack);
		ArmourWeights.Entry entry = ArmourWeights.get(stack);
		if (entry != null)
			return entry.weight();
		return stack.getItem() instanceof ArmorItem armour ? ArmourDesign.SOLID.getWeight() * getSize(armour.getEquipmentSlot()) : 0F;
	}

	/** kg of everything worn; for speed only what slows (1.12.2 getTotalWeightOfWorn) */
	public static float getWornWeight(LivingEntity entity, boolean forSpeed)
	{
		float weight = 0F;
		for (ItemStack stack : entity.getArmorSlots())
		{
			if (forSpeed && !slows(stack))
				continue;
			weight += getPieceWeight(stack);
		}
		return weight;
	}

	private static boolean slows(ItemStack stack)
	{
		if (stack.isEmpty())
			return false;
		if (stack.getItem() instanceof MFRArmourItem)
			return true;
		ArmourWeights.Entry entry = ArmourWeights.get(stack);
		return entry != null ? entry.slows() : stack.getItem() instanceof ArmorItem;
	}

	@Nullable
	public static ArmourDesign.WeightClass getWeightClass(ItemStack stack)
	{
		if (stack.isEmpty())
			return null;
		if (stack.getItem() instanceof MFRArmourItem item)
			return item.getWeightClass();
		ArmourWeights.Entry entry = ArmourWeights.get(stack);
		if (entry != null)
			return entry.weightClass();
		return stack.getItem() instanceof ArmorItem ? ArmourDesign.SOLID.getWeightClass() : null;
	}

	/** 0 in light armour, 1 in a full medium suit, 2 in a full heavy one (1.12.2 getEquipmentBulk) */
	public static float getBulk(LivingEntity entity)
	{
		float bulk = 0F;
		for (ItemStack stack : entity.getArmorSlots())
		{
			ArmourDesign.WeightClass weightClass = getWeightClass(stack);
			if (weightClass != null)
				bulk += weightClass.bulk();
		}
		return bulk / 4F;
	}

	/** Movement speed in percent from worn weight (1.12.2 getSpeedModForWeight, applyArmourWeight) */
	public static float getSpeedPercent(LivingEntity entity)
	{
		float mass = getWornWeight(entity, true) - SLOW_START;
		float speed = 100F;
		if (mass > 0)
			speed -= mass / SLOW_RANGE * SLOW_AMOUNT * MFRConfig.getF(MFRConfig.ARMOUR_SLOW_RATE);
		return Math.max(MFRConfig.getF(MFRConfig.ARMOUR_MIN_SPEED), speed);
	}

	/**
	 * 1.12.2 getTotalBulk: 5 while riding a cogwork suit, otherwise the worn armour's bulk. Used where 1.12.2 used it:
	 * dodging and parrying (R4-04).
	 */
	public static float getTotalBulk(LivingEntity entity)
	{
		return minefantasy.mfr.cogwork.PowerArmour.isWearing(entity) ? 5F : getBulk(entity);
	}

	/** Parrying in bulky armour is harder: half the arc in full heavy (1.12.2 getParryModifier) */
	public static float getParryModifier(LivingEntity entity)
	{
		return 1F / (getTotalBulk(entity) * 0.5F + 1F);
	}

	/** Plate adds up to 10 ticks to a parry's recovery, never under 5 (1.12.2 modifyParryCooldown) */
	public static int modifyParryCooldown(LivingEntity entity, int ticks)
	{
		return (int) Math.max(5, ticks + getTotalBulk(entity) * 5F);
	}
}
