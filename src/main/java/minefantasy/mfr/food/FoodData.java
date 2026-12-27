/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.stamina.ClientStamina;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * A player's eating state (1.12.2 ItemFoodMFR's stored variables): fat built up from fatty food (it burns off as you
 * move and costs max stamina past the threshold), the delay before the next MFR meal, and how often in a row the same
 * snack was eaten. Kept in the player's persistent data; fat and the delay are sent with the stamina bar.
 */
public final class FoodData {

	public static final String TAG = "mfr_food";
	private static final String FAT = "fat";
	private static final String EAT_DELAY = "eat_delay";
	private static final String LAST_FOOD = "last_food";
	private static final String REPEATS = "repeats";

	private FoodData() {}

	private static CompoundTag data(Player player)
	{
		CompoundTag persistent = player.getPersistentData();
		if (!persistent.contains(TAG))
			persistent.put(TAG, new CompoundTag());
		return persistent.getCompound(TAG);
	}

	// ------------------------------------------------------------------ fat

	public static float getFat(Player player)
	{
		return player.level().isClientSide ? ClientStamina.fat : data(player).getFloat(FAT);
	}

	public static void setFat(Player player, float grams)
	{
		data(player).putFloat(FAT, Math.max(0F, grams));
	}

	public static void addFat(Player player, float grams)
	{
		setFat(player, getFat(player) + grams);
	}

	/** Burning it off (1.12.2 decrementFatAccumulation) */
	public static void burnFat(Player player, float grams)
	{
		if (!player.level().isClientSide && getFat(player) > 0)
			setFat(player, getFat(player) - grams);
	}

	/** Max stamina lost to fat: a tenth of it once past the threshold (1.12.2 PlayerTickHandler.onStep) */
	public static float getStaminaPenalty(Player player)
	{
		float fat = getFat(player);
		return fat > MFRConfig.get(MFRConfig.FOOD_FAT_THRESHOLD) ? fat / 10F : 0F;
	}

	// ------------------------------------------------------------------ eat delay

	public static float getEatDelay(Player player)
	{
		return player.level().isClientSide ? ClientStamina.eatDelay : data(player).getFloat(EAT_DELAY);
	}

	public static void setEatDelay(Player player, float ticks)
	{
		data(player).putFloat(EAT_DELAY, ticks);
	}

	static void tickEatDelay(Player player)
	{
		float delay = data(player).getFloat(EAT_DELAY);
		if (delay > 0)
			setEatDelay(player, delay - 1);
	}

	// ------------------------------------------------------------------ eating the same snack over and over

	/**
	 * Counts a meal; eating a flagged snack (berries) too many times in a row makes you sick: nausea, poison and
	 * hunger (1.12.2 repeated food penalty)
	 */
	public static void onEaten(Player player, ItemStack food, boolean checkRepeats)
	{
		if (player.level().isClientSide)
			return;
		CompoundTag data = data(player);
		ResourceLocation id = ForgeRegistries.ITEMS.getKey(food.getItem());
		String name = id != null ? id.toString() : "";
		if (!name.equals(data.getString(LAST_FOOD)))
		{
			data.putString(LAST_FOOD, name);
			data.putInt(REPEATS, 0);
			return;
		}
		if (!checkRepeats)
			return;
		int repeats = data.getInt(REPEATS);
		data.putInt(REPEATS, repeats + 1);
		if (repeats >= MFRConfig.get(MFRConfig.FOOD_REPEAT_LIMIT))
		{
			player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 1));
			player.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 900));
			player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 120, 120));
			if (repeats == MFRConfig.get(MFRConfig.FOOD_REPEAT_LIMIT))
				player.sendSystemMessage(Component.translatable("info.vomiting.message", food.getHoverName()));
		}
	}
}
