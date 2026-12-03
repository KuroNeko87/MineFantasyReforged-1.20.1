/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.config.MFRConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

import java.util.Map;
import java.util.function.Supplier;

/**
 * {@code {"type": "minefantasyreforged:config", "option": "hardcore_ingots"}}: true when that common config option is on.
 * Replaces the 1.12.2 hcc* recipe conditions (wrap it in forge:not for the old "not" uses).
 */
public record ConfigCondition(String option) implements ICondition {

	public static final ResourceLocation ID = MineFantasyReforged.id("config");

	private static final Map<String, Supplier<ForgeConfigSpec.BooleanValue>> OPTIONS = Map.ofEntries(
			opt("hardcore_ingots", () -> MFRConfig.HARDCORE_INGOTS),
			opt("allow_stone_age", () -> MFRConfig.ALLOW_STONE_AGE),
			opt("prevent_furnace_food", () -> MFRConfig.PREVENT_FURNACE_FOOD),
			opt("prevent_furnace_ceramic", () -> MFRConfig.PREVENT_FURNACE_CERAMIC),
			opt("remove_books_craft", () -> MFRConfig.REMOVE_BOOKS_CRAFT),
			opt("remove_talismans_craft", () -> MFRConfig.REMOVE_TALISMANS_CRAFT),
			opt("remove_craft_bread", () -> MFRConfig.REMOVE_CRAFT_BREAD),
			opt("remove_craft_pumpkin_pie", () -> MFRConfig.REMOVE_CRAFT_PUMPKIN_PIE),
			opt("remove_craft_cake", () -> MFRConfig.REMOVE_CRAFT_CAKE),
			opt("remove_craft_flint_and_steel", () -> MFRConfig.REMOVE_CRAFT_FLINT_AND_STEEL),
			opt("remove_craft_bucket", () -> MFRConfig.REMOVE_CRAFT_BUCKET),
			opt("easy_research", () -> MFRConfig.EASY_RESEARCH),
			opt("fd_progression", () -> minefantasy.mfr.compat.common.CompatConfig.FD_PROGRESSION));

	private static Map.Entry<String, Supplier<ForgeConfigSpec.BooleanValue>> opt(String name, Supplier<ForgeConfigSpec.BooleanValue> value)
	{
		return Map.entry(name, value);
	}

	/** Looks an option up by name (knowledge pages use the same names); false for unknown options */
	public static boolean isEnabled(String option)
	{
		Supplier<ForgeConfigSpec.BooleanValue> value = OPTIONS.get(option);
		return value != null && MFRConfig.get(value.get());
	}

	@Override
	public ResourceLocation getID()
	{
		return ID;
	}

	@Override
	public boolean test(IContext context)
	{
		Supplier<ForgeConfigSpec.BooleanValue> value = OPTIONS.get(option);
		if (value == null)
		{
			MineFantasyReforged.LOG.warn("Unknown config option in recipe condition: {}", option);
			return false;
		}
		ForgeConfigSpec.BooleanValue config = value.get();
		return MFRConfig.COMMON_SPEC.isLoaded() ? config.get() : config.getDefault();
	}

	public static final class Serializer implements IConditionSerializer<ConfigCondition> {

		public static final Serializer INSTANCE = new Serializer();

		@Override
		public void write(JsonObject json, ConfigCondition value)
		{
			json.addProperty("option", value.option);
		}

		@Override
		public ConfigCondition read(JsonObject json)
		{
			return new ConfigCondition(GsonHelper.getAsString(json, "option"));
		}

		@Override
		public ResourceLocation getID()
		{
			return ID;
		}
	}
}
