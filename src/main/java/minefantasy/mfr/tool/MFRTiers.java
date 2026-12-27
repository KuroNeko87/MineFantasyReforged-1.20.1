/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Tiers for the vanilla tool/sword constructors. For material tools they're only defaults: durability, speed,
 * damage and harvest level come from the item's materials (see {@link MaterialTools}). Nothing repairs in an anvil.
 */
public enum MFRTiers implements Tier {
	/** Forged tools and weapons (1.12.2 used Item.ToolMaterial.IRON as the base) */
	CUSTOM(2, 250, 6F, 2F, 14),
	/** Stone tools and weapons (1.12.2 BaseMaterial "stone") */
	STONE(0, 50, 2F, 0F, 0),
	/** Training weapons (1.12.2 Item.ToolMaterial.WOOD) */
	WOOD(0, 59, 2F, 0F, 15);

	private final int level;
	private final int uses;
	private final float speed;
	private final float damage;
	private final int enchantability;

	MFRTiers(int level, int uses, float speed, float damage, int enchantability)
	{
		this.level = level;
		this.uses = uses;
		this.speed = speed;
		this.damage = damage;
		this.enchantability = enchantability;
	}

	@Override
	public int getUses()
	{
		return uses;
	}

	@Override
	public float getSpeed()
	{
		return speed;
	}

	@Override
	public float getAttackDamageBonus()
	{
		return damage;
	}

	@Override
	public int getLevel()
	{
		return level;
	}

	@Override
	public int getEnchantmentValue()
	{
		return enchantability;
	}

	@Override
	public Ingredient getRepairIngredient()
	{
		return Ingredient.EMPTY;
	}
}
