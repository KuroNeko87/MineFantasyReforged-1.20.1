/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.material;

import com.google.gson.JsonElement;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;

/**
 * A metal, wood or leather material (1.12.2 registry.material.CustomMaterial + MetalMaterial + WoodMaterial).
 * Items carry the material name in NBT, see {@link MaterialHelper}.
 */
public class CustomMaterial {

	private static final int[] FLAME_RESIST = {100, 300};

	private final String name;
	private final CustomMaterialType type;
	/** JSON of the ingredient (an ingot, a plank...). Parsed lazily: items don't exist yet when materials load */
	@Nullable
	private final JsonElement ingredientJson;
	@Nullable
	private Ingredient ingredient;

	private final int colour;
	/** Base threshold for armour rating */
	private final float hardness;
	/** Durability modifier (100 uses per point) */
	private final float durability;
	/** Bow power; >1 weakens blunt protection, <1 weakens piercing protection */
	private final float flexibility;
	/** Efficiency and damage */
	private final float sharpness;
	/** Resistance to fire and corrosion */
	private final float resistance;
	/** Weight in kg per unit */
	private final float density;
	private final int tier;
	private final MFRRarity rarity;
	private final int enchantability;
	private final int crafterTier;
	private final int crafterAnvilTier;
	private final float craftTimeModifier;
	/** -1 for materials that can't be heated (wood, leather) */
	private final int meltingPoint;
	/** cutting, blunt, piercing */
	private final float[] armourProtection;
	private final boolean unbreakable;

	public CustomMaterial(String name, CustomMaterialType type, @Nullable JsonElement ingredientJson, int colour,
			float hardness, float durability, float flexibility, float sharpness, float resistance, float density,
			int tier, MFRRarity rarity, int enchantability, int crafterTier, int crafterAnvilTier,
			float craftTimeModifier, int meltingPoint, float[] armourProtection, boolean unbreakable)
	{
		this.name = name.toLowerCase();
		this.type = type;
		this.ingredientJson = ingredientJson;
		this.colour = colour;
		this.hardness = hardness;
		this.durability = durability;
		this.flexibility = flexibility;
		this.sharpness = sharpness;
		this.resistance = resistance;
		this.density = density;
		this.tier = tier;
		this.rarity = rarity;
		this.enchantability = enchantability;
		this.crafterTier = crafterTier;
		this.crafterAnvilTier = crafterAnvilTier;
		this.craftTimeModifier = craftTimeModifier;
		this.meltingPoint = meltingPoint;
		this.armourProtection = armourProtection;
		this.unbreakable = unbreakable;
	}

	public String getName()
	{
		return name;
	}

	public CustomMaterialType getType()
	{
		return type;
	}

	/** The item this material is made from (ingot, plank, leather). EMPTY until items are registered */
	public Ingredient getIngredient()
	{
		if (ingredient == null)
		{
			if (ingredientJson == null || ingredientJson.isJsonNull())
				ingredient = Ingredient.EMPTY;
			else
			{
				try
				{
					ingredient = Ingredient.fromJson(ingredientJson);
				}
				catch (Exception e)
				{
					MineFantasyReforged.LOG.error("Invalid ingredient for material {}: {}", name, e.getMessage());
					ingredient = Ingredient.EMPTY;
				}
			}
		}
		return ingredient;
	}

	/** The ingredient as defined (sent to clients with the material table) */
	@Nullable
	JsonElement getIngredientJson()
	{
		return ingredientJson;
	}

	/** Tags are rebound on datapack reload, so a cached ingredient has to be thrown away */
	void invalidateIngredient()
	{
		ingredient = null;
	}

	public boolean isMadeFrom(ItemStack stack)
	{
		return !stack.isEmpty() && getIngredient().test(stack);
	}

	public int getColour()
	{
		return colour;
	}

	public float getHardness()
	{
		return hardness;
	}

	public float getDurability()
	{
		return durability;
	}

	public float getFlexibility()
	{
		return flexibility;
	}

	public float getSharpness()
	{
		return sharpness;
	}

	public float getResistance()
	{
		return resistance;
	}

	public float getDensity()
	{
		return density;
	}

	public int getTier()
	{
		return tier;
	}

	public MFRRarity getRarity()
	{
		return rarity;
	}

	public int getEnchantability()
	{
		return enchantability;
	}

	public int getCrafterTier()
	{
		return crafterTier;
	}

	public int getCrafterAnvilTier()
	{
		return crafterAnvilTier;
	}

	public float getCraftTimeModifier()
	{
		return craftTimeModifier;
	}

	public int getMeltingPoint()
	{
		return meltingPoint;
	}

	public float getArmourProtection(int id)
	{
		return armourProtection[id];
	}

	public boolean isUnbreakable()
	{
		return unbreakable;
	}

	public boolean isHeatable()
	{
		return type == CustomMaterialType.METAL_MATERIAL && meltingPoint > 0;
	}

	/** workable, unstable and max temperature, as in 1.12.2 */
	public int[] getHeatableStats()
	{
		return new int[] {meltingPoint, (int) (meltingPoint * 1.5F), meltingPoint * 2};
	}

	public float getFireResistance()
	{
		if (meltingPoint > FLAME_RESIST[0])
		{
			float max = FLAME_RESIST[1] - FLAME_RESIST[0];
			float heat = meltingPoint - FLAME_RESIST[0];
			return Math.min(100, (int) (heat / max * 100F));
		}
		return 0F;
	}

	/** "Tier 3 Metal" (wood and leather show their tier, metals their crafting tier, as in 1.12.2) */
	public Component getMaterialString()
	{
		int shownTier = type == CustomMaterialType.METAL_MATERIAL ? crafterTier : tier;
		return Component.translatable("materialtype." + type.getName() + ".name", shownTier);
	}

	public String getTranslationKey()
	{
		return "material." + name + ".name";
	}

	@Override
	public String toString()
	{
		return "CustomMaterial[" + name + "]";
	}
}
