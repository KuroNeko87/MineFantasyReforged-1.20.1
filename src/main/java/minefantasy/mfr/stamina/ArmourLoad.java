/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.stamina;

import minefantasy.mfr.armour.ArmourCalculator;
import net.minecraft.world.entity.LivingEntity;

/**
 * Worn armour's weight and bulk (1.12.2 ArmourCalculator.getTotalWeightOfWorn, getTotalBulk), which make stamina
 * drain faster and come back slower, dodges cost more and parries worse; see {@link ArmourCalculator}.
 */
public final class ArmourLoad {

	/** 1.12.2 encumberanceArray: weight starts to count above 10 and a full load is 40 */
	public static final float ENCUMBRANCE_MIN = ArmourCalculator.ENCUMBRANCE_MIN;
	public static final float ENCUMBRANCE_MAX = ArmourCalculator.ENCUMBRANCE_MAX;

	private ArmourLoad() {}

	public static float getWeight(LivingEntity entity)
	{
		return ArmourCalculator.getWornWeight(entity, false);
	}

	/** 0 for none or light armour, 1 medium, 2 heavy */
	public static float getBulk(LivingEntity entity)
	{
		return ArmourCalculator.getBulk(entity);
	}

	/** Extra stamina drain from worn pieces (1.12.2 IWornStaminaItem.getDecayModifier; only cogwork armour had one) */
	public static float getDecayModifier(LivingEntity entity)
	{
		return 0F;
	}

	/** Extra regen from worn MFR armour pieces (1.12.2 IWornStaminaItem.getRegenModifier) */
	public static float getRegenModifier(LivingEntity entity)
	{
		return 0F;
	}
}
