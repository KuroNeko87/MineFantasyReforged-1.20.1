/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.armour;

import minefantasy.mfr.material.MFRRarity;

/**
 * The fixed materials of leather armour and the apron (1.12.2 BaseMaterial, LeatherArmourListMFR): uses, armour
 * rating, enchantability and weight factor. Metal armour takes these from its custom material instead.
 */
public enum LeatherArmour {
	HIDE("hide", ArmourDesign.LEATHER, 100, 1.5F, 0, 1.0F),
	ROUGH_LEATHER("rough_leather", ArmourDesign.LEATHER, 150, 1.5F, 1, 1.0F),
	STRONG_LEATHER("strong_leather", ArmourDesign.LEATHER, 250, 2.0F, 1, 1.0F),
	PADDED("padded", ArmourDesign.PADDING, 200, 2.0F, 0, 1.0F),
	STUD_LEATHER("stud_leather", ArmourDesign.LEATHER, 500, 2.5F, 5, 1.2F),
	APRON("leatherapron", ArmourDesign.CLOTH, 100, 1.5F, 0, 0.5F);

	private final String texture;
	private final ArmourDesign design;
	private final int durability;
	private final float rating;
	private final int enchantability;
	private final float weight;

	LeatherArmour(String texture, ArmourDesign design, int durability, float rating, int enchantability, float weight)
	{
		this.texture = texture;
		this.design = design;
		this.durability = durability;
		this.rating = rating;
		this.enchantability = enchantability;
		this.weight = weight;
	}

	/** File name start of the worn textures, e.g. hide_layer_1 */
	public String getTexture()
	{
		return texture;
	}

	public ArmourDesign getDesign()
	{
		return design;
	}

	public int getDurability()
	{
		return durability;
	}

	public float getRating()
	{
		return rating;
	}

	public int getEnchantability()
	{
		return enchantability;
	}

	public float getWeight()
	{
		return weight;
	}

	public MFRRarity getRarity()
	{
		return MFRRarity.COMMON;
	}
}
