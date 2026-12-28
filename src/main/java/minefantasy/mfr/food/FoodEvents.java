/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.food;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Eating outside MFR's own food and fat burning (1.12.2 PlayerTickHandler, CustomFoodEntry). Other foods can be given
 * stamina stats in {@code data/<ns>/minefantasyreforged/food_stats/*.json}:
 * <pre>
 * {"entries": [{"item": "minecraft:cooked_beef", "tier": 2, "sugar": 0.0, "carbs": 0.0, "fats": 1.0}]}
 * </pre>
 * (none by default, as in 1.12.2). Fat burns off as you move: a quarter gram a step walking, half sprinting or
 * jumping, a tenth riding, and slowly under Hunger.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class FoodEvents {

	private static final Gson GSON = new GsonBuilder().create();
	private static Map<Item, FoodStats> customStats = Map.of();
	private static final Map<Player, BlockPos> LAST_POS = new WeakHashMap<>();

	private FoodEvents() {}

	public static FoodStats getCustomStats(ItemStack stack)
	{
		return customStats.getOrDefault(stack.getItem(), FoodStats.NONE);
	}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event)
	{
		Player player = event.player;
		if (event.phase != TickEvent.Phase.END || player.level().isClientSide)
			return;
		FoodData.tickEatDelay(player);
		if (player.hasEffect(MobEffects.HUNGER))
			FoodData.burnFat(player, 0.05F);
		BlockPos pos = player.blockPosition();
		BlockPos last = LAST_POS.put(player, pos);
		if (last != null && !last.equals(pos) && (!player.isPassenger() || player.getVehicle() instanceof LivingEntity))
		{
			FoodData.burnFat(player, player.isPassenger() ? 0.1F : player.isSprinting() ? 0.5F : 0.25F);
			if (!player.isPassenger() && !player.isSprinting())
				minefantasy.mfr.armour.ArmourEvents.onStep(player);
		}
	}

	@SubscribeEvent
	public static void onJump(LivingEvent.LivingJumpEvent event)
	{
		if (event.getEntity() instanceof Player player && !player.level().isClientSide)
			FoodData.burnFat(player, 0.5F);
	}

	/** Other mods' and vanilla food: datapack stamina stats, and it breaks a run of the same snack */
	@SubscribeEvent
	public static void onFinishEating(LivingEntityUseItemEvent.Finish event)
	{
		ItemStack stack = event.getItem();
		if (!(event.getEntity() instanceof Player player) || stack.getItem() instanceof MFRFoodItem || !stack.isEdible())
			return;
		getCustomStats(stack).apply(player);
		FoodData.onEaten(player, stack, false);
	}

	@SubscribeEvent
	public static void addReloadListener(AddReloadListenerEvent event)
	{
		event.addListener(new Loader(event.getConditionContext()));
	}

	/** Files in precedence order; a later file's entry for the same item wins (R5-01, DataPrecedence) */
	private static final class Loader extends minefantasy.mfr.data.DataPrecedence.Listener {

		Loader(net.minecraftforge.common.crafting.conditions.ICondition.IContext context)
		{
			super(MineFantasyReforged.MOD_ID + "/food_stats", context);
		}

		@Override
		protected void apply(java.util.List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files)
		{
			customStats = parse(files, true);
		}
	}

	/** Builds the food stat map from files in precedence order (also used by the GameTests) */
	public static Map<Item, FoodStats> parse(java.util.List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files, boolean report)
	{
		minefantasy.mfr.data.DataPrecedence.Keyed<Item, FoodStats> loaded = new minefantasy.mfr.data.DataPrecedence.Keyed<>("food_stats",
				item -> String.valueOf(ForgeRegistries.ITEMS.getKey(item)));
		for (minefantasy.mfr.data.DataPrecedence.SourcedJson file : files)
		{
			try
			{
				for (JsonElement entryElement : GsonHelper.getAsJsonArray(GsonHelper.convertToJsonObject(file.json(), "food stats"), "entries"))
				{
					JsonObject entry = GsonHelper.convertToJsonObject(entryElement, "entry");
					ResourceLocation itemId = new ResourceLocation(GsonHelper.getAsString(entry, "item"));
					if (!ForgeRegistries.ITEMS.containsKey(itemId))
						continue;
					loaded.put(ForgeRegistries.ITEMS.getValue(itemId), FoodStats.of(GsonHelper.getAsInt(entry, "tier", 1),
							GsonHelper.getAsFloat(entry, "sugar", 0F), GsonHelper.getAsFloat(entry, "carbs", 0F),
							GsonHelper.getAsFloat(entry, "fats", 0F), 1F), file.source());
				}
			}
			catch (RuntimeException e)
			{
				MineFantasyReforged.LOG.error("Couldn't load food stats {}: {}", file.source(), e.getMessage());
			}
		}
		return loaded.build(report);
	}
}
