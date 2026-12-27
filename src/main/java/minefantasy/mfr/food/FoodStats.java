/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.stamina.Stamina;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.text.DecimalFormat;
import java.util.List;

/**
 * What a food does for stamina beyond hunger (1.12.2 ItemFoodMFR.setFoodStats, CustomFoodEntry). Graded by sugar
 * (restores stamina and speeds its regeneration), carbs (raise max stamina for hours) and fats (delay the next meal
 * and build up fat), each times the food's tier.
 *
 * @param restore          stamina restored at once
 * @param buff             extra max stamina
 * @param buffSeconds      how long the extra max lasts
 * @param regen            extra regeneration, points per second
 * @param regenSeconds     how long the extra regeneration lasts
 * @param eatDelay         ticks before you can eat MFR food again
 * @param fat              grams of fat put on
 */
public record FoodStats(float restore, float buff, int buffSeconds, float regen, int regenSeconds, float eatDelay, float fat) {

	public static final FoodStats NONE = new FoodStats(0F, 0F, 0, 0F, 0, 0F, 0F);
	private static final DecimalFormat FORMAT = new DecimalFormat("#.#");

	/**
	 * @param eatDelayFactor 1.12.2 MFR foods delayed by fats x 10 x the config, custom entries by fats x the config
	 */
	public static FoodStats of(int tier, float sugar, float carbs, float fats, float eatDelayFactor)
	{
		sugar *= tier;
		carbs *= tier;
		fats *= tier;
		float restore = 0F;
		float regen = 0F;
		int regenSeconds = 0;
		if (sugar > 0)
		{
			restore = (int) (sugar * 50F);
			regen = (int) sugar;
			regenSeconds = (int) (sugar / 30F * 60F);
		}
		float buff = 0F;
		int buffSeconds = 0;
		if (carbs > 0)
		{
			buff = 50F * carbs;
			buffSeconds = (int) (carbs * 3600F);
		}
		float eatDelay = 0F;
		float fat = 0F;
		if (fats > 0)
		{
			eatDelay = fats * MFRConfig.getF(MFRConfig.FOOD_EAT_DELAY) * eatDelayFactor;
			fat = fats * MFRConfig.getF(MFRConfig.FOOD_FAT);
		}
		return new FoodStats(restore, buff, buffSeconds, regen, regenSeconds, eatDelay, fat);
	}

	public FoodStats withRestore(float value)
	{
		return new FoodStats(value, buff, buffSeconds, regen, regenSeconds, eatDelay, fat);
	}

	public boolean hasEffect()
	{
		return restore > 0 || buff > 0 || regen > 0 || eatDelay > 0 || fat > 0;
	}

	/** On eating (1.12.2 onMFFoodEaten / onCustomFoodEaten) */
	public void apply(Player player)
	{
		if (player.level().isClientSide)
			return;
		if (Stamina.isEnabled())
		{
			if (restore > 0)
				Stamina.modify(player, restore);
			if (buffSeconds > 0)
				Stamina.buff(player, buff, buffSeconds);
			if (regenSeconds > 0)
				Stamina.buffRegen(player, regen, regenSeconds);
		}
		if (eatDelay > 0)
			FoodData.setEatDelay(player, eatDelay);
		if (fat > 0)
			FoodData.addFat(player, fat);
	}

	/** The "On Eaten:" lines (1.12.2 addInformation) */
	public void addTooltip(List<Component> tooltip)
	{
		if (!hasEffect())
			return;
		tooltip.add(Component.empty());
		tooltip.add(Component.translatable("food.stat.list.name").withStyle(ChatFormatting.WHITE));
		if (eatDelay > 0)
			tooltip.add(line("food.stat.eatDelay.name", FORMAT.format(eatDelay / 20F)));
		if (restore > 0)
			tooltip.add(line("food.stat.staminaPlus.name", String.valueOf((int) restore)));
		if (buff > 0)
		{
			if (buffSeconds > 3600)
				tooltip.add(line("food.stat.staminabuffHours.name", FORMAT.format(buff), FORMAT.format(buffSeconds / 3600F)));
			else if (buffSeconds > 60)
				tooltip.add(line("food.stat.staminabuffMinutes.name", FORMAT.format(buff), FORMAT.format(buffSeconds / 60F)));
			else
				tooltip.add(line("food.stat.staminabuffSeconds.name", FORMAT.format(buff), String.valueOf(buffSeconds)));
		}
		if (regen > 0)
		{
			if (regenSeconds > 60)
				tooltip.add(line("food.stat.staminabuffRegenMinutes.name", FORMAT.format(regen), FORMAT.format(regenSeconds / 60F)));
			else
				tooltip.add(line("food.stat.staminabuffRegenSeconds.name", FORMAT.format(regen), String.valueOf(regenSeconds)));
		}
		if (fat > 0)
			tooltip.add(line("food.stat.fatAccumulation.name", FORMAT.format(fat)));
	}

	private static Component line(String key, Object... args)
	{
		return Component.translatable(key, args).withStyle(ChatFormatting.GRAY);
	}
}
