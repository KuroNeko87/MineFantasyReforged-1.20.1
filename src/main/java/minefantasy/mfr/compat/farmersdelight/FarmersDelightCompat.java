/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.compat.farmersdelight;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.compat.common.Compat;
import minefantasy.mfr.compat.common.CompatConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Farmer's Delight (I3). Uses no Farmer's Delight classes: its knife tool actions are plain Forge ToolActions and its
 * block tag is just a tag id, so nothing here can fail when it isn't installed.
 * <ul>
 * <li>MineFantasy knives are FD knives through the tags {@code forge:tools/knives} (cutting board) and
 * {@code farmersdelight:tools/knives} (straw, slicing). With FD on, they also mine FD's knife blocks at tool speed
 * and answer FD's knife tool actions (CrafterToolItem).</li>
 * <li>Optional progression ([compat] farmersDelightProgression, off): a loaded recipe
 * {@code minefantasyreforged:compat/farmersdelight/<x>} replaces {@code farmersdelight:<x>}. The replacements are
 * anvil recipes, conditioned on the option, so with it off nothing of Farmer's Delight's changes.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class FarmersDelightCompat {

	public static final TagKey<Block> MINEABLE_WITH_KNIFE = BlockTags.create(new ResourceLocation("farmersdelight", "mineable/knife"));
	public static final ToolAction KNIFE_DIG = ToolAction.get("knife_dig");
	public static final ToolAction KNIFE_HARVEST = ToolAction.get("knife_harvest");
	private static final String REPLACEMENTS = "compat/farmersdelight/";

	private FarmersDelightCompat() {}

	public static boolean active()
	{
		return Compat.Mod.FARMERS_DELIGHT.isActive();
	}

	@SubscribeEvent
	public static void onServerStarted(ServerStartedEvent event)
	{
		applyReplacements(event.getServer());
	}

	/** After /reload (player null); joining players get the already-filtered list */
	@SubscribeEvent
	public static void onDatapackSync(OnDatapackSyncEvent event)
	{
		if (event.getPlayer() == null)
			applyReplacements(event.getPlayerList().getServer());
	}

	private static void applyReplacements(MinecraftServer server)
	{
		if (!active() || !CompatConfig.FD_PROGRESSION.get())
			return;
		RecipeManager manager = server.getRecipeManager();
		Set<ResourceLocation> replaced = new HashSet<>();
		for (Recipe<?> recipe : manager.getRecipes())
			if (recipe.getId().getNamespace().equals(MineFantasyReforged.MOD_ID) && recipe.getId().getPath().startsWith(REPLACEMENTS))
				replaced.add(new ResourceLocation("farmersdelight", recipe.getId().getPath().substring(REPLACEMENTS.length())));
		if (replaced.isEmpty())
			return;
		List<Recipe<?>> kept = new ArrayList<>();
		int removed = 0;
		for (Recipe<?> recipe : manager.getRecipes())
			if (replaced.contains(recipe.getId()))
				removed++;
			else
				kept.add(recipe);
		if (removed > 0)
		{
			manager.replaceRecipes(kept);
			MineFantasyReforged.LOG.info("Farmer's Delight progression: {} recipes now made at the anvil", removed);
		}
	}
}
