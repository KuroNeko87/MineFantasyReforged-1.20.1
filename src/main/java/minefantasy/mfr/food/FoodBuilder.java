/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import minefantasy.mfr.material.MFRRarity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/** Settings for an MFR food item, in the 1.12.2 chained-setter style (setFoodStats, setEatTime, setReturnItem...) */
public final class FoodBuilder {

	final int hunger;
	final float saturation;
	final boolean meat;
	int tier;
	float sugar;
	float carbs;
	float fats;
	float restore;
	int stackSize = 64;
	int useTime = 32;
	boolean alwaysEat;
	boolean checkRepeats;
	boolean curesPoison;
	MFRRarity rarity = MFRRarity.COMMON;
	@Nullable
	Supplier<? extends Item> returnItem;
	@Nullable
	Supplier<? extends Item> remainder;
	@Nullable
	Supplier<MobEffectInstance> effect;
	float effectChance;
	@Nullable
	String translationKey;

	public FoodBuilder(int hunger, float saturation, boolean meat)
	{
		this.hunger = hunger;
		this.saturation = saturation;
		this.meat = meat;
	}

	/** Grades from 0 to 1, multiplied by the tier (1.12.2 setFoodStats) */
	public FoodBuilder stats(int tier, float sugar, float carbs, float fats)
	{
		this.tier = tier;
		this.sugar = sugar;
		this.carbs = carbs;
		this.fats = fats;
		return this;
	}

	public FoodBuilder restore(float stamina)
	{
		restore = stamina;
		return this;
	}

	public FoodBuilder stack(int size)
	{
		stackSize = size;
		return this;
	}

	/** Eating time in ticks (vanilla is 32) */
	public FoodBuilder eatTime(int ticks)
	{
		useTime = ticks;
		return this;
	}

	public FoodBuilder alwaysEdible()
	{
		alwaysEat = true;
		return this;
	}

	public FoodBuilder repeatPenalty()
	{
		checkRepeats = true;
		return this;
	}

	public FoodBuilder curesPoison()
	{
		curesPoison = true;
		return this;
	}

	public FoodBuilder rarity(MFRRarity value)
	{
		rarity = value;
		return this;
	}

	/** Left over after eating */
	public FoodBuilder returns(Supplier<? extends Item> item)
	{
		returnItem = item;
		return this;
	}

	/** Left over when used in crafting */
	public FoodBuilder remainder(Supplier<? extends Item> item)
	{
		remainder = item;
		return this;
	}

	public FoodBuilder effect(Supplier<MobEffectInstance> value, float chance)
	{
		effect = value;
		effectChance = chance;
		return this;
	}

	public FoodBuilder lang(String key)
	{
		translationKey = key;
		return this;
	}

	public Item.Properties properties()
	{
		FoodProperties.Builder food = new FoodProperties.Builder().nutrition(hunger).saturationMod(saturation);
		if (meat)
			food.meat();
		if (alwaysEat)
			food.alwaysEat();
		if (effect != null)
			food.effect(effect, effectChance);
		Item.Properties properties = new Item.Properties().food(food.build()).stacksTo(stackSize);
		if (remainder != null)
			properties.craftRemainder(remainder.get());
		return properties;
	}

	/** The config isn't loaded when items register, so the stats are worked out when first needed */
	public Supplier<FoodStats> statsSupplier()
	{
		int t = tier;
		float s = sugar;
		float c = carbs;
		float f = fats;
		float r = restore;
		return new Supplier<>() {
			private FoodStats cached;

			@Override
			public FoodStats get()
			{
				if (cached == null)
				{
					FoodStats value = t > 0 ? FoodStats.of(t, s, c, f, 10F) : FoodStats.NONE;
					cached = r > 0 ? value.withRestore(r) : value;
				}
				return cached;
			}
		};
	}
}
