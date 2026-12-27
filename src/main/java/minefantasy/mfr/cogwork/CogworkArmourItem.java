/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.cogwork;

import minefantasy.mfr.item.MaterialComponentItem;
import minefantasy.mfr.material.CustomMaterialType;
import net.minecraft.world.item.ItemStack;

/**
 * Cogwork plating (1.12.2 COGWORK_ARMOUR, an ItemMetalComponent of 30 units that can be damaged): forged from huge
 * plates and plates of one metal, bolted onto a suit under a frame holder. Taken off again it keeps the suit's wear.
 */
public class CogworkArmourItem extends MaterialComponentItem {

	public static final float UNITS = 30F;
	private static final int DURABILITY = 100;

	public CogworkArmourItem(Properties properties)
	{
		super(properties.durability(DURABILITY), CustomMaterialType.METAL_MATERIAL, UNITS);
	}

	/** How much of the plating is left, 0 to 1 */
	public static float getCondition(ItemStack stack)
	{
		return 1F - (float) stack.getDamageValue() / stack.getMaxDamage();
	}

	public ItemStack create(String material, float wear)
	{
		ItemStack stack = create(material, 1);
		stack.setDamageValue(Math.min(DURABILITY - 1, Math.round(wear * DURABILITY)));
		return stack;
	}

	@Override
	public boolean isValidRepairItem(ItemStack stack, ItemStack repair)
	{
		return false;
	}
}
