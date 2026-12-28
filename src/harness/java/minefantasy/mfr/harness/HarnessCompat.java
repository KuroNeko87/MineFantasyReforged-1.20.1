/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - verification harness (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.harness;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.compat.common.Compat;
import minefantasy.mfr.compat.common.CompatConfig;
import minefantasy.mfr.tool.CrafterToolItem;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Optional-mod checks on a dedicated server running the release jar (V5, R8). On every server: which optional mods are
 * installed and active, then one check per supported integration. With the mod installed, the check looks inside that
 * mod for MineFantasy's data; without it, MineFantasy must leave its features switched off.
 * <ul>
 * <li>compat-farmersdelight: MineFantasy knives are in both knife tags and answer Farmer's Delight's knife actions
 * exactly when it is active; the progression replacements stay out of the recipe list while that option is off.</li>
 * <li>compat-lso: every MineFantasy file in Legendary Survival Overhaul's data folders was loaded by LSO's own loader
 * (its maps are read by reflection: LSO's classes are never compiled against).</li>
 * <li>compat-bettercombat: Better Combat returns weapon attributes for every MineFantasy weapon_attributes file.</li>
 * </ul>
 * Runs 40 ticks after the server started, after the mods' own start-up work.
 */
public final class HarnessCompat {

	private static final String MFR = MineFantasyReforged.MOD_ID;
	private static final int DELAY = 40;
	/** LSO folder (under legendarysurvivaloverhaul/) and the listener class holding what it loaded, keyed by file id */
	private static final Map<String, String> LSO_LISTENERS = new LinkedHashMap<>();

	static
	{
		String p = "sfiomn.legendarysurvivaloverhaul.common.listeners.";
		LSO_LISTENERS.put("temperature/blocks", p + "TemperatureBlockListener");
		LSO_LISTENERS.put("temperature/items", p + "TemperatureItemListener");
		LSO_LISTENERS.put("temperature/consumables", p + "TemperatureConsumableListener");
		LSO_LISTENERS.put("thirst/consumables", p + "ThirstConsumableListener");
		LSO_LISTENERS.put("body_damage/damage_sources", p + "BodyPartsDamageSourceListener");
	}

	private static MinecraftServer server;
	private static String serverId;
	private static int tick;

	private HarnessCompat() {}

	static void start(MinecraftServer started, String id)
	{
		server = started;
		serverId = id;
		MinecraftForge.EVENT_BUS.addListener(HarnessCompat::tick);
	}

	private static void tick(TickEvent.ServerTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END || tick > DELAY)
			return;
		if (++tick == DELAY)
			run();
	}

	private static void run()
	{
		for (Compat.Mod mod : Compat.Mod.values())
			HarnessLog.line("[mfr-compat] server " + serverId + " " + mod.modId() + " installed=" + mod.isLoaded() + " active=" + mod.isActive());
		guarded("compat-farmersdelight", HarnessCompat::farmersDelight);
		guarded("compat-lso", HarnessCompat::legendarySurvival);
		guarded("compat-bettercombat", HarnessCompat::betterCombat);
	}

	private interface Check {
		String run(List<String> problems) throws Exception;
	}

	private static void guarded(String id, Check check)
	{
		List<String> problems = new ArrayList<>();
		String summary;
		try
		{
			summary = check.run(problems);
		}
		catch (Throwable t)
		{
			problems.add("the check threw " + t);
			summary = "";
		}
		HarnessLog.check(id, problems, summary);
	}

	private static String farmersDelight(List<String> problems)
	{
		boolean active = Compat.Mod.FARMERS_DELIGHT.isActive();
		ToolAction knifeDig = ToolAction.get("knife_dig");
		ToolAction knifeHarvest = ToolAction.get("knife_harvest");
		java.util.Set<Item> knives = new java.util.HashSet<>();
		for (String tag : List.of("forge:tools/knives", "farmersdelight:tools/knives"))
		{
			List<Item> mfr = new ArrayList<>();
			boolean foreign = false;
			for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, new ResourceLocation(tag))))
			{
				ResourceLocation id = BuiltInRegistries.ITEM.getKey(holder.value());
				if (MFR.equals(id.getNamespace()))
					mfr.add(holder.value());
				else if ("farmersdelight".equals(id.getNamespace()))
					foreign = true;
			}
			if (mfr.size() < 4)
				problems.add("tag " + tag + " holds " + mfr.size() + " MineFantasy knives, expected 4");
			if (tag.startsWith("farmersdelight") && Compat.Mod.FARMERS_DELIGHT.isLoaded() && !foreign)
				problems.add("tag " + tag + " holds no Farmer's Delight knife: the two mods' tag files were not merged");
			for (Item item : mfr)
			{
				if (!(item instanceof CrafterToolItem))
					continue;
				knives.add(item);
				ItemStack stack = new ItemStack(item);
				if (stack.canPerformAction(knifeDig) != active || stack.canPerformAction(knifeHarvest) != active)
					problems.add(BuiltInRegistries.ITEM.getKey(item) + " answers the knife actions " + stack.canPerformAction(knifeDig)
							+ "/" + stack.canPerformAction(knifeHarvest) + " with Farmer's Delight " + (active ? "active" : "inactive"));
			}
		}
		boolean progression = active && CompatConfig.FD_PROGRESSION.get();
		int replacements = 0;
		for (Recipe<?> recipe : server.getRecipeManager().getRecipes())
			if (MFR.equals(recipe.getId().getNamespace()) && recipe.getId().getPath().startsWith("compat/farmersdelight/"))
				replacements++;
		if (!progression && replacements > 0)
			problems.add(replacements + " progression replacement recipes loaded while the progression option is off or the mod absent");
		if (progression && replacements == 0)
			problems.add("progression option on, but no replacement recipes loaded");
		if (!Compat.Mod.FARMERS_DELIGHT.isLoaded())
			return "not installed: knives in both tags, no knife actions, no replacement recipes";
		if (!BuiltInRegistries.ITEM.containsKey(new ResourceLocation("farmersdelight", "cutting_board")))
			problems.add("Farmer's Delight reported installed but farmersdelight:cutting_board is not registered");
		return "installed, " + (active ? "active" : "switched off") + ": knives in both tags with Farmer's Delight's own, knife actions on "
				+ knives.size() + " knives, " + replacements + " replacement recipes (progression " + (progression ? "on" : "off") + ")";
	}

	/** Our files under data/minefantasyreforged/<folder>/ as the ids the loaders key them by (path without folder and .json) */
	private static List<ResourceLocation> ownFiles(String folder)
	{
		List<ResourceLocation> ids = new ArrayList<>();
		for (ResourceLocation file : server.getResourceManager().listResources(folder, path -> path.getPath().endsWith(".json")).keySet())
			if (MFR.equals(file.getNamespace()))
			{
				String path = file.getPath();
				ids.add(new ResourceLocation(MFR, path.substring(folder.length() + 1, path.length() - ".json".length())));
			}
		return ids;
	}

	private static String legendarySurvival(List<String> problems) throws ReflectiveOperationException
	{
		if (!ModList.get().isLoaded("legendarysurvivaloverhaul"))
		{
			if (Compat.Mod.LEGENDARY_SURVIVAL.isActive())
				problems.add("reported active without the mod");
			return "not installed: inactive";
		}
		StringBuilder summary = new StringBuilder("installed:");
		for (Map.Entry<String, String> entry : LSO_LISTENERS.entrySet())
		{
			List<ResourceLocation> files = ownFiles("legendarysurvivaloverhaul/" + entry.getKey());
			if (files.isEmpty())
				problems.add("no MineFantasy files found in legendarysurvivaloverhaul/" + entry.getKey());
			Map<?, ?> loaded = staticMap(Class.forName(entry.getValue()));
			int missing = 0;
			for (ResourceLocation id : files)
				if (!loaded.containsKey(id))
				{
					if (missing++ < 3)
						problems.add("legendarysurvivaloverhaul/" + entry.getKey() + ": " + id + " was not loaded by LSO");
				}
			if (missing > 3)
				problems.add("legendarysurvivaloverhaul/" + entry.getKey() + ": " + (missing - 3) + " more not loaded");
			summary.append(' ').append(entry.getKey()).append(' ').append(files.size() - missing).append('/').append(files.size());
		}
		return summary.toString();
	}

	/** The one static Map field of an LSO listener (what its loader kept) */
	private static Map<?, ?> staticMap(Class<?> type) throws IllegalAccessException
	{
		Field found = null;
		for (Field field : type.getDeclaredFields())
			if (Modifier.isStatic(field.getModifiers()) && Map.class.isAssignableFrom(field.getType()))
			{
				if (found != null)
					throw new IllegalStateException(type.getSimpleName() + " has more than one static map");
				found = field;
			}
		if (found == null)
			throw new IllegalStateException(type.getSimpleName() + " has no static map");
		found.setAccessible(true);
		return (Map<?, ?>) found.get(null);
	}

	private static String betterCombat(List<String> problems) throws ReflectiveOperationException
	{
		List<ResourceLocation> files = ownFiles("weapon_attributes");
		if (files.isEmpty())
			problems.add("no MineFantasy weapon_attributes files found");
		if (!ModList.get().isLoaded("bettercombat"))
		{
			if (Compat.Mod.BETTER_COMBAT.isActive())
				problems.add("reported active without the mod");
			return "not installed: inactive (" + files.size() + " weapon_attributes files stay unused)";
		}
		Method attributes = Class.forName("net.bettercombat.logic.WeaponRegistry").getMethod("getAttributes", ItemStack.class);
		int found = 0;
		int missing = 0;
		for (ResourceLocation id : files)
		{
			Item item = BuiltInRegistries.ITEM.get(id);
			if (!BuiltInRegistries.ITEM.containsKey(id))
			{
				problems.add("weapon_attributes/" + id.getPath() + " names no registered item");
				continue;
			}
			if (attributes.invoke(null, new ItemStack(item)) != null)
				found++;
			else if (missing++ < 3)
				problems.add(id + " has no Better Combat attributes");
		}
		if (missing > 3)
			problems.add((missing - 3) + " more weapons without Better Combat attributes");
		return "installed: Better Combat attributes for " + found + "/" + files.size() + " MineFantasy weapons";
	}
}
